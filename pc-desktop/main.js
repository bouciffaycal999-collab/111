const { app, BrowserWindow, ipcMain, dialog, shell, Menu } = require("electron");
const path = require("node:path");
const fs = require("node:fs");
const http = require("node:http");
const os = require("node:os");

const APP_DATA_DIR = path.join(app.getPath("documents"), "Casaceram");
const DATA_DIR = path.join(APP_DATA_DIR, "data");
const LEGACY_DB_FILE = path.join(APP_DATA_DIR, "casaceram-db.json");
const DB_FILE = path.join(DATA_DIR, "casaceram-db.json");
const BACKUPS_DIR = path.join(APP_DATA_DIR, "backups");
const INVOICES_PDF_DIR = path.join(APP_DATA_DIR, "Factures");
const CONFIG_DIR = path.join(APP_DATA_DIR, "config");
const LOGS_DIR = path.join(APP_DATA_DIR, "logs");
const LOG_FILE = path.join(LOGS_DIR, "casaceram-desktop.log");
const TEMPLATE_FILE = path.join(CONFIG_DIR, "invoice-template.json");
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
let localServerBaseUrl = null;
let localServerUrl = null;
let lastBackupDateKey = "";

function writeLog(level, message, extra = null) {
  try {
    fs.mkdirSync(LOGS_DIR, { recursive: true });
    const stamp = new Date().toISOString();
    const tail = extra ? ` | ${extra instanceof Error ? extra.stack || extra.message : JSON.stringify(extra)}` : "";
    const line = `[${stamp}] [${level}] ${message}${tail}\n`;
    fs.appendFileSync(LOG_FILE, line, "utf8");
    // Keep log file under ~1 MB
    const stat = fs.statSync(LOG_FILE);
    if (stat.size > 1024 * 1024) {
      const content = fs.readFileSync(LOG_FILE, "utf8");
      fs.writeFileSync(LOG_FILE, content.slice(-250000), "utf8");
    }
  } catch {
    // ignore logging failure
  }
}

function ensureDataDirs() {
  for (const dir of [APP_DATA_DIR, DATA_DIR, BACKUPS_DIR, INVOICES_PDF_DIR, CONFIG_DIR, LOGS_DIR]) {
    fs.mkdirSync(dir, { recursive: true });
  }
  // Seamless migration from v1 root casaceram-db.json into data/casaceram-db.json
  try {
    if (!fs.existsSync(DB_FILE) && fs.existsSync(LEGACY_DB_FILE)) {
      fs.copyFileSync(LEGACY_DB_FILE, DB_FILE);
      writeLog("INFO", "Migrated legacy casaceram-db.json into data/ folder");
    }
  } catch (err) {
    writeLog("WARN", "Legacy DB migration skipped", err);
  }
}

function restoreMainWindowFocus() {
  if (!mainWindow || mainWindow.isDestroyed()) return;
  try {
    if (mainWindow.isMinimized()) mainWindow.restore();
    mainWindow.focus();
    mainWindow.webContents.focus();
  } catch {
    // ignore
  }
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
  const gateways = Array.from(gatewayCandidates);
  return { localIps, gateways, gatewayCandidates: gateways };
}

