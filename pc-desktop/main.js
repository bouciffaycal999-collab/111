const { app, BrowserWindow, ipcMain, dialog, shell, Menu, nativeImage } = require("electron");
const path = require("node:path");
const fs = require("node:fs");
const http = require("node:http");
const os = require("node:os");

// Prevent Windows 10/11 GPU driver black-screen & frozen-input crashes on showroom PCs
app.disableHardwareAcceleration();
app.commandLine.appendSwitch("disable-gpu");
app.commandLine.appendSwitch("disable-gpu-compositing");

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

// Resolved lazily after app.whenReady() with automatic fallback if Documents is protected (OneDrive/Defender)
let APP_DATA_DIR = "";
let DATA_DIR = "";
let LEGACY_DB_FILE = "";
let DB_FILE = "";
let BACKUPS_DIR = "";
let INVOICES_PDF_DIR = "";
let CONFIG_DIR = "";
let LOGS_DIR = "";
let LOG_FILE = "";
let TEMPLATE_FILE = "";
let UI_ROOT = "";

let mainWindow = null;
let localServer = null;
let localServerBaseUrl = null;
let localServerUrl = null;
let lastBackupDateKey = "";

function canWriteDirectory(dirPath) {
  try {
    fs.mkdirSync(dirPath, { recursive: true });
    const probe = path.join(dirPath, `.casaceram_probe_${process.pid}`);
    fs.writeFileSync(probe, "ok", "utf8");
    fs.unlinkSync(probe);
    return true;
  } catch {
    return false;
  }
}

function resolveUiRoot() {
  const candidates = [
    path.resolve(__dirname, "app-ui"),
    path.resolve(__dirname, "..", "pc-web"),
  ];
  for (const dir of candidates) {
    try {
      if (fs.existsSync(path.join(dir, "index.html"))) {
        return dir;
      }
    } catch {
      // try next candidate
    }
  }
  return path.resolve(__dirname, "app-ui");
}

function initAppPaths() {
  if (APP_DATA_DIR) return;
  UI_ROOT = resolveUiRoot();

  const candidates = [];
  try {
    candidates.push(path.join(app.getPath("documents"), "Casaceram"));
  } catch {
    // Documents path unavailable on restricted Windows profiles
  }
  try {
    candidates.push(path.join(app.getPath("userData"), "Casaceram"));
  } catch {
    // ignore
  }
  candidates.push(path.join(os.homedir(), "Casaceram"));
  candidates.push(path.join(os.tmpdir(), "Casaceram"));

  APP_DATA_DIR = candidates.find((dir) => canWriteDirectory(dir)) || candidates[candidates.length - 1];
  DATA_DIR = path.join(APP_DATA_DIR, "data");
  LEGACY_DB_FILE = path.join(APP_DATA_DIR, "casaceram-db.json");
  DB_FILE = path.join(DATA_DIR, "casaceram-db.json");
  BACKUPS_DIR = path.join(APP_DATA_DIR, "backups");
  INVOICES_PDF_DIR = path.join(APP_DATA_DIR, "Factures");
  CONFIG_DIR = path.join(APP_DATA_DIR, "config");
  LOGS_DIR = path.join(APP_DATA_DIR, "logs");
  LOG_FILE = path.join(LOGS_DIR, "casaceram-desktop.log");
  TEMPLATE_FILE = path.join(CONFIG_DIR, "invoice-template.json");
}

function writeLog(level, message, extra = null) {
  try {
    if (!LOGS_DIR) initAppPaths();
    fs.mkdirSync(LOGS_DIR, { recursive: true });
    const stamp = new Date().toISOString();
    const tail = extra ? ` | ${extra instanceof Error ? extra.stack || extra.message : JSON.stringify(extra)}` : "";
    const line = `[${stamp}] [${level}] ${message}${tail}\n`;
    fs.appendFileSync(LOG_FILE, line, "utf8");
    const stat = fs.statSync(LOG_FILE);
    if (stat.size > 1024 * 1024) {
      const content = fs.readFileSync(LOG_FILE, "utf8");
      fs.writeFileSync(LOG_FILE, content.slice(-250000), "utf8");
    }
  } catch {
    // ignore logging failure
  }
}

process.on("uncaughtException", (err) => {
  writeLog("FATAL", "Uncaught main-process exception", err);
});
process.on("unhandledRejection", (reason) => {
  writeLog("ERROR", "Unhandled main-process rejection", reason instanceof Error ? reason : String(reason));
});

