import fs from "node:fs";
import path from "node:path";
import zlib from "node:zlib";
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

function paethPredictor(a, b, c) {
  const p = a + b - c;
  const pa = Math.abs(p - a);
  const pb = Math.abs(p - b);
  const pc = Math.abs(p - c);
  if (pa <= pb && pa <= pc) return a;
  if (pb <= pc) return b;
  return c;
}

/**
 * Decodes an 8-bit non-interlaced RGB or RGBA PNG buffer into raw RGBA pixel bytes.
 */
function decodePngToRgba(pngBuffer) {
  const sig = "89504e470d0a1a0a";
  if (pngBuffer.subarray(0, 8).toString("hex") !== sig) return null;
  let width = 0;
  let height = 0;
  let bitDepth = 0;
  let colorType = 0;
  let interlace = 0;
  const idatChunks = [];
  let offset = 8;
  while (offset + 8 <= pngBuffer.length) {
    const len = pngBuffer.readUInt32BE(offset);
    const type = pngBuffer.subarray(offset + 4, offset + 8).toString("ascii");
    const dataStart = offset + 8;
    const dataEnd = dataStart + len;
    if (dataEnd > pngBuffer.length) break;
    if (type === "IHDR") {
      width = pngBuffer.readUInt32BE(dataStart);
      height = pngBuffer.readUInt32BE(dataStart + 4);
      bitDepth = pngBuffer[dataStart + 8];
      colorType = pngBuffer[dataStart + 9];
      interlace = pngBuffer[dataStart + 12];
    } else if (type === "IDAT") {
      idatChunks.push(pngBuffer.subarray(dataStart, dataEnd));
    } else if (type === "IEND") {
      break;
    }
    offset = dataEnd + 4;
  }
  if (bitDepth !== 8 || interlace !== 0 || (colorType !== 6 && colorType !== 2)) {
    return null;
  }
  const bpp = colorType === 6 ? 4 : 3;
  const stride = width * bpp;
  const raw = zlib.inflateSync(Buffer.concat(idatChunks));
  const recon = Buffer.alloc(height * stride);
  let inPos = 0;
  for (let y = 0; y < height; y++) {
    const filter = raw[inPos++];
    const rowOff = y * stride;
    for (let x = 0; x < stride; x++) {
      const val = raw[inPos++];
      const a = x >= bpp ? recon[rowOff + x - bpp] : 0;
      const b = y > 0 ? recon[rowOff - stride + x] : 0;
      const c = x >= bpp && y > 0 ? recon[rowOff - stride + x - bpp] : 0;
      let out = val;
      if (filter === 1) out = (val + a) & 0xff;
      else if (filter === 2) out = (val + b) & 0xff;
      else if (filter === 3) out = (val + ((a + b) >> 1)) & 0xff;
      else if (filter === 4) out = (val + paethPredictor(a, b, c)) & 0xff;
      recon[rowOff + x] = out;
    }
  }
  const rgba = Buffer.alloc(width * height * 4);
  for (let i = 0, j = 0; i < width * height; i++, j += bpp) {
    rgba[i * 4] = recon[j];
    rgba[i * 4 + 1] = recon[j + 1];
    rgba[i * 4 + 2] = recon[j + 2];
    rgba[i * 4 + 3] = bpp === 4 ? recon[j + 3] : 255;
  }
  return { width, height, rgba };
}

function resizeRgbaBox(src, dstSize) {
  const dst = Buffer.alloc(dstSize * dstSize * 4);
  const scaleX = src.width / dstSize;
  const scaleY = src.height / dstSize;
  for (let dy = 0; dy < dstSize; dy++) {
    const sy0 = Math.floor(dy * scaleY);
    const sy1 = Math.max(sy0 + 1, Math.min(src.height, Math.ceil((dy + 1) * scaleY)));
    for (let dx = 0; dx < dstSize; dx++) {
      const sx0 = Math.floor(dx * scaleX);
      const sx1 = Math.max(sx0 + 1, Math.min(src.width, Math.ceil((dx + 1) * scaleX)));
      let r = 0, g = 0, b = 0, a = 0, count = 0;
      for (let sy = sy0; sy < sy1; sy++) {
        for (let sx = sx0; sx < sx1; sx++) {
          const idx = (sy * src.width + sx) * 4;
          r += src.rgba[idx];
          g += src.rgba[idx + 1];
          b += src.rgba[idx + 2];
          a += src.rgba[idx + 3];
          count++;
        }
      }
      const outIdx = (dy * dstSize + dx) * 4;
      dst[outIdx] = Math.round(r / count);
      dst[outIdx + 1] = Math.round(g / count);
      dst[outIdx + 2] = Math.round(b / count);
      dst[outIdx + 3] = Math.round(a / count);
    }
  }
  return dst;
}

