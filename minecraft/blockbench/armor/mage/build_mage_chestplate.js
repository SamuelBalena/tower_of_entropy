const fs = require("fs");
const path = require("path");
const zlib = require("zlib");
const crypto = require("crypto");

const ROOT = "c:\\Users\\balen\\Desktop\\towerofentropy\\minecraft";
const TEX_ASSET = path.join(ROOT, "src", "main", "resources", "assets", "towerofentropy", "textures", "item", "mage_chestplate_3d.png");
const TEX_BB = path.join(ROOT, "blockbench", "armor", "mage", "mage_chestplate_3d.png");
const MODEL_PROTO = path.join(ROOT, "src", "main", "resources", "assets", "towerofentropy", "models", "item", "mage_chestplate_3d_proto.json");
const BBMODEL = path.join(ROOT, "blockbench", "armor", "mage", "mage_chestplate.bbmodel");

function hexRgba(h) {
  h = h.replace("#", "");
  return [parseInt(h.slice(0, 2), 16), parseInt(h.slice(2, 4), 16), parseInt(h.slice(4, 6), 16), 255];
}

// 1. Arcane Blue Cloth (Quadrant X:0..15, Y:0..15 — Tier-variable)
const BLUE_HIGH = hexRgba("#4D6EA8");
const BLUE_BASE = hexRgba("#314B7A");
const BLUE_SHAD = hexRgba("#1F3052");

// 2. Matte Arcane Gold / Trims, Embroidery, Clasps & Buckle (Quadrant X:16..31, Y:0..15)
const GOLD_HIGH = hexRgba("#E6C365");
const GOLD_BASE = hexRgba("#C79E3A");
const GOLD_SHAD = hexRgba("#8E6C20");

// 3. Dark Brown Leather / Belt & Cord (Quadrant X:0..15, Y:16..31)
const LEATH_HIGH = hexRgba("#6F4A30");
const LEATH_BASE = hexRgba("#543622");
const LEATH_SHAD = hexRgba("#382214");

// 4. Dark Purple-Grey / Inner Sleeves, Collar & Center Panel (Quadrant X:16..31, Y:16..31)
const DARK_MID = hexRgba("#353242");
const DARK_SHAD = hexRgba("#1F1D29");

function crc32(buf) {
  let c = 0xffffffff;
  for (let i = 0; i < buf.length; i++) {
    c ^= buf[i];
    for (let k = 0; k < 8; k++) c = (c >>> 1) ^ (0xedb88320 & -(c & 1));
  }
  return (c ^ 0xffffffff) >>> 0;
}

function pngChunk(tag, data) {
  const tagBuf = Buffer.from(tag, "ascii");
  const lenBuf = Buffer.alloc(4);
  lenBuf.writeUInt32BE(data.length, 0);
  const crcBuf = Buffer.alloc(4);
  crcBuf.writeUInt32BE(crc32(Buffer.concat([tagBuf, data])), 0);
  return Buffer.concat([lenBuf, tagBuf, data, crcBuf]);
}

function writePngRgba(filePath, w, h, pixels) {
  const raw = Buffer.alloc(h * (1 + w * 4));
  let offset = 0;
  for (let y = 0; y < h; y++) {
    raw[offset++] = 0;
    for (let x = 0; x < w; x++) {
      const [r, g, b, a] = pixels[y][x];
      if (a !== 255) throw new Error(`Non-opaque pixel at (${x},${y})`);
      raw[offset++] = r;
      raw[offset++] = g;
      raw[offset++] = b;
      raw[offset++] = a;
    }
  }
  const ihdr = Buffer.alloc(13);
  ihdr.writeUInt32BE(w, 0);
  ihdr.writeUInt32BE(h, 4);
  ihdr[8] = 8;
  ihdr[9] = 6;
  const idat = zlib.deflateSync(raw, { level: 9 });
  const png = Buffer.concat([
    Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]),
    pngChunk("IHDR", ihdr),
    pngChunk("IDAT", idat),
    pngChunk("IEND", Buffer.alloc(0)),
  ]);
  fs.mkdirSync(path.dirname(filePath), { recursive: true });
  fs.writeFileSync(filePath, png);
  return png;
}

