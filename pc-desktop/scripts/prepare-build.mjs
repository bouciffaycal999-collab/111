import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const desktopRoot = path.resolve(__dirname, "..");
const repoRoot = path.resolve(desktopRoot, "..");
const pcWebDir = path.join(repoRoot, "pc-web");
const appUiDir = path.join(desktopRoot, "app-ui");
const assetsDir = path.join(desktopRoot, "assets");

// Always prefer the official CASACERAM DDS FAI DECO logos!
const logoCandidates = [
  path.join(pcWebDir, "assets", "casaceram-logo.png"),
  path.join(repoRoot, "app", "src", "main", "res", "drawable", "img_casaceram_minimal_logo.png"),
  path.join(repoRoot, "app", "src", "main", "res", "drawable", "ic_casaceram_fg.png"),
];
const wideLogoCandidates = [
  path.join(pcWebDir, "assets", "casaceram-logo-wide.png"),
  path.join(repoRoot, "app", "src", "main", "res", "drawable", "img_casaceram_logo_wide.png"),
];

function copyRecursive(src, dst) {
  fs.mkdirSync(dst, { recursive: true });
  for (const entry of fs.readdirSync(src, { withFileTypes: true })) {
    if (
      entry.name.endsWith(".test.mjs") ||
      entry.name === "README.md" ||
      entry.name.endsWith(".bat") ||
      entry.name.endsWith(".ps1") ||
      entry.name.endsWith(".sh") ||
      entry.name === "data" ||
      entry.name === "firebase-sync.js"
    ) {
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
 * Wraps a PNG buffer inside a valid Windows Vista/10/11 ICO container (PNG entry).
 * Windows 10/11 natively decodes embedded PNG frames inside .ico files without needing native binaries.
 */
function buildIcoFromPngBuffer(pngBuffer) {
  const width = pngBuffer.readUInt32BE(16);
  const height = pngBuffer.readUInt32BE(20);
  const header = Buffer.alloc(6);
  header.writeUInt16LE(0, 0); // reserved
  header.writeUInt16LE(1, 2); // type = ICO
  header.writeUInt16LE(1, 4); // count = 1 image

  const entry = Buffer.alloc(16);
  entry.writeUInt8(width >= 256 ? 0 : width, 0);
  entry.writeUInt8(height >= 256 ? 0 : height, 1);
  entry.writeUInt8(0, 2);
  entry.writeUInt8(0, 3);
  entry.writeUInt16LE(1, 4);
  entry.writeUInt16LE(32, 6);
  entry.writeUInt32LE(pngBuffer.length, 8);
  entry.writeUInt32LE(22, 12);

  return Buffer.concat([header, entry, pngBuffer]);
}

// 1. Copy complete pc-web UI into pc-desktop/app-ui
if (fs.existsSync(appUiDir)) {
  fs.rmSync(appUiDir, { recursive: true, force: true });
}
copyRecursive(pcWebDir, appUiDir);

// 2. Sync official CASACERAM DDS FAI DECO logo & generate Windows icon.ico
fs.mkdirSync(assetsDir, { recursive: true });
const uiAssetsDir = path.join(appUiDir, "assets");
fs.mkdirSync(uiAssetsDir, { recursive: true });

const chosenLogo = logoCandidates.find((p) => fs.existsSync(p));
if (chosenLogo) {
  const pngBuf = fs.readFileSync(chosenLogo);
  fs.writeFileSync(path.join(assetsDir, "icon.png"), pngBuf);
  fs.writeFileSync(path.join(assetsDir, "icon.ico"), buildIcoFromPngBuffer(pngBuf));
  fs.writeFileSync(path.join(uiAssetsDir, "casaceram-logo.png"), pngBuf);
  console.log(`[prepare-build] Generated icon.ico + icon.png from ${path.basename(chosenLogo)}`);
} else {
  throw new Error("[prepare-build] Missing official CASACERAM logo PNG!");
}

const chosenWide = wideLogoCandidates.find((p) => fs.existsSync(p));
if (chosenWide) {
  fs.copyFileSync(chosenWide, path.join(uiAssetsDir, "casaceram-logo-wide.png"));
}

// 3. Fail-fast integrity verification: ensure all required desktop logiciel files exist
const requiredFiles = [
  "index.html",
  "styles.css",
  "js/app.js",
  "js/pos-domain.js",
  "js/catalog-seed-v11.js",
  "js/lan-sync.js",
  "js/invoice-template.js",
  "js/invoice-studio-ui.js",
  "assets/casaceram-logo.png",
  "assets/casaceram-logo-wide.png",
];
for (const rel of requiredFiles) {
  const full = path.join(appUiDir, rel);
  if (!fs.existsSync(full)) {
    throw new Error(`[prepare-build] Required UI asset missing after sync: ${rel}`);
  }
}
console.log(`[prepare-build] Verified all ${requiredFiles.length} core desktop logiciel files.`);