function ensureDataDirs() {
  if (!APP_DATA_DIR) initAppPaths();
  for (const dir of [APP_DATA_DIR, DATA_DIR, BACKUPS_DIR, INVOICES_PDF_DIR, CONFIG_DIR, LOGS_DIR]) {
    try {
      fs.mkdirSync(dir, { recursive: true });
    } catch (err) {
      writeLog("WARN", `Could not ensure directory ${dir}`, err);
    }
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
  try {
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
  } catch {
    // ignore network interface read errors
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
  try {
    const todayKey = new Date().toISOString().slice(0, 10);
    const dailyBackupPath = path.join(BACKUPS_DIR, `casaceram-backup-${todayKey}.json`);
    if (lastBackupDateKey !== todayKey || !fs.existsSync(dailyBackupPath)) {
      fs.writeFileSync(dailyBackupPath, payload, "utf8");
      lastBackupDateKey = todayKey;
      pruneOldBackups();
    }
  } catch (err) {
    writeLog("WARN", "Daily backup skipped", err);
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
  try {
    ensureDataDirs();
    const current = readLocalDatabase();
    if (!current) return { ok: false, error: "Aucune base de données à sauvegarder." };
    const stamp = new Date().toISOString().replace(/[:.]/g, "-").slice(0, 19);
    const target = path.join(BACKUPS_DIR, `casaceram-manual-${stamp}.json`);
    fs.writeFileSync(target, JSON.stringify(current, null, 2), "utf8");
    writeLog("INFO", `Manual backup created: ${target}`);
    return { ok: true, filePath: target };
  } catch (err) {
    writeLog("ERROR", "Manual backup failed", err);
    return { ok: false, error: err?.message || "Échec de la sauvegarde." };
  }
}

/**
 * Inlines local relative asset paths (e.g. ./assets/casaceram-logo-wide.png)
 * into local HTTP URLs so offscreen PDF rendering always shows crisp logos.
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
    await new Promise((r) => setTimeout(r, 150));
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
  if (!UI_ROOT) initAppPaths();
  return new Promise((resolve, reject) => {
    const server = http.createServer((req, res) => {
      try {
        const reqUrl = new URL(req.url || "/", "http://127.0.0.1");
        let relPath = decodeURIComponent(reqUrl.pathname).replace(/^\/+/, "");
        if (!relPath) relPath = "index.html";
        const fullPath = path.resolve(UI_ROOT, relPath);

        if (fullPath !== UI_ROOT && !fullPath.startsWith(UI_ROOT + path.sep)) {
          res.writeHead(403, { "Content-Type": "text/plain; charset=utf-8" });
          res.end("Forbidden");
          return;
        }

        // Use fs.readFile (100% safe inside Windows app.asar archives — avoids ASAR stream hangs!)
        fs.readFile(fullPath, (err, buf) => {
          if (err) {
            res.writeHead(404, { "Content-Type": "text/plain; charset=utf-8" });
            res.end("Not Found");
            return;
          }
          const ext = path.extname(fullPath).toLowerCase();
          const mime = MIME_TYPES[ext] || "application/octet-stream";
          res.writeHead(200, {
            "Content-Type": mime,
            "Content-Length": buf.length,
            "Cache-Control": "no-store",
          });
          res.end(buf);
        });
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
      writeLog("INFO", `Local UI server started on ${localServerBaseUrl} (root: ${UI_ROOT})`);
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
              dialog
                .showMessageBox(mainWindow, {
                  type: "info",
                  title: "Sauvegarde créée",
                  message: `Sauvegarde enregistrée :\n${res.filePath}`,
                })
                .finally(restoreMainWindowFocus);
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
        { label: "Quitter Casaceram 1.1", role: "quit" },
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
          label: "À propos de Casaceram 1.1",
          click: () => {
            if (!mainWindow) return;
            dialog
              .showMessageBox(mainWindow, {
                type: "info",
                title: "Casaceram 1.1",
                message: `Casaceram 1.1 (v${app.getVersion()})`,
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

function loadAppWindowIcon() {
  const candidates = [
    path.join(__dirname, "assets", "icon.png"),
    path.join(__dirname, "assets", "icon.ico"),
    path.join(UI_ROOT, "assets", "casaceram-logo.png"),
  ];
  for (const p of candidates) {
    try {
      if (fs.existsSync(p)) {
        const img = nativeImage.createFromPath(p);
        if (img && !img.isEmpty()) return img;
      }
    } catch {
      // try next
    }
  }
  return undefined;
}

async function createMainWindow() {
  initAppPaths();
  ensureDataDirs();
  const url = await startLocalUiServer();
  const appIcon = loadAppWindowIcon();

  mainWindow = new BrowserWindow({
    width: 1400,
    height: 860,
    minWidth: 1024,
    minHeight: 680,
    show: false,
    title: "Casaceram 1.1",
    backgroundColor: "#f5f0fa",
    icon: appIcon,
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
  setTimeout(revealWindow, 1800);

  // Guarantee keyboard focus whenever the Windows window regains focus
  mainWindow.on("focus", () => {
    if (mainWindow && !mainWindow.isDestroyed()) {
      mainWindow.webContents.focus();
    }
  });

  // Log renderer errors to casaceram-desktop.log for instant diagnostics
  mainWindow.webContents.on("console-message", (_event, level, message, line, sourceId) => {
    if (level >= 2) {
      writeLog(level >= 3 ? "RENDERER_ERR" : "RENDERER_WARN", `${message} (${sourceId || ""}:${line || 0})`);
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
        `<html><body style="background:#f5f0fa;color:#00033d;font-family:Segoe UI,Arial,sans-serif;display:grid;place-items:center;height:100vh;margin:0"><div style="max-width:480px;background:#ffffff;border:2px solid #977dff;border-radius:16px;padding:24px;text-align:center;box-shadow:0 16px 40px rgba(6,0,171,0.12)"><h2 style="color:#0600ab;margin-top:0">Casaceram 1.1 — Récupération</h2><p style="color:#2b3161">L'interface a rencontré un souci au chargement (${errorDesc}). Vos données sont intactes.</p><button onclick="location.href='${url}'" style="background:linear-gradient(135deg,#977dff,#0033ff);color:#ffffff;border:none;padding:10px 22px;border-radius:10px;font-weight:800;cursor:pointer">Relancer l'interface</button></div></body></html>`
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

  mainWindow.on("unresponsive", () => {
    writeLog("WARN", "Main window became unresponsive");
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

// --- IPC Handlers (all defensively guarded) ---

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
  if (!mainWindow || mainWindow.isDestroyed()) return { ok: false };
  const next = !mainWindow.isFullScreen();
  mainWindow.setFullScreen(next);
  restoreMainWindowFocus();
  return { ok: true, isFullScreen: next };
});

ipcMain.handle("desktop:loadDb", () => {
  try {
    return readLocalDatabase();
  } catch (err) {
    writeLog("ERROR", "desktop:loadDb failed", err);
    return null;
  }
});

ipcMain.handle("desktop:saveDb", (_event, snapshot) => {
  try {
    return writeLocalDatabase(snapshot);
  } catch (err) {
    writeLog("ERROR", "desktop:saveDb failed", err);
    return { ok: false, error: err?.message || "Erreur écriture base locale" };
  }
});

ipcMain.handle("desktop:saveInvoiceTemplate", (_event, templateObj) => {
  try {
    ensureDataDirs();
    fs.writeFileSync(TEMPLATE_FILE, JSON.stringify(templateObj || {}, null, 2), "utf8");
    return { ok: true, filePath: TEMPLATE_FILE };
  } catch (err) {
    writeLog("ERROR", "desktop:saveInvoiceTemplate failed", err);
    return { ok: false, error: err?.message || "Erreur enregistrement modèle" };
  }
});

ipcMain.handle("desktop:loadInvoiceTemplate", () => {
  try {
    ensureDataDirs();
    if (!fs.existsSync(TEMPLATE_FILE)) return null;
    return JSON.parse(fs.readFileSync(TEMPLATE_FILE, "utf8"));
  } catch {
    return null;
  }
});

ipcMain.handle("desktop:createManualBackup", () => {
  return createManualBackupNow();
});

ipcMain.handle("desktop:exportBackup", async (_event, snapshot) => {
  try {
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
  } catch (err) {
    writeLog("ERROR", "desktop:exportBackup failed", err);
    return { ok: false, error: err?.message || "Erreur exportation" };
  }
});

ipcMain.handle("desktop:importBackup", async () => {
  try {
    ensureDataDirs();
    const { canceled, filePaths } = await dialog.showOpenDialog(mainWindow, {
      title: "Importer Sauvegarde Casaceram (PC ou Android .json)",
      defaultPath: APP_DATA_DIR,
      properties: ["openFile"],
      filters: [{ name: "Sauvegarde JSON", extensions: ["json"] }],
    });
    restoreMainWindowFocus();
    if (canceled || !filePaths || !filePaths.length) return { ok: false, canceled: true };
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
  if (!mainWindow || mainWindow.isDestroyed()) return { ok: false };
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
  try {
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
  try {
    if (!mainWindow || mainWindow.isDestroyed()) return { ok: false };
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
  } catch (err) {
    writeLog("ERROR", "desktop:savePdf failed", err);
    return { ok: false, error: err?.message || "Erreur génération PDF" };
  }
});

// Single-instance lock so double-clicking Desktop icon focuses existing showroom POS window
const gotLock = app.requestSingleInstanceLock();
if (!gotLock) {
  app.quit();
} else {
  app.on("second-instance", () => {
    restoreMainWindowFocus();
  });

  app
    .whenReady()
    .then(createMainWindow)
    .catch((err) => {
      writeLog("FATAL", "Failed to start Casaceram Desktop", err);
      try {
        dialog.showErrorBox(
          "Casaceram 1.1 — Erreur de démarrage",
          `Impossible de démarrer le logiciel :\n${err?.message || String(err)}\n\nJournal : ${LOG_FILE || "Casaceram/logs"}`
        );
      } catch {
        // ignore
      }
      app.quit();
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