function generateTexture() {
  const w = 32, h = 32;
  const px = Array.from({ length: h }, () => Array.from({ length: w }, () => BLUE_BASE));
  const fill = (x0, y0, x1, y1, color) => {
    for (let y = y0; y < y1; y++) for (let x = x0; x < x1; x++) px[y][x] = color;
  };

  // QUADRANT 1 (0..15, 0..15): ARCANE BLUE CLOTH
  fill(0, 0, 8, 8, BLUE_BASE);
  fill(0, 0, 8, 2, BLUE_HIGH);
  fill(0, 2, 2, 6, BLUE_HIGH);
  fill(0, 6, 8, 8, BLUE_SHAD);
  fill(6, 2, 8, 8, BLUE_SHAD);

  fill(8, 0, 16, 8, BLUE_BASE);
  fill(8, 0, 16, 2, BLUE_HIGH);
  fill(8, 6, 16, 8, BLUE_SHAD);

  fill(0, 8, 16, 16, BLUE_SHAD);
  fill(2, 10, 14, 14, BLUE_BASE);

  // QUADRANT 2 (16..31, 0..15): MATTE ARCANE GOLD (Trims, clasps, buckle, embroidery)
  fill(16, 0, 24, 8, GOLD_BASE);
  fill(16, 0, 24, 2, GOLD_HIGH);
  fill(16, 6, 24, 8, GOLD_SHAD);

  fill(24, 0, 32, 8, GOLD_SHAD);
  fill(25, 1, 31, 7, GOLD_HIGH);
  fill(26, 2, 30, 6, GOLD_BASE);

  fill(16, 8, 24, 16, GOLD_BASE);
  fill(16, 8, 18, 16, GOLD_HIGH);
  fill(22, 8, 24, 16, GOLD_SHAD);

  fill(24, 8, 32, 16, GOLD_SHAD);
  fill(26, 10, 30, 14, GOLD_BASE);

  // QUADRANT 3 (0..15, 16..31): DARK BROWN LEATHER (Belt & front cord)
  fill(0, 16, 16, 24, LEATH_SHAD);
  fill(0, 18, 16, 22, LEATH_BASE);
  fill(0, 18, 16, 19, LEATH_HIGH);
  fill(0, 24, 16, 32, LEATH_SHAD);
  fill(2, 26, 14, 30, LEATH_BASE);

  // QUADRANT 4 (16..31, 16..31): DARK PURPLE-GREY (Inner sleeves, collar, center chest panel)
  fill(16, 16, 24, 24, DARK_MID);
  fill(16, 22, 24, 24, DARK_SHAD);
  fill(22, 16, 24, 24, DARK_SHAD);
  fill(24, 16, 32, 32, DARK_SHAD);
  fill(16, 24, 24, 32, DARK_MID);

  const png = writePngRgba(TEX_ASSET, w, h, px);
  writePngRgba(TEX_BB, w, h, px);
  return { png, px };
}

const PUV = {
  BLUE_CLOTH: [0.5, 0.5, 7.5, 7.5],
  BLUE_DRAPE: [8.5, 0.5, 15.5, 7.5],
  BLUE_SHAD: [0.5, 8.5, 15.5, 15.5],
  BLUE_HIGH: [0.5, 0.5, 7.5, 1.8],

  GOLD_BAND: [16.5, 0.5, 23.5, 7.5],
  GOLD_BUCKLE: [24.5, 0.5, 31.5, 7.5],
  GOLD_VERT: [16.5, 8.5, 23.5, 15.5],
  GOLD_SHAD: [24.5, 8.5, 31.5, 15.5],

  LEATH_BELT: [0.5, 16.5, 15.5, 23.5],

  DARK_SLEEVE: [16.5, 16.5, 23.5, 23.5],
  DARK_FLOOR: [24.5, 16.5, 31.5, 31.5],
  DARK_REF: [16.5, 24.5, 23.5, 31.5],
};

function faces(side, top, bottom, front, back) {
  return {
    north: front || side,
    south: back || side,
    east: side,
    west: side,
    up: top || side,
    down: bottom || top || side,
  };
}

function cube(group, name, from, to, faceMap, origin) {
  for (let i = 0; i < 3; i++) {
    if (!(from[i] < to[i])) throw new Error(`Invalid cube on ${name}: from=${from} to=${to}`);
  }
  return {
    group,
    name,
    from: from.map((v) => Math.round(v * 1000) / 1000),
    to: to.map((v) => Math.round(v * 1000) / 1000),
    faces: faceMap,
    origin,
    guide: group === "reference",
  };
}