function readLocalDatabase() {
  ensureDataDirs();
  const candidates = [DB_FILE, LEGACY_DB_FILE];
  for (const file of candidates) {
    if (!fs.existsSync(file)) continue;
    try {
      const raw = fs.readFileSync(file, "utf8");
      if (!raw || !raw.trim()) continue;
      return JSON.parse(raw);
    } catch (err) {
      writeLog("ERROR", `Failed to parse ${file}`, err);
    }
  }
  // Automatic recovery from latest daily backup if primary DB is corrupted
  try {
    const backups = fs
      .readdirSync(BACKUPS_DIR)
      .filter((f) => f.startsWith("casaceram-backup-") && f.endsWith(".json"))
      .sort()
      .reverse();
    for (const bf of backups) {
      try {
        const parsed = JSON.parse(fs.readFileSync(path.join(BACKUPS_DIR, bf), "utf8"));
        writeLog("WARN", `Recovered database from backup ${bf}`);
        return parsed;
      } catch {
        // try next backup
      }
    }
  } catch {
    // ignore
  }
  return null;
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

  // Keep dedicated backup copy of custom invoice template in config/
  if (snapshot?.settings?.invoiceTemplate && typeof snapshot.settings.invoiceTemplate === "object") {
    try {
      fs.writeFileSync(TEMPLATE_FILE, JSON.stringify(snapshot.settings.invoiceTemplate, null, 2), "utf8");
    } catch {
      // non-fatal
    }
  }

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

function createManualBackupNow() {
  ensureDataDirs();
  const current = readLocalDatabase();
  if (!current) return { ok: false, error: "Aucune base de données à sauvegarder." };
  const stamp = new Date().toISOString().replace(/[:.]/g, "-").slice(0, 19);
  const target = path.join(BACKUPS_DIR, `casaceram-manual-${stamp}.json`);
  fs.writeFileSync(target, JSON.stringify(current, null, 2), "utf8");
  writeLog("INFO", `Manual backup created: ${target}`);
  return { ok: true, filePath: target };
}

/**
 * Inlines local relative asset paths (e.g. ./assets/casaceram-logo-wide.png)
 * into base64 data URLs or local HTTP URLs so offscreen PDF rendering always shows crisp logos.
 */
function prepareHtmlForOffscreenRender(html) {
  let output = String(html || "");
  if (localServerBaseUrl) {
    output = output.replace(/src=(["'])\.\/(assets\/[^"']+)\1/g, `src=$1${localServerBaseUrl}/$2$1`);
  }
  return output;
}

/**
 * Renders any clean HTML document inside an isolated hidden BrowserWindow
 * so printing and PDF generation NEVER capture the app sidebar/modals and ALWAYS respect custom layout.
 */
async function withOffscreenPrintWindow(html, taskFn) {
  const win = new BrowserWindow({
    show: false,
    width: 1024,
    height: 1400,
    backgroundColor: "#ffffff",
    webPreferences: {
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: true,
    },
  });
  const tmpHtmlPath = path.join(app.getPath("temp"), `casaceram_print_${Date.now()}_${Math.random().toString(36).slice(2, 7)}.html`);
  try {
    const readyHtml = prepareHtmlForOffscreenRender(html);
    fs.writeFileSync(tmpHtmlPath, readyHtml, "utf8");
    await win.loadFile(tmpHtmlPath);
    // Give images & layout a brief tick to finish decoding
    await new Promise((r) => setTimeout(r, 140));
    return await taskFn(win);
  } finally {
    try {
      if (!win.isDestroyed()) win.destroy();
    } catch {}
    try {
      if (fs.existsSync(tmpHtmlPath)) fs.unlinkSync(tmpHtmlPath);
    } catch {}
    restoreMainWindowFocus();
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
        writeLog("ERROR", "Local UI server request error", err);
        res.writeHead(500, { "Content-Type": "text/plain; charset=utf-8" });
        res.end("Internal Error");
      }
    });

    server.on("error", reject);
    server.listen(0, "127.0.0.1", () => {
      const addr = server.address();
      localServer = server;
      localServerBaseUrl = `http://127.0.0.1:${addr.port}`;
      localServerUrl = `${localServerBaseUrl}/index.html`;
      writeLog("INFO", `Local UI server started on ${localServerBaseUrl}`);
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
          label: "Ouvrir le dossier des Factures PDF",
          click: () => {
            ensureDataDirs();
            shell.openPath(INVOICES_PDF_DIR);
          },
        },
        {
          label: "Ouvrir le dossier des Données (Casaceram)",
          click: () => {
            ensureDataDirs();
            shell.openPath(APP_DATA_DIR);
          },
        },
        {
          label: "Créer une sauvegarde immédiate",
          click: () => {
            const res = createManualBackupNow();
            if (res.ok && mainWindow) {
              dialog.showMessageBox(mainWindow, {
                type: "info",
                title: "Sauvegarde créée",
                message: `Sauvegarde enregistrée :\n${res.filePath}`,
              }).finally(restoreMainWindowFocus);
            }
          },
        },
        { type: "separator" },
        {
          label: "Imprimer l'écran actuel",
          accelerator: "CmdOrCtrl+P",
          click: () => {
            if (mainWindow) {
              mainWindow.webContents.print({ silent: false, printBackground: true, landscape: false }, () => {
                restoreMainWindowFocus();
              });
            }
          },
        },
        { type: "separator" },
        { label: "Quitter Casaceram POS", role: "quit" },
      ],
    },
    {
      label: "Édition",
      submenu: [
        { label: "Annuler", role: "undo" },
        { label: "Rétablir", role: "redo" },
        { type: "separator" },
        { label: "Couper", role: "cut" },
        { label: "Copier", role: "copy" },
        { label: "Coller", role: "paste" },
        { label: "Tout sélectionner", role: "selectAll" },
      ],
    },
    {
      label: "Affichage",
      submenu: [
        { label: "Actualiser l'interface", role: "reload" },
        { label: "Rechargement complet", role: "forceReload" },
        { type: "separator" },
        { label: "Zoom +", role: "zoomIn" },
        { label: "Zoom -", role: "zoomOut" },
        { label: "Taille normale", role: "resetZoom" },
        { type: "separator" },
        { label: "Plein écran", role: "togglefullscreen" },
      ],
    },
    {
      label: "Aide",
      submenu: [
        {
          label: "Ouvrir le journal technique (Logs)",
          click: () => {
            ensureDataDirs();
            shell.openPath(LOGS_DIR);
          },
        },
        {
          label: "À propos de Casaceram POS Pro",
          click: () => {
            if (!mainWindow) return;
            dialog
              .showMessageBox(mainWindow, {
                type: "info",
                title: "Casaceram POS Pro",
                message: `Casaceram POS Pro v${app.getVersion()}`,
                detail: `Logiciel complet de gestion Showroom & Dépôt Céramique.\nDonnées : ${APP_DATA_DIR}\nFactures PDF : ${INVOICES_PDF_DIR}`,
              })
              .finally(restoreMainWindowFocus);
          },
        },
      ],
    },
  ];
  Menu.setApplicationMenu(Menu.buildFromTemplate(template));
}

