/**
 * Generates placeholder PWA icons as solid-color PNGs using only Node built-ins.
 * Replace public/icons/ with real artwork before a production release.
 * Brand color: terracotta #b8552e = rgb(184, 85, 46)
 */
import { crc32, deflateSync } from "node:zlib";
import { writeFileSync, mkdirSync } from "fs";
import { join, dirname } from "path";
import { fileURLToPath } from "url";

const __dirname = dirname(fileURLToPath(import.meta.url));
const OUT_DIR = join(__dirname, "..", "public", "icons");

function chunk(type, data) {
  const len = Buffer.allocUnsafe(4);
  len.writeUInt32BE(data.length, 0);
  const t = Buffer.from(type, "ascii");
  const crcBuf = Buffer.allocUnsafe(4);
  crcBuf.writeUInt32BE(crc32(Buffer.concat([t, data])), 0);
  return Buffer.concat([len, t, data, crcBuf]);
}

/**
 * Creates a minimal valid RGB PNG of the given size filled with a solid color.
 */
function solidPNG(size, r, g, b) {
  const sig = Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]);

  const ihdr = Buffer.allocUnsafe(13);
  ihdr.writeUInt32BE(size, 0);
  ihdr.writeUInt32BE(size, 4);
  ihdr[8] = 8;  // bit depth
  ihdr[9] = 2;  // color type: RGB
  ihdr[10] = 0; // compression
  ihdr[11] = 0; // filter
  ihdr[12] = 0; // interlace

  // Raw scanlines: filter byte (0) + width*3 bytes per row
  const raw = Buffer.allocUnsafe(size * (1 + size * 3));
  for (let y = 0; y < size; y++) {
    const base = y * (1 + size * 3);
    raw[base] = 0;
    for (let x = 0; x < size; x++) {
      raw[base + 1 + x * 3] = r;
      raw[base + 1 + x * 3 + 1] = g;
      raw[base + 1 + x * 3 + 2] = b;
    }
  }

  return Buffer.concat([
    sig,
    chunk("IHDR", ihdr),
    chunk("IDAT", deflateSync(raw)),
    chunk("IEND", Buffer.alloc(0)),
  ]);
}

mkdirSync(OUT_DIR, { recursive: true });

// Terracotta brand color: #b8552e
const [R, G, B] = [184, 85, 46];
writeFileSync(join(OUT_DIR, "icon-192.png"), solidPNG(192, R, G, B));
writeFileSync(join(OUT_DIR, "icon-512.png"), solidPNG(512, R, G, B));
writeFileSync(join(OUT_DIR, "icon-512-maskable.png"), solidPNG(512, R, G, B));

console.log("✓ Icons written to public/icons/ (placeholder — replace with real artwork)");