function buildMageChestplate() {
  const els = [];
  const BODY_PIVOT = [8, 14, 8];
  const RARM_PIVOT = [3, 12, 8];
  const LARM_PIVOT = [13, 12, 8];

  const B = (name, f, t, fm) => els.push(cube("body", name, f, t, fm, BODY_PIVOT));
  const R = (name, f, t, fm) => els.push(cube("right_arm", name, f, t, fm, RARM_PIVOT));
  const L = (name, f, t, fm) => els.push(cube("left_arm", name, f, t, fm, LARM_PIVOT));

  // =========================================================================
  // GROUP 1: BODY (around steve_body_ref [4..12, 2..14, 6..10])
  // =========================================================================
  // 1. Fitted Arcane-Blue Front Tunic + Dark Inner Center Panel + Vertical Gold Placket & Embroidery
  B("tunic_front_w", [3.98, 3.6, 5.58], [6.8, 13.5, 5.98], faces(PUV.BLUE_CLOTH, PUV.BLUE_HIGH, PUV.BLUE_SHAD));
  B("tunic_front_e", [9.2, 3.6, 5.58], [12.02, 13.5, 5.98], faces(PUV.BLUE_CLOTH, PUV.BLUE_HIGH, PUV.BLUE_SHAD));
  B("tunic_center_dark", [6.8, 3.6, 5.66], [9.2, 13.5, 5.98], faces(PUV.DARK_SLEEVE));
  // Gold vertical placket borders
  B("placket_gold_w", [6.55, 3.6, 5.5], [6.85, 11.4, 5.66], faces(PUV.GOLD_VERT));
  B("placket_gold_e", [9.15, 3.6, 5.5], [9.45, 11.4, 5.66], faces(PUV.GOLD_VERT));
  // Subtle geometric gold embroidery bars on center placket
  for (const [etag, y0, y1] of [["e1", 4.6, 5.0], ["e2", 6.2, 6.6], ["e3", 7.8, 8.2], ["e4", 9.4, 9.8]]) {
    B(`placket_emb_${etag}`, [7.15, y0, 5.54], [8.85, y1, 5.66], faces(PUV.GOLD_BAND));
  }

  // 2. High Open Collar with Gold Upper Trim (Y: 14.02..16.35 — 3.90 units below mage_hat rear brim at Y=20.25!)
  B("collar_back_blue", [4.6, 14.02, 10.15], [11.4, 16.05, 10.6], faces(PUV.BLUE_DRAPE, PUV.BLUE_HIGH, PUV.DARK_FLOOR, PUV.DARK_FLOOR, PUV.BLUE_DRAPE));
  B("collar_side_w_blue", [4.6, 14.02, 6.1], [5.1, 16.05, 10.15], faces(PUV.BLUE_DRAPE, PUV.BLUE_HIGH, PUV.DARK_FLOOR));
  B("collar_side_e_blue", [10.9, 14.02, 6.1], [11.4, 16.05, 10.15], faces(PUV.BLUE_DRAPE, PUV.BLUE_HIGH, PUV.DARK_FLOOR));
  B("collar_back_gold", [4.55, 16.05, 10.12], [11.45, 16.35, 10.65], faces(PUV.GOLD_BAND));
  B("collar_side_w_gold", [4.55, 16.05, 6.05], [5.15, 16.35, 10.12], faces(PUV.GOLD_BAND));
  B("collar_side_e_gold", [10.85, 16.05, 6.05], [11.45, 16.35, 10.12], faces(PUV.GOLD_BAND));

  // 3. Flat & Clean Back Plate (Z = 10.42, +0.42 beyond Steve Z=10.0, for mage_scroll offset!)
  B("tunic_back_flat", [3.98, 3.6, 10.02], [12.02, 13.5, 10.42], faces(PUV.BLUE_CLOTH, PUV.BLUE_HIGH, PUV.BLUE_SHAD));

  // 4. Short Shoulder Mantle (Front lapels + 2 diamond gold clasps + brown cord; Back V-drape at Z=10.54)
  B("mantle_front_w", [3.98, 11.45, 5.42], [6.6, 13.9, 5.58], faces(PUV.BLUE_DRAPE));
  B("mantle_front_e", [9.4, 11.45, 5.42], [12.02, 13.9, 5.58], faces(PUV.BLUE_DRAPE));
  B("mantle_front_gold_w", [3.98, 11.15, 5.4], [6.6, 11.45, 5.58], faces(PUV.GOLD_BAND));
  B("mantle_front_gold_e", [9.4, 11.15, 5.4], [12.02, 11.45, 5.58], faces(PUV.GOLD_BAND));
  // Two diamond gold clasps + thin brown leather cord
  B("mantle_clasp_w", [5.65, 11.1, 5.26], [6.55, 12.0, 5.44], faces(PUV.GOLD_BUCKLE));
  B("mantle_clasp_e", [9.45, 11.1, 5.26], [10.35, 12.0, 5.44], faces(PUV.GOLD_BUCKLE));
  B("mantle_cord", [6.55, 11.4, 5.38], [9.45, 11.72, 5.54], faces(PUV.LEATH_BELT));

  // Back mantle V-drape (low-profile Z = 10.54, +0.54 beyond Steve Z=10.0)
  B("mantle_back_top", [3.98, 11.55, 10.42], [12.02, 13.9, 10.54], faces(PUV.BLUE_DRAPE));
  B("mantle_back_v_mid", [5.2, 10.85, 10.42], [10.8, 11.55, 10.54], faces(PUV.BLUE_DRAPE));
  B("mantle_back_v_tip", [6.6, 10.35, 10.42], [9.4, 10.85, 10.54], faces(PUV.BLUE_DRAPE));
  B("mantle_back_gold_w", [3.98, 11.25, 10.42], [5.4, 11.55, 10.56], faces(PUV.GOLD_BAND));
  B("mantle_back_gold_e", [10.6, 11.25, 10.42], [12.02, 11.55, 10.56], faces(PUV.GOLD_BAND));
  B("mantle_back_gold_v_l", [5.2, 10.6, 10.42], [6.8, 10.9, 10.56], faces(PUV.GOLD_BAND));
  B("mantle_back_gold_v_r", [9.2, 10.6, 10.42], [10.8, 10.9, 10.56], faces(PUV.GOLD_BAND));
  B("mantle_back_gold_tip", [6.6, 10.1, 10.42], [9.4, 10.38, 10.56], faces(PUV.GOLD_BAND));

  // 5. Clean Leather Belt (NO hip pouches! +0.55 front/back, +0.40 sides) + Gold Buckle
  B("belt_front", [3.6, 2.2, 5.45], [12.4, 3.6, 5.98], faces(PUV.LEATH_BELT));
  B("belt_back", [3.6, 2.2, 10.02], [12.4, 3.6, 10.55], faces(PUV.LEATH_BELT));
  B("belt_side_w", [3.6, 2.2, 5.98], [3.98, 3.6, 10.02], faces(PUV.LEATH_BELT));
  B("belt_side_e", [12.02, 2.2, 5.98], [12.4, 3.6, 10.02], faces(PUV.LEATH_BELT));
  B("belt_buckle_gold", [6.85, 2.05, 5.18], [9.15, 3.75, 5.45], faces(PUV.GOLD_BUCKLE));

  // 6. Split Arcane-Blue Coat Tails (Y: -1.4..2.2, internal clearance 0.30 front/back & 0.28 sides for mage_leggings!)
  // Front split panels (straight vertical slit X: 7.45..8.55) with gold inner & bottom trim
  B("tail_front_w", [3.65, -1.1, 5.42], [7.25, 2.2, 5.7], faces(PUV.BLUE_CLOTH, PUV.BLUE_DRAPE, PUV.BLUE_SHAD));
  B("tail_front_e", [8.75, -1.1, 5.42], [12.35, 2.2, 5.7], faces(PUV.BLUE_CLOTH, PUV.BLUE_DRAPE, PUV.BLUE_SHAD));
  B("tail_front_gold_in_w", [7.25, -1.1, 5.4], [7.5, 2.2, 5.7], faces(PUV.GOLD_VERT));
  B("tail_front_gold_in_e", [8.5, -1.1, 5.4], [8.75, 2.2, 5.7], faces(PUV.GOLD_VERT));
  B("tail_front_gold_bot_w", [3.65, -1.4, 5.4], [7.5, -1.1, 5.72], faces(PUV.GOLD_BAND));
  B("tail_front_gold_bot_e", [8.5, -1.4, 5.4], [12.35, -1.1, 5.72], faces(PUV.GOLD_BAND));

  // Back split panels (stepped triangular center split) with gold bottom trim
  B("tail_back_top", [3.65, 1.0, 10.3], [12.35, 2.2, 10.58], faces(PUV.BLUE_CLOTH));
  B("tail_back_mid_w", [3.65, -0.05, 10.3], [7.7, 1.0, 10.58], faces(PUV.BLUE_CLOTH));
  B("tail_back_mid_e", [8.3, -0.05, 10.3], [12.35, 1.0, 10.58], faces(PUV.BLUE_CLOTH));
  B("tail_back_low_w", [3.65, -1.1, 10.3], [7.15, -0.05, 10.58], faces(PUV.BLUE_CLOTH));
  B("tail_back_low_e", [8.85, -1.1, 10.3], [12.35, -0.05, 10.58], faces(PUV.BLUE_CLOTH));
  B("tail_back_gold_bot_w", [3.65, -1.4, 10.28], [7.15, -1.1, 10.6], faces(PUV.GOLD_BAND));
  B("tail_back_gold_bot_e", [8.85, -1.4, 10.28], [12.35, -1.1, 10.6], faces(PUV.GOLD_BAND));

  // Side blue skirt connectors (internal clearance 0.28 -> X: 3.52..3.72 & 12.28..12.48)
  B("tail_side_w", [3.52, -1.1, 5.7], [3.72, 2.2, 10.3], faces(PUV.BLUE_DRAPE));
  B("tail_side_e", [12.28, -1.1, 5.7], [12.48, 2.2, 10.3], faces(PUV.BLUE_DRAPE));
  B("tail_side_gold_w", [3.5, -1.4, 5.7], [3.72, -1.1, 10.3], faces(PUV.GOLD_BAND));
  B("tail_side_gold_e", [12.28, -1.4, 5.7], [12.5, -1.1, 10.3], faces(PUV.GOLD_BAND));

  // =========================================================================
  // GROUPS 2 & 3: RIGHT ARM ([0..4, 2..14, 6..10]) & LEFT ARM ([12..16, 2..14, 6..10])
  // =========================================================================
  function buildArm(fn, isRight) {
    const ax0 = isRight ? 0.0 : 12.0;
    const ax1 = isRight ? 4.0 : 16.0;
    const tag = isRight ? "r" : "l";

    const spanX = (outA, outB) => {
      const a = isRight ? ax0 + outA : ax1 - outB;
      const b = isRight ? ax0 + outB : ax1 - outA;
      return [a, b];
    };

    // 1. Sleek Structured Cloth Shoulder Mantle Cap (Y: 10.55..14.55)
    const [mTop0, mTop1] = spanX(-0.45, 3.65);
    fn(`shoulder_${tag}_top`, [mTop0, 14.02, 5.55], [mTop1, 14.55, 10.45], faces(PUV.BLUE_DRAPE));
    const [mOut0, mOut1] = spanX(-0.52, -0.02);
    const [mFb0, mFb1] = spanX(-0.02, 3.85);
    fn(`shoulder_${tag}_out`, [mOut0, 10.85, 5.55], [mOut1, 14.02, 10.45], faces(PUV.BLUE_CLOTH));
    fn(`shoulder_${tag}_front`, [mFb0, 10.85, 5.48], [mFb1, 14.02, 5.98], faces(PUV.BLUE_CLOTH));
    fn(`shoulder_${tag}_back`, [mFb0, 10.85, 10.02], [mFb1, 14.02, 10.52], faces(PUV.BLUE_CLOTH));
    // Gold lower shoulder trim
    const [mgOut0, mgOut1] = spanX(-0.58, -0.02);
    fn(`shoulder_${tag}_gold_out`, [mgOut0, 10.55, 5.5], [mgOut1, 10.85, 10.5], faces(PUV.GOLD_BAND));
    fn(`shoulder_${tag}_gold_front`, [mFb0, 10.55, 5.44], [mFb1, 10.85, 5.98], faces(PUV.GOLD_BAND));
    fn(`shoulder_${tag}_gold_back`, [mFb0, 10.55, 10.02], [mFb1, 10.85, 10.56], faces(PUV.GOLD_BAND));

    // 2. Fitted Dark Purple-Grey Inner Sleeve (+0.18, Y: 4.4..10.55, leaves hand Y: 2.0..4.4 uncovered)
    const [sOut0, sOut1] = spanX(-0.18, -0.02);
    const [sFb0, sFb1] = spanX(-0.02, 3.98);
    fn(`sleeve_${tag}_dark_out`, [sOut0, 4.4, 5.82], [sOut1, 10.55, 10.18], faces(PUV.DARK_SLEEVE));
    fn(`sleeve_${tag}_dark_front`, [sFb0, 4.4, 5.82], [sFb1, 10.55, 5.98], faces(PUV.DARK_SLEEVE));
    fn(`sleeve_${tag}_dark_back`, [sFb0, 4.4, 10.02], [sFb1, 10.55, 10.18], faces(PUV.DARK_SLEEVE));

    // 3. Stepped Arcane-Blue Forearm Cuff (Y: 4.4..7.65) with Gold Rims & Outer Stepped Gold Peak
    const [cOut0, cOut1] = spanX(-0.42, -0.18);
    const [cFb0, cFb1] = spanX(-0.18, 3.7);
    fn(`cuff_${tag}_blue_out`, [cOut0, 4.7, 5.6], [cOut1, 6.85, 10.4], faces(PUV.BLUE_CLOTH));
    fn(`cuff_${tag}_blue_front`, [cFb0, 4.7, 5.56], [cFb1, 6.85, 5.82], faces(PUV.BLUE_CLOTH));
    fn(`cuff_${tag}_blue_back`, [cFb0, 4.7, 10.18], [cFb1, 6.85, 10.44], faces(PUV.BLUE_CLOTH));

    // Bottom & top gold rims
    for (const [rtag, y0, y1] of [["bot", 4.4, 4.7], ["top", 6.85, 7.15]]) {
      const [gOut0, gOut1] = spanX(-0.48, -0.18);
      fn(`cuff_${tag}_gold_${rtag}_out`, [gOut0, y0, 5.54], [gOut1, y1, 10.46], faces(PUV.GOLD_BAND));
      fn(`cuff_${tag}_gold_${rtag}_front`, [cFb0, y0, 5.5], [cFb1, y1, 5.82], faces(PUV.GOLD_BAND));
      fn(`cuff_${tag}_gold_${rtag}_back`, [cFb0, y0, 10.18], [cFb1, y1, 10.5], faces(PUV.GOLD_BAND));
    }
    // Outer side stepped gold peak (SIDE view signature detail)
    const [pkOut0, pkOut1] = spanX(-0.48, -0.18);
    fn(`cuff_${tag}_outer_peak_blue`, [pkOut0, 7.15, 7.15], [pkOut1, 7.45, 8.85], faces(PUV.BLUE_DRAPE));
    fn(`cuff_${tag}_outer_peak_gold`, [pkOut0, 7.45, 7.35], [pkOut1, 7.72, 8.65], faces(PUV.GOLD_BAND));
  }

  buildArm(R, true);
  buildArm(L, false);

  // =========================================================================
  // REFERENCE GUIDES (hidden, excluded from game JSON)
  // =========================================================================
  els.push(cube("reference", "steve_body_ref", [4, 2, 6], [12, 14, 10], faces(PUV.DARK_REF), BODY_PIVOT));
  els.push(cube("reference", "steve_right_arm_ref", [0, 2, 6], [4, 14, 10], faces(PUV.DARK_REF), RARM_PIVOT));
  els.push(cube("reference", "steve_left_arm_ref", [12, 2, 6], [16, 14, 10], faces(PUV.DARK_REF), LARM_PIVOT));
  // mage_hat rear brim sits 6.25 above neck base (14.0 + 6.25 = 20.25)
  els.push(cube("reference", "mage_hat_brim_clearance_ref", [0, 20.25, 0], [16, 20.95, 16], faces(PUV.DARK_REF), BODY_PIVOT));

  return els;
}