async function createMainWindow() {
  ensureDataDirs();
  const url = await startLocalUiServer();
  const iconPath = path.join(__dirname, "assets", "icon.png");

  mainWindow = new BrowserWindow({
    width: 1400,
    height: 860,
    minWidth: 1024,
    minHeight: 680,
    show: false,
    title: "CASACERAM POS Pro",
    backgroundColor: "#080a0f",
    icon: fs.existsSync(iconPath) ? iconPath : undefined,
    webPreferences: {
      preload: path.join(__dirname, "preload.js"),
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: false,
      spellcheck: false,
    },
  });

  createDesktopMenu();

  let revealed = false;
  const revealWindow = () => {
    if (revealed || !mainWindow || mainWindow.isDestroyed()) return;
    revealed = true;
    mainWindow.maximize();
    mainWindow.show();
    mainWindow.focus();
    mainWindow.webContents.focus();
  };

  mainWindow.once("ready-to-show", revealWindow);
  // Safety guarantee: never stay invisible even on slow hardware
  setTimeout(revealWindow, 2200);

  // Guarantee keyboard focus whenever the Windows window regains focus
  mainWindow.on("focus", () => {
    if (mainWindow && !mainWindow.isDestroyed()) {
      mainWindow.webContents.focus();
    }
  });

  // Resilient retry on load failure so a black screen NEVER persists
  let loadRetries = 0;
  mainWindow.webContents.on("did-fail-load", (_event, errorCode, errorDesc) => {
    writeLog("ERROR", `Renderer did-fail-load (${errorCode}): ${errorDesc}`);
    if (loadRetries < 3 && mainWindow && !mainWindow.isDestroyed()) {
      loadRetries += 1;
      setTimeout(() => {
        if (mainWindow && !mainWindow.isDestroyed()) {
          mainWindow.loadURL(url).catch(() => {});
        }
      }, 500 * loadRetries);
    } else if (mainWindow && !mainWindow.isDestroyed()) {
      const recoveryHtml = `data:text/html;charset=utf-8,${encodeURIComponent(
        `<html><body style="background:#080a0f;color:#f8fafc;font-family:Segoe UI,Arial,sans-serif;display:grid;place-items:center;height:100vh;margin:0"><div style="max-width:480px;background:#12161f;border:1px solid #f0b429;border-radius:14px;padding:24px;text-align:center"><h2 style="color:#f0b429;margin-top:0">CASACERAM POS Pro — Récupération</h2><p style="color:#cbd5e1">L'interface a rencontré un souci au chargement (${errorDesc}). Vos données sont intactes.</p><button onclick="location.href='${url}'" style="background:#f0b429;color:#080a0f;border:none;padding:10px 20px;border-radius:8px;font-weight:800;cursor:pointer">Relancer l'interface</button></div></body></html>`
      )}`;
      mainWindow.loadURL(recoveryHtml).catch(() => {});
    }
  });

  mainWindow.webContents.on("render-process-gone", (_event, details) => {
    writeLog("ERROR", "Renderer process gone — reloading", details);
    if (mainWindow && !mainWindow.isDestroyed()) {
      setTimeout(() => {
        if (mainWindow && !mainWindow.isDestroyed()) mainWindow.loadURL(url).catch(() => {});
      }, 400);
    }
  });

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
  let pdfCount = 0;
  try {
    backupCount = fs.readdirSync(BACKUPS_DIR).filter((f) => f.endsWith(".json")).length;
  } catch {
    backupCount = 0;
  }
  try {
    for (const entry of fs.readdirSync(INVOICES_PDF_DIR, { withFileTypes: true })) {
      if (entry.isDirectory()) {
        pdfCount += fs.readdirSync(path.join(INVOICES_PDF_DIR, entry.name)).filter((f) => f.endsWith(".pdf")).length;
      } else if (entry.name.endsWith(".pdf")) {
        pdfCount += 1;
      }
    }
  } catch {
    pdfCount = 0;
  }
  return {
    isDesktop: true,
    platform: process.platform,
    version: app.getVersion(),
    dataDir: APP_DATA_DIR,
    dbFile: DB_FILE,
    invoicesPdfDir: INVOICES_PDF_DIR,
    backupsDir: BACKUPS_DIR,
    logsDir: LOGS_DIR,
    backupCount,
    pdfCount,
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
  restoreMainWindowFocus();
  return { ok: true, isFullScreen: next };
});

