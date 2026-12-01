#!/usr/bin/env node
// Casaceram POS — Universal Local Network (LAN) & Online Web Server
// Zero external dependencies (pure Node.js). Works on Windows, macOS, Linux, ChromeOS, Tablets & Phones.
// Launch: node server.mjs [port]

import http from "node:http";
import fs from "node:fs";
import path from "node:path";
import os from "node:os";
import { fileURLToPath } from "node:url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const ROOT_DIR = path.resolve(__dirname);
const DATA_DIR = path.join(ROOT_DIR, "data");
const DB_FILE = path.join(DATA_DIR, "casaceram-web-db.json");
const PORT = Math.max(1024, Math.min(65535, parseInt(process.argv[2] || process.env.PORT || "8173", 10) || 8173));
const MAX_BODY_BYTES = 16 * 1024 * 1024; // 16 MB cap (supports product photos)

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
};

function getLocalLanUrls(port) {
  const urls = [];
  const ifaces = os.networkInterfaces();
  for (const list of Object.values(ifaces)) {
    for (const addr of list || []) {
      if (addr.family === "IPv4" && !addr.internal) {
        urls.push(`http://${addr.address}:${port}`);
      }
    }
  }
  return urls;
}

function readDbSafe() {
  try {
    if (!fs.existsSync(DB_FILE)) return null;
    const raw = fs.readFileSync(DB_FILE, "utf8");
    return JSON.parse(raw);
  } catch {
    return null;
  }
}

function writeDbSafe(data) {
  fs.mkdirSync(DATA_DIR, { recursive: true });
  const tmp = `${DB_FILE}.tmp`;
  fs.writeFileSync(tmp, JSON.stringify(data, null, 2), "utf8");
  fs.renameSync(tmp, DB_FILE);
}

function sendJson(res, statusCode, obj) {
  const body = JSON.stringify(obj);
  res.writeHead(statusCode, {
    "Content-Type": "application/json; charset=utf-8",
    "Cache-Control": "no-store",
  });
  res.end(body);
}