const DISPLAY = {
  thirdperson_righthand: { rotation: [45, 45, 0], translation: [0, 1.5, 0], scale: [0.42, 0.42, 0.42] },
  thirdperson_lefthand: { rotation: [45, -135, 0], translation: [0, 1.5, 0], scale: [0.42, 0.42, 0.42] },
  firstperson_righthand: { rotation: [0, 135, 0], translation: [0, 1.8, 0], scale: [0.4, 0.4, 0.4] },
  firstperson_lefthand: { rotation: [0, -45, 0], translation: [0, 1.8, 0], scale: [0.4, 0.4, 0.4] },
  ground: { rotation: [0, 0, 0], translation: [0, 2.5, 0], scale: [0.4, 0.4, 0.4] },
  gui: { rotation: [18, -148, 0], translation: [0, 0.1, 0], scale: [0.66, 0.66, 0.66] },
  fixed: { rotation: [0, 180, 0], translation: [0, 0, 0], scale: [0.64, 0.64, 0.64] },
};

function detUuid(seed) {
  const h = crypto.createHash("sha256").update(seed).digest("hex");
  return `${h.slice(0, 8)}-${h.slice(8, 12)}-4${h.slice(13, 16)}-a${h.slice(17, 20)}-${h.slice(20, 32)}`;
}