/**
 * Encodes an RGBA image as a classic 32-bit BGRA Windows ICO DIB (BITMAPINFOHEADER + XOR + AND masks).
 * Required by NSIS makensis & Windows Shell for crisp 16/32/48/64 icons without PNG-only ICO quirks.
 */
function buildIcoDibFrame(rgba, size) {
  const header = Buffer.alloc(40);
  header.writeUInt32LE(40, 0);          // biSize
  header.writeInt32LE(size, 4);         // biWidth
  header.writeInt32LE(size * 2, 8);     // biHeight (XOR + AND)
  header.writeUInt16LE(1, 12);          // biPlanes
  header.writeUInt16LE(32, 14);         // biBitCount
  header.writeUInt32LE(0, 16);          // biCompression = BI_RGB
  const xorSize = size * size * 4;
  const andRowBytes = Math.ceil(size / 32) * 4;
  const andSize = andRowBytes * size;
  header.writeUInt32LE(xorSize + andSize, 20);

  const xorMask = Buffer.alloc(xorSize);
  const andMask = Buffer.alloc(andSize);
  // ICO DIB rows are stored bottom-up
  for (let y = 0; y < size; y++) {
    const srcY = size - 1 - y;
    for (let x = 0; x < size; x++) {
      const s = (srcY * size + x) * 4;
      const d = (y * size + x) * 4;
      xorMask[d] = rgba[s + 2];     // B
      xorMask[d + 1] = rgba[s + 1]; // G
      xorMask[d + 2] = rgba[s];     // R
      xorMask[d + 3] = rgba[s + 3]; // A
      if (rgba[s + 3] < 128) {
        const byteIdx = y * andRowBytes + (x >> 3);
        andMask[byteIdx] |= 0x80 >> (x & 7);
      }
    }
  }
  return Buffer.concat([header, xorMask, andMask]);
}

/**
 * Builds a standard multi-resolution Windows ICO (16, 32, 48, 64 classic 32-bit DIB + 256 PNG)
 * for 100% compatibility with NSIS makensis, Windows 10/11 Explorer, taskbar, and shortcuts.
 */
function buildIcoFromPngBuffer(pngBuffer) {
  const width = pngBuffer.readUInt32BE(16);
  const height = pngBuffer.readUInt32BE(20);
  const frames = [];
  const decoded = decodePngToRgba(pngBuffer);
  if (decoded) {
    for (const sz of [16, 32, 48, 64]) {
      const scaled = resizeRgbaBox(decoded, sz);
      frames.push({ size: sz, data: buildIcoDibFrame(scaled, sz) });
    }
  }
  frames.push({ size: width >= 256 || height >= 256 ? 0 : width, data: pngBuffer });

  const header = Buffer.alloc(6);
  header.writeUInt16LE(0, 0);
  header.writeUInt16LE(1, 2);
  header.writeUInt16LE(frames.length, 4);

  const dirEntries = [];
  let dataOffset = 6 + frames.length * 16;
  for (const frame of frames) {
    const entry = Buffer.alloc(16);
    entry.writeUInt8(frame.size >= 256 ? 0 : frame.size, 0);
    entry.writeUInt8(frame.size >= 256 ? 0 : frame.size, 1);
    entry.writeUInt8(0, 2);
    entry.writeUInt8(0, 3);
    entry.writeUInt16LE(1, 4);
    entry.writeUInt16LE(32, 6);
    entry.writeUInt32LE(frame.data.length, 8);
    entry.writeUInt32LE(dataOffset, 12);
    dirEntries.push(entry);
    dataOffset += frame.data.length;
  }

  return Buffer.concat([header, ...dirEntries, ...frames.map((f) => f.data)]);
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
