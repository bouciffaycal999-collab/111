const { app, BrowserWindow, ipcMain, dialog, shell, Menu } = require("electron");
const path = require("node:path");
const fs = require("node:fs");
const http = require("node:http");
const os = require("node:os");

const APP_DATA_DIR = path.join(app.getPath("documents"), "Casaceram");
const DB_FILE = path.join(APP_DATA_DIR, "casaceram-db.json");
const BACKUPS_DIR = path.join(APP_DATA_DIR, "backups");
const UI_ROOT = path.resolve(__dirname, "app-ui");

const MIME_TYPES = {
  ".html": "text/html; charset=utf-8",
  ".js": "application/javascript; charset=utf-8",
  ".mjs": "application/javascript; charset=utf-8",
  ".css": "text/css; charset=utf-8",
  ".json": "application/json; charset=utf-8",
  ".png": "image/png",
  ".jpg": "image/jpeg",
  ".jpeg": "image/jpeg",
  ".webp": "image/webp",
  ".svg": "image/svg+xml",
  ".ico": "image/x-icon",
  ".woff2": "font/woff2",
};

let mainWindow = null;
let localServer = null;
let localServerUrl = null;
let lastBackupDateKey = "";

function ensureDataDirs() {
  fs.mkdirSync(APP_DATA_DIR, { recursive: true });
  fs.mkdirSync(BACKUPS_DIR, { recursive: true });
}

function getLocalNetworkInfo() {
  const localIps = [];
  const gatewayCandidates = new Set();
  const ifaces = os.networkInterfaces();
  for (const list of Object.values(ifaces)) {
    for (const addr of list || []) {
      if (addr.family === "IPv4" && !addr.internal && addr.address) {
        localIps.push(addr.address);
        const parts = addr.address.split(".");
        if (parts.length === 4) {
          gatewayCandidates.add(`${parts[0]}.${parts[1]}.${parts[2]}.1`);
        }
      }
    }
  }
  return { localIps, gatewayCandidates: Array.from(gatewayCandidates) };
}

function readLocalDatabase() {
  ensureDataDirs();
  if (!fs.existsSync(DB_FILE)) return null;
  try {
    const raw = fs.readFileSync(DB_FILE, "utf8");
    return JSON.parse(raw);
  } catch (err) {
    console.error("[Casaceram Desktop] Failed to read DB:", err);
    return null;
  }
}

function writeLocalDatabase(snapshot) {
  ensureDataDirs();
  const payload = JSON.stringify(
    {
      ...snapshot,
      savedAt: new Date().toISOString(),
      appVersion: app.getVersion(),
      platform: "desktop",
    },
    null,
    2
  );

  // Atomic write so showroom power cuts never corrupt the database file
  const tmpFile = `${DB_FILE}.tmp`;
  fs.writeFileSync(tmpFile, payload, "utf8");
  fs.renameSync(tmpFile, DB_FILE);

  // Maintain automatic daily rolling backup (keeps last 30 days)
  const todayKey = new Date().toISOString().slice(0, 10);
  const dailyBackupPath = path.join(BACKUPS_DIR, `casaceram-backup-${todayKey}.json`);
  if (lastBackupDateKey !== todayKey || !fs.existsSync(dailyBackupPath)) {
    fs.writeFileSync(dailyBackupPath, payload, "utf8");
    lastBackupDateKey = todayKey;
    pruneOldBackups();
  }
  return { ok: true, dbPath: DB_FILE };
}

function pruneOldBackups() {
  try {
    const files = fs
      .readdirSync(BACKUPS_DIR)
      .filter((f) => f.startsWith("casaceram-backup-") && f.endsWith(".json"))
      .sort();
    const maxBackups = 30;
    if (files.length > maxBackups) {
      for (const oldFile of files.slice(0, files.length - maxBackups)) {
        fs.unlinkSync(path.join(BACKUPS_DIR, oldFile));
      }
    }
  } catch {
    // ignore cleanup errors
  }
}