function validateAndExport(allElements, png) {
  const REQUIRED_FACES = ["north", "south", "east", "west", "up", "down"];
  const armorElements = allElements.filter((e) => !e.guide);

  const steveByGroup = {
    body: { name: "steve_body", from: [4.01, 2.01, 6.01], to: [11.99, 13.99, 9.99] },
    right_arm: { name: "steve_right_arm", from: [0.01, 2.01, 6.01], to: [3.99, 13.99, 9.99] },
    left_arm: { name: "steve_left_arm", from: [12.01, 2.01, 6.01], to: [15.99, 13.99, 9.99] },
  };
  for (const e of armorElements) {
    const sb = steveByGroup[e.group];
    const ox = Math.min(e.to[0], sb.to[0]) - Math.max(e.from[0], sb.from[0]);
    const oy = Math.min(e.to[1], sb.to[1]) - Math.max(e.from[1], sb.from[1]);
    const oz = Math.min(e.to[2], sb.to[2]) - Math.max(e.from[2], sb.from[2]);
    if (ox > 0 && oy > 0 && oz > 0) {
      throw new Error(`Cube ${e.name} collides with ${sb.name} interior! (${e.from} -> ${e.to})`);
    }
  }

  let minX = Infinity, minY = Infinity, minZ = Infinity;
  let maxX = -Infinity, maxY = -Infinity, maxZ = -Infinity;
  const counts = { body: 0, right_arm: 0, left_arm: 0, reference: 0 };

  for (const e of allElements) {
    counts[e.group]++;
    for (let i = 0; i < 3; i++) {
      if (e.from[i] < -16 || e.to[i] > 32) throw new Error(`Out of [-16,32] bounds on ${e.name}`);
    }
    if (!e.guide) {
      minX = Math.min(minX, e.from[0]);
      minY = Math.min(minY, e.from[1]);
      minZ = Math.min(minZ, e.from[2]);
      maxX = Math.max(maxX, e.to[0]);
      maxY = Math.max(maxY, e.to[1]);
      maxZ = Math.max(maxZ, e.to[2]);
    }
    for (const f of REQUIRED_FACES) {
      const uv = e.faces[f];
      if (!uv || uv.length !== 4) throw new Error(`Missing face ${f} on ${e.name}`);
      for (const c of uv) {
        if (c < 0 || c > 32) throw new Error(`Pixel UV out of [0,32] on ${e.name}.${f}: ${uv}`);
      }
    }
  }

  const mcElements = armorElements.map((e) => ({
    name: e.name,
    from: e.from,
    to: e.to,
    faces: Object.fromEntries(
      Object.entries(e.faces).map(([k, uv]) => [
        k,
        { uv: uv.map((c) => Math.round((c * 16 / 32) * 1000) / 1000), texture: "#0" },
      ])
    ),
  }));

  fs.mkdirSync(path.dirname(MODEL_PROTO), { recursive: true });
  fs.writeFileSync(
    MODEL_PROTO,
    JSON.stringify(
      {
        credit: "Tower of Entropy - mage_chestplate_3d_proto",
        texture_size: [32, 32],
        textures: {
          "0": "towerofentropy:item/mage_chestplate_3d",
          particle: "towerofentropy:item/mage_chestplate_3d",
        },
        elements: mcElements,
        display: DISPLAY,
      },
      null,
      2
    )
  );

  const groupChildren = { body: [], right_arm: [], left_arm: [], reference: [] };
  const bbElements = allElements.map((e, idx) => {
    const uid = detUuid(`toe.mage_chestplate.${idx}.${e.name}`);
    groupChildren[e.group].push(uid);
    return {
      name: e.name,
      box_uv: false,
      rescale: false,
      locked: e.guide,
      visibility: !e.guide,
      export: !e.guide,
      from: e.from,
      to: e.to,
      autouv: 0,
      color: e.guide ? 7 : 0,
      origin: e.origin,
      faces: Object.fromEntries(Object.entries(e.faces).map(([k, uv]) => [k, { uv, texture: 0 }])),
      type: "cube",
      uuid: uid,
    };
  });

  const makeGroup = (name, origin, color, isRef) => ({
    name,
    origin,
    color,
    uuid: detUuid(`toe.mage_chestplate.group.${name}`),
    export: !isRef,
    mirror_uv: false,
    isOpen: !isRef,
    locked: isRef,
    visibility: !isRef,
    autouv: 0,
    children: groupChildren[name],
  });

  const outliner = [
    makeGroup("body", [8, 14, 8], 0, false),
    makeGroup("right_arm", [3, 12, 8], 1, false),
    makeGroup("left_arm", [13, 12, 8], 2, false),
    makeGroup("reference", [8, 14, 8], 7, true),
  ];

  fs.mkdirSync(path.dirname(BBMODEL), { recursive: true });
  fs.writeFileSync(
    BBMODEL,
    JSON.stringify(
      {
        meta: { format_version: "4.10", model_format: "java_block", box_uv: false },
        name: "mage_chestplate",
        resolution: { width: 32, height: 32 },
        elements: bbElements,
        outliner,
        textures: [
          {
            path: "mage_chestplate_3d.png",
            name: "mage_chestplate_3d.png",
            folder: "item",
            namespace: "towerofentropy",
            id: "0",
            width: 32,
            height: 32,
            uv_width: 32,
            uv_height: 32,
            particle: true,
            render_mode: "default",
            visible: true,
            mode: "bitmap",
            saved: true,
            uuid: detUuid("toe.mage_chestplate.tex0"),
            source: `data:image/png;base64,${png.toString("base64")}`,
          },
        ],
        display: DISPLAY,
      },
      null,
      2
    )
  );

  return { armorElements, counts, minX, maxX, minY, maxY, minZ, maxZ };
}