ipcMain.handle("desktop:loadDb", () => {
  return readLocalDatabase();
});

ipcMain.handle("desktop:saveDb", (_event, snapshot) => {
  return writeLocalDatabase(snapshot);
});

ipcMain.handle("desktop:saveInvoiceTemplate", (_event, templateObj) => {
  ensureDataDirs();
  fs.writeFileSync(TEMPLATE_FILE, JSON.stringify(templateObj || {}, null, 2), "utf8");
  return { ok: true, filePath: TEMPLATE_FILE };
});

ipcMain.handle("desktop:loadInvoiceTemplate", () => {
  ensureDataDirs();
  if (!fs.existsSync(TEMPLATE_FILE)) return null;
  try {
    return JSON.parse(fs.readFileSync(TEMPLATE_FILE, "utf8"));
  } catch {
    return null;
  }
});

ipcMain.handle("desktop:createManualBackup", () => {
  return createManualBackupNow();
});

ipcMain.handle("desktop:exportBackup", async (_event, snapshot) => {
  ensureDataDirs();
  const today = new Date().toISOString().slice(0, 10);
  const { canceled, filePath } = await dialog.showSaveDialog(mainWindow, {
    title: "Exporter Sauvegarde Casaceram (.json)",
    defaultPath: path.join(BACKUPS_DIR, `casaceram_backup_${today}.json`),
    filters: [{ name: "Sauvegarde Casaceram (JSON)", extensions: ["json"] }],
  });
  restoreMainWindowFocus();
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
  restoreMainWindowFocus();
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

ipcMain.handle("desktop:openInvoicesFolder", async () => {
  ensureDataDirs();
  await shell.openPath(INVOICES_PDF_DIR);
  return { ok: true, path: INVOICES_PDF_DIR };
});

ipcMain.handle("desktop:openBackupsFolder", async () => {
  ensureDataDirs();
  await shell.openPath(BACKUPS_DIR);
  return { ok: true, path: BACKUPS_DIR };
});

ipcMain.handle("desktop:printPage", async (_event, options) => {
  if (!mainWindow) return { ok: false };
  const landscape = Boolean(options?.landscape);
  const pageSize = options?.pageSize === "A5" ? "A5" : "A4";
  return new Promise((resolve) => {
    mainWindow.webContents.print(
      {
        silent: false,
        printBackground: true,
        landscape,
        pageSize,
      },
      (success, failureReason) => {
        restoreMainWindowFocus();
        resolve({ ok: success, error: failureReason || null });
      }
    );
  });
});

ipcMain.handle("desktop:printHtml", async (_event, html, options = {}) => {
  const landscape = Boolean(options?.landscape);
  const pageSize = options?.pageSize === "A5" ? "A5" : "A4";
  try {
    return await withOffscreenPrintWindow(html, (win) => {
      return new Promise((resolve) => {
        win.webContents.print(
          {
            silent: Boolean(options?.silent),
            printBackground: true,
            landscape,
            pageSize,
          },
          (success, failureReason) => {
            resolve({ ok: success, error: failureReason || null });
          }
        );
      });
    });
  } catch (err) {
    writeLog("ERROR", "desktop:printHtml failed", err);
    return { ok: false, error: err?.message || "Erreur impression" };
  }
});

ipcMain.handle("desktop:saveHtmlPdf", async (_event, html, suggestedName, options = {}) => {
  ensureDataDirs();
  const landscape = Boolean(options?.landscape);
  const pageSize = options?.pageSize === "A5" ? "A5" : "A4";
  const safeName = String(suggestedName || `Casaceram_Facture_${new Date().toISOString().slice(0, 10)}.pdf`).replace(
    /[^a-zA-Z0-9._-]/g,
    "_"
  );
  const finalName = safeName.endsWith(".pdf") ? safeName : `${safeName}.pdf`;
  const subFolder = String(options?.subFolder || "").replace(/[^a-zA-Z0-9_-]/g, "");
  const defaultDir = subFolder ? path.join(INVOICES_PDF_DIR, subFolder) : INVOICES_PDF_DIR;
  fs.mkdirSync(defaultDir, { recursive: true });

  let filePath = path.join(defaultDir, finalName);
  if (!options?.silent) {
    const res = await dialog.showSaveDialog(mainWindow, {
      title: "Enregistrer Facture PDF",
      defaultPath: filePath,
      filters: [{ name: "Document PDF", extensions: ["pdf"] }],
    });
    restoreMainWindowFocus();
    if (res.canceled || !res.filePath) return { ok: false, canceled: true };
    filePath = res.filePath;
  }

  try {
    const pdfBuffer = await withOffscreenPrintWindow(html, (win) =>
      win.webContents.printToPDF({
        printBackground: true,
        landscape,
        pageSize,
        margins: { top: 0, bottom: 0, left: 0, right: 0 },
      })
    );
    fs.writeFileSync(filePath, pdfBuffer);
    if (options?.openAfterSave !== false && !options?.silent) {
      shell.openPath(filePath);
    }
    return { ok: true, filePath };
  } catch (err) {
    writeLog("ERROR", "desktop:saveHtmlPdf failed", err);
    return { ok: false, error: err?.message || "Erreur génération PDF" };
  }
});

ipcMain.handle("desktop:savePdf", async (_event, suggestedName, options) => {
  if (!mainWindow) return { ok: false };
  ensureDataDirs();
  const landscape = Boolean(options?.landscape);
  const pageSize = options?.pageSize === "A5" ? "A5" : "A4";
  const safeName = String(suggestedName || `Casaceram_Facture_${new Date().toISOString().slice(0, 10)}.pdf`).replace(
    /[^a-zA-Z0-9._-]/g,
    "_"
  );
  const { canceled, filePath } = await dialog.showSaveDialog(mainWindow, {
    title: "Enregistrer Document PDF",
    defaultPath: path.join(INVOICES_PDF_DIR, safeName.endsWith(".pdf") ? safeName : `${safeName}.pdf`),
    filters: [{ name: "Document PDF", extensions: ["pdf"] }],
  });
  restoreMainWindowFocus();
  if (canceled || !filePath) return { ok: false, canceled: true };
  const pdfBuffer = await mainWindow.webContents.printToPDF({
    printBackground: true,
    landscape,
    pageSize,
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
    restoreMainWindowFocus();
  });

  app.whenReady().then(createMainWindow).catch((err) => {
    writeLog("FATAL", "Failed to start Casaceram Desktop", err);
  });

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