function startLocalUiServer() {
  return new Promise((resolve, reject) => {
    const server = http.createServer((req, res) => {
      try {
        const reqUrl = new URL(req.url || "/", "http://127.0.0.1");
        let relPath = decodeURIComponent(reqUrl.pathname).replace(/^\/+/, "");
        if (!relPath) relPath = "index.html";
        const fullPath = path.resolve(UI_ROOT, relPath);

        if (
          (fullPath !== UI_ROOT && !fullPath.startsWith(UI_ROOT + path.sep)) ||
          !fs.existsSync(fullPath) ||
          fs.statSync(fullPath).isDirectory()
        ) {
          res.writeHead(404, { "Content-Type": "text/plain; charset=utf-8" });
          res.end("Not Found");
          return;
        }

        const ext = path.extname(fullPath).toLowerCase();
        const mime = MIME_TYPES[ext] || "application/octet-stream";
        res.writeHead(200, {
          "Content-Type": mime,
          "Cache-Control": "no-store",
        });
        fs.createReadStream(fullPath).pipe(res);
      } catch (err) {
        res.writeHead(500, { "Content-Type": "text/plain; charset=utf-8" });
        res.end("Internal Error");
      }
    });

    server.on("error", reject);
    server.listen(0, "127.0.0.1", () => {
      const addr = server.address();
      localServer = server;
      localServerUrl = `http://127.0.0.1:${addr.port}/index.html`;
      resolve(localServerUrl);
    });
  });
}

function createDesktopMenu() {
  const template = [
    {
      label: "Fichier",
      submenu: [
        {
          label: "Ouvrir le dossier des données (Casaceram)",
          click: () => {
            ensureDataDirs();
            shell.openPath(APP_DATA_DIR);
          },
        },
        {
          label: "Imprimer l'écran / Facture",
          accelerator: "CmdOrCtrl+P",
          click: () => {
            if (mainWindow) mainWindow.webContents.print({ silent: false, printBackground: true, landscape: false });
          },
        },
        { type: "separator" },
        { label: "Quitter Casaceram POS", role: "quit" },
      ],
    },
    {
      label: "Affichage",
      submenu: [
        { label: "Actualiser", role: "reload" },
        { type: "separator" },
        { label: "Zoom +", role: "zoomIn" },
        { label: "Zoom -", role: "zoomOut" },
        { label: "Taille normale", role: "resetZoom" },
        { type: "separator" },
        { label: "Plein écran", role: "togglefullscreen" },
      ],
    },
  ];
  Menu.setApplicationMenu(Menu.buildFromTemplate(template));
}

async function createMainWindow() {
  const url = await startLocalUiServer();
  const iconPath = path.join(__dirname, "assets", "icon.png");

  mainWindow = new BrowserWindow({
    width: 1400,
    height: 860,
    minWidth: 1024,
    minHeight: 680,
    title: "Casaceram POS Pro",
    backgroundColor: "#0c1015",
    icon: fs.existsSync(iconPath) ? iconPath : undefined,
    webPreferences: {
      preload: path.join(__dirname, "preload.js"),
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: false,
    },
  });

  createDesktopMenu();
  mainWindow.maximize();

  mainWindow.webContents.setWindowOpenHandler(({ url: targetUrl }) => {
    if (targetUrl.startsWith("https://") || targetUrl.startsWith("http://")) {
      shell.openExternal(targetUrl);
    }
    return { action: "deny" };
  });

  await mainWindow.loadURL(url);
  mainWindow.on("closed", () => {
    mainWindow = null;
  });
}

// --- IPC Handlers ---

ipcMain.handle("desktop:getInfo", () => {
  ensureDataDirs();
  let backupCount = 0;
  try {
    backupCount = fs.readdirSync(BACKUPS_DIR).filter((f) => f.endsWith(".json")).length;
  } catch {
    backupCount = 0;
  }
  return {
    isDesktop: true,
    platform: process.platform,
    version: app.getVersion(),
    dataDir: APP_DATA_DIR,
    dbFile: DB_FILE,
    backupCount,
    network: getLocalNetworkInfo(),
  };
});

ipcMain.handle("desktop:getNetworkInfo", () => {
  return getLocalNetworkInfo();
});

ipcMain.handle("desktop:toggleFullscreen", () => {
  if (!mainWindow) return { ok: false };
  const next = !mainWindow.isFullScreen();
  mainWindow.setFullScreen(next);
  return { ok: true, isFullScreen: next };
});