function renderOrthoPreview(armorElements, texPx, outPath) {
  const W = 960, H = 280;
  const bg = [248, 249, 251, 255];
  const img = Array.from({ length: H }, () => Array.from({ length: W }, () => bg));

  const sampleTex = (uv, u, v, shade) => {
    const tx = Math.max(0, Math.min(31, Math.floor(uv[0] + u * (uv[2] - uv[0]))));
    const ty = Math.max(0, Math.min(31, Math.floor(uv[1] + v * (uv[3] - uv[1]))));
    const c = texPx[ty][tx];
    return [
      Math.min(255, Math.round(c[0] * shade)),
      Math.min(255, Math.round(c[1] * shade)),
      Math.min(255, Math.round(c[2] * shade)),
      255,
    ];
  };

  const scale = 11.2;
  const views = [
    { cx: 120, cy: 145, type: "front" },
    { cx: 310, cy: 145, type: "side" },
    { cx: 500, cy: 145, type: "back" },
    { cx: 690, cy: 145, type: "top" },
  ];

  for (const v of views) {
    for (let py = 10; py < H - 10; py++) {
      for (let px = v.cx - 110; px < v.cx + 110; px++) {
        if (px < 0 || px >= W) continue;
        let bestDepth = Infinity;
        let bestColor = null;
        for (const e of armorElements) {
          const [x0, y0, z0] = e.from;
          const [x1, y1, z1] = e.to;
          if (v.type === "front") {
            const wx = 8 - (px - v.cx) / scale;
            const wy = 7.4 - (py - v.cy) / scale;
            if (wx >= x0 && wx <= x1 && wy >= y0 && wy <= y1 && z0 < bestDepth) {
              bestDepth = z0;
              const edge = (wx - x0 < 0.09 || x1 - wx < 0.09 || wy - y0 < 0.09 || y1 - wy < 0.09) ? 0.8 : 1.0;
              bestColor = sampleTex(e.faces.north, (x1 - wx) / (x1 - x0), (y1 - wy) / (y1 - y0), edge);
            }
          } else if (v.type === "side") {
            const wz = 8 + (px - v.cx) / scale;
            const wy = 7.4 - (py - v.cy) / scale;
            if (wz >= z0 && wz <= z1 && wy >= y0 && wy <= y1 && x0 < bestDepth) {
              bestDepth = x0;
              const edge = (wz - z0 < 0.09 || z1 - wz < 0.09 || wy - y0 < 0.09 || y1 - wy < 0.09) ? 0.8 : 1.0;
              bestColor = sampleTex(e.faces.west, (wz - z0) / (z1 - z0), (y1 - wy) / (y1 - y0), 0.94 * edge);
            }
          } else if (v.type === "back") {
            const wx = 8 + (px - v.cx) / scale;
            const wy = 7.4 - (py - v.cy) / scale;
            if (wx >= x0 && wx <= x1 && wy >= y0 && wy <= y1 && -z1 < bestDepth) {
              bestDepth = -z1;
              const edge = (wx - x0 < 0.09 || x1 - wx < 0.09 || wy - y0 < 0.09 || y1 - wy < 0.09) ? 0.8 : 1.0;
              bestColor = sampleTex(e.faces.south, (wx - x0) / (x1 - x0), (y1 - wy) / (y1 - y0), 0.92 * edge);
            }
          } else if (v.type === "top") {
            const wx = 8 + (px - v.cx) / scale;
            const wz = 8 - (py - v.cy) / scale;
            if (wx >= x0 && wx <= x1 && wz >= z0 && wz <= z1 && -y1 < bestDepth) {
              bestDepth = -y1;
              const edge = (wx - x0 < 0.09 || x1 - wx < 0.09 || wz - z0 < 0.09 || z1 - wz < 0.09) ? 0.8 : 1.0;
              bestColor = sampleTex(e.faces.up, (wx - x0) / (x1 - x0), (wz - z0) / (z1 - z0), 1.02 * edge);
            }
          }
        }
        if (bestColor) img[py][px] = bestColor;
      }
    }
  }

  for (let ty = 0; ty < 32; ty++) {
    for (let tx = 0; tx < 32; tx++) {
      for (let dy = 0; dy < 4; dy++) {
        for (let dx = 0; dx < 4; dx++) {
          img[76 + ty * 4 + dy][810 + tx * 4 + dx] = texPx[ty][tx];
        }
      }
    }
  }

  writePngRgba(outPath, W, H, img);
}

const { png, px } = generateTexture();
const allElements = buildMageChestplate();
const info = validateAndExport(allElements, png);
const previewPath = "C:\\Users\\balen\\.gemini\\antigravity\\brain\\8226f6ce-88df-440b-b43e-f73da3d3ce40\\scratch\\mage_chestplate_preview.png";
renderOrthoPreview(info.armorElements, px, previewPath);

console.log(`Cubes: body=${info.counts.body}, right_arm=${info.counts.right_arm}, left_arm=${info.counts.left_arm}, total_exported=${info.armorElements.length} (+ ${info.counts.reference} hidden reference guides)`);
console.log(`Total outer bounds: ${(info.maxX - info.minX).toFixed(2)} x ${(info.maxY - info.minY).toFixed(2)} x ${(info.maxZ - info.minZ).toFixed(2)} (X: ${info.minX}..${info.maxX}, Y: ${info.minY}..${info.maxY}, Z: ${info.minZ}..${info.maxZ})`);
console.log(`Texture size: 32x32 (${png.length} bytes, 100% opaque)`);
