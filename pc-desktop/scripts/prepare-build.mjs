import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const desktopRoot = path.resolve(__dirname, "..");
const repoRoot = path.resolve(desktopRoot, "..");
const pcWebDir = path.join(repoRoot, "pc-web");
const appUiDir = path.join(desktopRoot, "app-ui");
const assetsDir = path.join(desktopRoot, "assets");
const logoSrc = path.join(repoRoot, "app", "src", "main", "res", "drawable", "img_casaceram_invoice_white.png");
const fallbackLogoSrc = path.join(repoRoot, "app", "src", "main", "res", "drawable", "ic_casaceram_fg.png");

function copyRecursive(src, dst) {
  fs.mkdirSync(dst, { recursive: true });
  for (const entry of fs.readdirSync(src, { withFileTypes: true })) {
    if (entry.name.endsWith(".test.mjs") || entry.name === "README.md" || entry.name.endsWith(".bat") || entry.name.endsWith(".ps1") || entry.name.endsWith(".sh")) {
      continue;
    }
    const s = path.join(src, entry.name);
    const d = path.join(dst, entry.name);
    if (entry.isDirectory()) {
      copyRecursive(s, d);
    } else {
      fs.copyFileSync(s, d);
    }
  }
}

/**
 * Wraps a PNG buffer inside a valid Windows Vista/10/11 ICO container (single PNG entry).
 * Windows 10 natively decodes embedded PNG frames inside .ico files without needing native binaries.
 */
function buildIcoFromPngBuffer(pngBuffer) {
  // Parse PNG IHDR width/height (bytes 16..23)
  const width = pngBuffer.readUInt32BE(16);
  const height = pngBuffer.readUInt32BE(20);
  const header = Buffer.alloc(6);
  header.writeUInt16LE(0, 0); // reserved
  header.writeUInt16LE(1, 2); // type = ICO
  header.writeUInt16LE(1, 4); // count = 1 image

  const entry = Buffer.alloc(16);
  entry.writeUInt8(width >= 256 ? 0 : width, 0);
  entry.writeUInt8(height >= 256 ? 0 : height, 1);
  entry.writeUInt8(0, 2); // palette
  entry.writeUInt8(0, 3); // reserved
  entry.writeUInt16LE(1, 4); // color planes
  entry.writeUInt16LE(32, 6); // bits per pixel
  entry.writeUInt32LE(pngBuffer.length, 8); // size of image data
  entry.writeUInt32LE(22, 12); // offset = 6 + 16

  return Buffer.concat([header, entry, pngBuffer]);
}

// 1. Copy pc-web UI into pc-desktop/app-ui
if (fs.existsSync(appUiDir)) {
  fs.rmSync(appUiDir, { recursive: true, force: true });
}
copyRecursive(pcWebDir, appUiDir);

// 2. Copy Casaceram clean white logo into desktop assets + app-ui/assets and generate Windows icon.ico
fs.mkdirSync(assetsDir, { recursive: true });
const chosenLogo = fs.existsSync(logoSrc) ? logoSrc : fallbackLogoSrc;
if (fs.existsSync(chosenLogo)) {
  const pngBuf = fs.readFileSync(chosenLogo);
  fs.writeFileSync(path.join(assetsDir, "icon.png"), pngBuf);
  fs.writeFileSync(path.join(assetsDir, "icon.ico"), buildIcoFromPngBuffer(pngBuf));
  const uiAssetsDir = path.join(appUiDir, "assets");
  fs.mkdirSync(uiAssetsDir, { recursive: true });
  fs.writeFileSync(path.join(uiAssetsDir, "casaceram-logo.png"), pngBuf);
  console.log(`[prepare-build] Synced UI and generated Windows icon.ico from ${path.basename(chosenLogo)}`);
} else {
  console.warn("[prepare-build] Warning: Casaceram PNG logo not found; continuing without custom icon.");
}