ipcMain.handle("desktop:loadDb", () => {
  return readLocalDatabase();
});

ipcMain.handle("desktop:saveDb", (_event, snapshot) => {
  return writeLocalDatabase(snapshot);
});

ipcMain.handle("desktop:exportBackup", async (_event, snapshot) => {
  ensureDataDirs();
  const today = new Date().toISOString().slice(0, 10);
  const { canceled, filePath } = await dialog.showSaveDialog(mainWindow, {
    title: "Exporter Sauvegarde Casaceram (.json)",
    defaultPath: path.join(BACKUPS_DIR, `casaceram_backup_${today}.json`),
    filters: [{ name: "Sauvegarde Casaceram (JSON)", extensions: ["json"] }],
  });
  if (canceled || !filePath) return { ok: false, canceled: true };
  fs.writeFileSync(filePath, JSON.stringify(snapshot, null, 2), "utf8");
  return { ok: true, filePath };
});

ipcMain.handle("desktop:importBackup", async () => {
  ensureDataDirs();
  const { canceled, filePaths } = await dialog.showOpenDialog(mainWindow, {
    title: "Importer Sauvegarde Casaceram (PC ou Android .json)",
    defaultPath: APP_DATA_DIR,
    properties: ["openFile"],
    filters: [{ name: "Sauvegarde JSON", extensions: ["json"] }],
  });
  if (canceled || !filePaths || !filePaths.length) return { ok: false, canceled: true };
  try {
    const raw = fs.readFileSync(filePaths[0], "utf8");
    const data = JSON.parse(raw);
    return { ok: true, filePath: filePaths[0], data };
  } catch (err) {
    return { ok: false, error: err?.message || "Fichier JSON invalide." };
  }
});

ipcMain.handle("desktop:openDataFolder", async () => {
  ensureDataDirs();
  await shell.openPath(APP_DATA_DIR);
  return { ok: true, path: APP_DATA_DIR };
});

ipcMain.handle("desktop:printPage", async (_event, options) => {
  if (!mainWindow) return { ok: false };
  const landscape = Boolean(options?.landscape);
  return new Promise((resolve) => {
    mainWindow.webContents.print(
      {
        silent: false,
        printBackground: true,
        landscape,
        pageSize: "A4",
      },
      (success, failureReason) => {
        resolve({ ok: success, error: failureReason || null });
      }
    );
  });
});

ipcMain.handle("desktop:savePdf", async (_event, suggestedName, options) => {
  if (!mainWindow) return { ok: false };
  ensureDataDirs();
  const landscape = Boolean(options?.landscape);
  const safeName = String(suggestedName || `Casaceram_Facture_${new Date().toISOString().slice(0, 10)}.pdf`).replace(
    /[^a-zA-Z0-9._-]/g,
    "_"
  );
  const { canceled, filePath } = await dialog.showSaveDialog(mainWindow, {
    title: "Enregistrer Facture PDF",
    defaultPath: path.join(APP_DATA_DIR, safeName.endsWith(".pdf") ? safeName : `${safeName}.pdf`),
    filters: [{ name: "Document PDF", extensions: ["pdf"] }],
  });
  if (canceled || !filePath) return { ok: false, canceled: true };
  const pdfBuffer = await mainWindow.webContents.printToPDF({
    printBackground: true,
    landscape,
    pageSize: "A4",
    margins: { top: 0.35, bottom: 0.35, left: 0.35, right: 0.35 },
  });
  fs.writeFileSync(filePath, pdfBuffer);
  shell.openPath(filePath);
  return { ok: true, filePath };
});

// Single-instance lock so double-clicking Desktop icon focuses existing showroom POS window
const gotLock = app.requestSingleInstanceLock();
if (!gotLock) {
  app.quit();
} else {
  app.on("second-instance", () => {
    if (mainWindow) {
      if (mainWindow.isMinimized()) mainWindow.restore();
      mainWindow.focus();
    }
  });

  app.whenReady().then(createMainWindow);

  app.on("window-all-closed", () => {
    if (localServer) {
      try {
        localServer.close();
      } catch {
        // ignore
      }
    }
    if (process.platform !== "darwin") app.quit();
  });
}