const server = http.createServer((req, res) => {
  const parsedUrl = new URL(req.url || "/", `http://${req.headers.host || "localhost"}`);
  const pathname = decodeURIComponent(parsedUrl.pathname);

  // API: Local LAN info
  if (pathname === "/api/lan-info" && req.method === "GET") {
    return sendJson(res, 200, {
      ok: true,
      port: PORT,
      lanUrls: getLocalLanUrls(PORT),
      dbPath: DB_FILE,
    });
  }

  // API: Auto-archive every issued daily invoice into data/archives/YYYY-MM-DD/Facture_REF.html
  if (pathname === "/api/archive-invoice" && req.method === "POST") {
    let bytes = 0;
    const chunks = [];
    let aborted = false;
    req.on("data", (chunk) => {
      bytes += chunk.length;
      if (bytes > 4 * 1024 * 1024) {
        aborted = true;
        sendJson(res, 413, { ok: false, error: "Archive payload too large" });
        req.destroy();
        return;
      }
      chunks.push(chunk);
    });
    req.on("end", () => {
      if (aborted) return;
      try {
        const body = JSON.parse(Buffer.concat(chunks).toString("utf8"));
        const day = String(body.day || new Date().toISOString().slice(0, 10)).replace(/[^0-9-]/g, "").slice(0, 10) || new Date().toISOString().slice(0, 10);
        const safeName = String(body.fileName || "Facture.html").replace(/[^a-zA-Z0-9_.-]/g, "_").slice(0, 80);
        const html = String(body.html || "");
        if (!html) return sendJson(res, 400, { ok: false, error: "Missing html" });
        const dayDir = path.join(DATA_DIR, "archives", day);
        fs.mkdirSync(dayDir, { recursive: true });
        const dest = path.join(dayDir, safeName);
        fs.writeFileSync(dest, html, "utf8");
        return sendJson(res, 200, { ok: true, relativePath: `${day}/${safeName}`, savedPath: dest });
      } catch (err) {
        return sendJson(res, 400, { ok: false, error: err?.message || "Invalid archive payload" });
      }
    });
    return;
  }

  // API: List archived daily invoice files stored on PC
  if (pathname === "/api/archives" && req.method === "GET") {
    try {
      const rootArch = path.join(DATA_DIR, "archives");
      const list = [];
      if (fs.existsSync(rootArch)) {
        for (const dayEntry of fs.readdirSync(rootArch).sort().reverse()) {
          const dayPath = path.join(rootArch, dayEntry);
          if (!fs.statSync(dayPath).isDirectory()) continue;
          for (const fname of fs.readdirSync(dayPath)) {
            const full = path.join(dayPath, fname);
            const st = fs.statSync(full);
            if (st.isFile()) {
              list.push({ day: dayEntry, fileName: fname, relativePath: `${dayEntry}/${fname}`, sizeBytes: st.size, mtimeMs: st.mtimeMs });
            }
          }
        }
      }
      return sendJson(res, 200, { ok: true, files: list });
    } catch (err) {
      return sendJson(res, 500, { ok: false, error: err?.message || "Read failed" });
    }
  }

  // API: Persistent local DB for Web / LAN browsers
  if (pathname === "/api/local-db") {
    if (req.method === "GET") {
      const db = readDbSafe();
      return sendJson(res, 200, { ok: true, data: db });
    }
    if (req.method === "POST") {
      let bytes = 0;
      const chunks = [];
      let aborted = false;
      req.on("data", (chunk) => {
        bytes += chunk.length;
        if (bytes > MAX_BODY_BYTES) {
          aborted = true;
          sendJson(res, 413, { ok: false, error: "Payload too large" });
          req.destroy();
          return;
        }
        chunks.push(chunk);
      });
      req.on("end", () => {
        if (aborted) return;
        try {
          const raw = Buffer.concat(chunks).toString("utf8");
          const parsed = JSON.parse(raw);
          if (!parsed || typeof parsed !== "object") {
            return sendJson(res, 400, { ok: false, error: "Invalid JSON payload" });
          }
          writeDbSafe(parsed);
          return sendJson(res, 200, { ok: true, savedAt: new Date().toISOString() });
        } catch (err) {
          return sendJson(res, 400, { ok: false, error: err?.message || "Invalid JSON" });
        }
      });
      return;
    }
    return sendJson(res, 405, { ok: false, error: "Method not allowed" });
  }

  // Static file serving with strict root path confinement
  const cleanRel = pathname === "/" ? "index.html" : pathname.replace(/^\/+/, "");
  if (cleanRel.startsWith("data/") || cleanRel === "server.mjs") {
    res.writeHead(403, { "Content-Type": "text/plain; charset=utf-8" });
    return res.end("Forbidden");
  }
  const resolved = path.resolve(ROOT_DIR, cleanRel);
  if (resolved !== ROOT_DIR && !resolved.startsWith(ROOT_DIR + path.sep)) {
    res.writeHead(403, { "Content-Type": "text/plain; charset=utf-8" });
    return res.end("Forbidden");
  }

  fs.stat(resolved, (err, stat) => {
    if (err || !stat.isFile()) {
      res.writeHead(404, { "Content-Type": "text/plain; charset=utf-8" });
      return res.end("Not Found");
    }
    const ext = path.extname(resolved).toLowerCase();
    const mime = MIME_TYPES[ext] || "application/octet-stream";
    res.writeHead(200, {
      "Content-Type": mime,
      "Cache-Control": ext === ".html" ? "no-cache" : "public, max-age=60",
    });
    fs.createReadStream(resolved).pipe(res);
  });
});

server.listen(PORT, "0.0.0.0", () => {
  console.log("");
  console.log("==========================================================");
  console.log("  CASACERAM POS PRO — Serveur Web & Réseau Local (LAN)");
  console.log("==========================================================");
  console.log(`  PC Local   : http://localhost:${PORT}`);
  const lanUrls = getLocalLanUrls(PORT);
  for (const u of lanUrls) {
    console.log(`  Réseau LAN : ${u}`);
  }
  console.log(`  Base JSON  : ${DB_FILE}`);
  console.log("==========================================================");
});
