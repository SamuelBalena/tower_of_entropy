const fs = require("fs");
const path = require("path");
const zlib = require("zlib");
const crypto = require("crypto");

const ROOT = "c:\\Users\\balen\\Desktop\\towerofentropy\\minecraft";
const TEX_ASSET = path.join(ROOT, "src", "main", "resources", "assets", "towerofentropy", "textures", "item", "mage_leggings_3d.png");
const TEX_BB = path.join(ROOT, "blockbench", "armor", "mage", "mage_leggings_3d.png");
const MODEL_PROTO = path.join(ROOT, "src", "main", "resources", "assets", "towerofentropy", "models", "item", "mage_leggings_3d_proto.json");
const BBMODEL = path.join(ROOT, "blockbench", "armor", "mage", "mage_leggings.bbmodel");

function hexRgba(h) {
  h = h.replace("#", "");
  return [parseInt(h.slice(0, 2), 16), parseInt(h.slice(2, 4), 16), parseInt(h.slice(4, 6), 16), 255];
}

// 1. Arcane Blue Cloth / Thigh Panels (Quadrant X:0..15, Y:0..15 — Tier-variable)
const BLUE_HIGH = hexRgba("#4D6EA8");
const BLUE_BASE = hexRgba("#314B7A");
const BLUE_SHAD = hexRgba("#1F3052");

// 2. Matte Arcane Gold / Knee Frames, Thigh Trims & Rivets (Quadrant X:16..31, Y:0..15)
const GOLD_HIGH = hexRgba("#E6C365");
const GOLD_BASE = hexRgba("#C79E3A");
const GOLD_SHAD = hexRgba("#8E6C20");

// 3. Dark Brown Leather / Two Back Straps per Leg (Quadrant X:0..15, Y:16..31)
const LEATH_HIGH = hexRgba("#6F4A30");
const LEATH_BASE = hexRgba("#543622");
const LEATH_SHAD = hexRgba("#382214");

// 4. Dark Purple-Grey / Trousers Base, Waist & Knee Pad Core (Quadrant X:16..31, Y:16..31)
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
  const px = Array.from({ length: h }, () => Array.from({ length: w }, () => DARK_MID));
  const fill = (x0, y0, x1, y1, color) => {
    for (let y = y0; y < y1; y++) for (let x = x0; x < x1; x++) px[y][x] = color;
  };

  // QUADRANT 1 (0..15, 0..15): ARCANE BLUE CLOTH (Thigh panels with subtle corner rivets)
  fill(0, 0, 8, 8, BLUE_BASE);
  fill(0, 0, 8, 2, BLUE_HIGH);
  fill(0, 2, 2, 6, BLUE_HIGH);
  fill(0, 6, 8, 8, BLUE_SHAD);
  fill(6, 2, 8, 8, BLUE_SHAD);
  px[2][2] = BLUE_SHAD;
  px[2][5] = BLUE_SHAD;
  px[5][2] = BLUE_SHAD;
  px[5][5] = BLUE_SHAD;

  fill(8, 0, 16, 16, BLUE_BASE);
  fill(8, 0, 16, 2, BLUE_HIGH);
  fill(8, 14, 16, 16, BLUE_SHAD);
  fill(0, 8, 8, 16, BLUE_SHAD);
  fill(2, 10, 6, 14, BLUE_BASE);

  // QUADRANT 2 (16..31, 0..15): MATTE ARCANE GOLD (Knee frames & thigh trims)
  fill(16, 0, 24, 8, GOLD_BASE);
  fill(16, 0, 24, 2, GOLD_HIGH);
  fill(16, 6, 24, 8, GOLD_SHAD);

  fill(24, 0, 32, 8, GOLD_SHAD);
  fill(25, 1, 31, 7, GOLD_BASE);
  fill(25, 1, 30, 2, GOLD_HIGH);

  fill(16, 8, 24, 16, GOLD_BASE);
  fill(16, 8, 18, 16, GOLD_HIGH);
  fill(22, 8, 24, 16, GOLD_SHAD);

  fill(24, 8, 32, 16, GOLD_SHAD);
  fill(26, 10, 30, 14, GOLD_BASE);

  // QUADRANT 3 (0..15, 16..31): DARK BROWN LEATHER (Two horizontal back straps)
  fill(0, 16, 16, 24, LEATH_SHAD);
  fill(0, 18, 16, 22, LEATH_BASE);
  fill(0, 18, 16, 19, LEATH_HIGH);
  fill(0, 24, 16, 32, LEATH_SHAD);
  fill(2, 26, 14, 30, LEATH_BASE);

  // QUADRANT 4 (16..31, 16..31): DARK PURPLE-GREY (Trousers base, waist & knee pad core)
  fill(16, 16, 24, 24, DARK_MID);
  fill(16, 22, 24, 24, DARK_SHAD);
  fill(22, 16, 24, 24, DARK_SHAD);

  // (24..31, 16..23): Knee center pad with subtle beveled shading
  fill(24, 16, 32, 24, DARK_SHAD);
  fill(25, 17, 31, 23, DARK_MID);
  px[18][26] = DARK_SHAD;
  px[18][29] = DARK_SHAD;
  px[21][26] = DARK_SHAD;
  px[21][29] = DARK_SHAD;

  fill(16, 24, 24, 32, DARK_MID);
  fill(24, 24, 32, 32, DARK_SHAD);

  const png = writePngRgba(TEX_ASSET, w, h, px);
  writePngRgba(TEX_BB, w, h, px);
  return { png, px };
}

const PUV = {
  BLUE_PANEL: [0.5, 0.5, 7.5, 7.5],
  BLUE_HIGH: [0.5, 0.5, 7.5, 1.8],
  BLUE_SHAD: [0.5, 6.2, 7.5, 7.5],

  GOLD_BAND: [16.5, 0.5, 23.5, 7.5],
  GOLD_VERT: [16.5, 8.5, 23.5, 15.5],
  GOLD_SHAD: [24.5, 8.5, 31.5, 15.5],

  LEATH_STRAP: [0.5, 16.5, 15.5, 23.5],

  DARK_CLOTH: [16.5, 16.5, 23.5, 23.5],
  DARK_KNEE: [24.5, 16.5, 31.5, 23.5],
  DARK_RIM: [24.5, 24.5, 31.5, 31.5],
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

function buildMageLeggings() {
  const els = [];
  const WAIST_PIVOT = [8, 12, 8];
  const RLEG_PIVOT = [6, 12, 8];
  const LLEG_PIVOT = [10, 12, 8];

  const W = (name, f, t, fm) => els.push(cube("waist", name, f, t, fm, WAIST_PIVOT));
  const R = (name, f, t, fm) => els.push(cube("right_leg", name, f, t, fm, RLEG_PIVOT));
  const L = (name, f, t, fm) => els.push(cube("left_leg", name, f, t, fm, LLEG_PIVOT));

  // =========================================================================
  // GROUP 1: WAIST (tight +0.16 dark purple-grey pelvic base, inside 0.28/0.30 coat tails)
  // =========================================================================
  W("waist_dark_front", [3.84, 10.6, 5.84], [12.16, 13.0, 5.98], faces(PUV.DARK_CLOTH));
  W("waist_dark_back", [3.84, 10.6, 10.02], [12.16, 13.0, 10.16], faces(PUV.DARK_CLOTH));
  W("waist_dark_w", [3.84, 10.6, 5.98], [3.98, 13.0, 10.02], faces(PUV.DARK_CLOTH));
  W("waist_dark_e", [12.02, 10.6, 5.98], [12.16, 13.0, 10.02], faces(PUV.DARK_CLOTH));
  W("waist_rim_front", [3.86, 12.65, 5.82], [12.14, 13.02, 5.98], faces(PUV.DARK_RIM));
  W("waist_rim_back", [3.86, 12.65, 10.02], [12.14, 13.02, 10.18], faces(PUV.DARK_RIM));

  // =========================================================================
  // GROUPS 2 & 3: RIGHT LEG ([4..8, 0..12, 6..10]) & LEFT LEG ([8..12, 0..12, 6..10])
  // =========================================================================
  function buildLeg(fn, isRight) {
    const lx0 = isRight ? 4.0 : 8.0;
    const lx1 = isRight ? 8.0 : 12.0;
    const tag = isRight ? "r" : "l";

    const spanX = (outA, outB) => {
      const a = isRight ? lx0 + outA : lx1 - outB;
      const b = isRight ? lx0 + outB : lx1 - outA;
      return [a, b];
    };

    // 1. Tight Dark Purple-Grey Trousers Base (+0.16 clearance, Y: 5.00..10.60; clean cutoff at Y=5.00!)
    const [mOut0, mOut1] = spanX(-0.16, -0.02);
    const [mFb0, mFb1] = spanX(-0.02, 3.92);
    fn(`leg_${tag}_dark_out`, [mOut0, 5.0, 5.84], [mOut1, 10.6, 10.16], faces(PUV.DARK_CLOTH));
    fn(`leg_${tag}_dark_front`, [mFb0, 5.0, 5.84], [mFb1, 10.6, 5.98], faces(PUV.DARK_CLOTH));
    fn(`leg_${tag}_dark_back`, [mFb0, 5.0, 10.02], [mFb1, 10.6, 10.16], faces(PUV.DARK_CLOTH));

    // 2. Arcane-Blue Thigh Panels with Gold Trim
    // Upper slim section under coat tails (Y: 8.60..9.95 -> +0.22 front <= 0.30, +0.22 side <= 0.28!)
    const [tUp0, tUp1] = spanX(0.35, 3.45);
    fn(`thigh_${tag}_upper_slim`, [tUp0, 8.6, 5.78], [tUp1, 9.95, 5.84], faces(PUV.BLUE_PANEL));
    const [tUpOut0, tUpOut1] = spanX(-0.22, -0.16);
    fn(`thigh_${tag}_upper_out_slim`, [tUpOut0, 8.6, 5.84], [tUpOut1, 9.95, 8.65], faces(PUV.BLUE_PANEL));

    // Lower exposed section below coat tails (Y: 6.75..8.60 -> +0.34 front, +0.30 side)
    const [tLow0, tLow1] = spanX(0.28, 3.52);
    fn(`thigh_${tag}_front_blue`, [tLow0, 6.75, 5.66], [tLow1, 8.6, 5.84], faces(PUV.BLUE_PANEL, PUV.BLUE_HIGH, PUV.BLUE_SHAD));
    const [tTrim0, tTrim1] = spanX(0.12, 0.28);
    fn(`thigh_${tag}_gold_trim`, [tTrim0, 6.75, 5.64], [tTrim1, 8.6, 5.84], faces(PUV.GOLD_VERT));
    const [tOut0, tOut1] = spanX(-0.3, -0.16);
    fn(`thigh_${tag}_outer_blue`, [tOut0, 6.75, 5.8], [tOut1, 8.6, 8.75], faces(PUV.BLUE_PANEL, PUV.BLUE_HIGH, PUV.BLUE_SHAD));

    // 3. Two Horizontal Brown Leather Back Straps (Y: 7.75..8.20 and 6.15..6.60)
    for (const [stag, y0, y1] of [["thigh", 7.75, 8.2], ["knee", 6.15, 6.6]]) {
      const [sOut0, sOut1] = spanX(-0.22, -0.16);
      fn(`strap_${tag}_${stag}_back`, [mFb0, y0, 10.16], [mFb1, y1, 10.28], faces(PUV.LEATH_STRAP));
      fn(`strap_${tag}_${stag}_out`, [sOut0, y0, 8.75], [sOut1, y1, 10.28], faces(PUV.LEATH_STRAP));
    }

    // 4. Compact Knee Guard (Y: 5.20..7.45 — octagonal gold frame + chamfered dark purple-grey pad)
    const [gWide0, gWide1] = spanX(0.18, 3.62);
    const [gTall0, gTall1] = spanX(0.55, 3.25);
    fn(`knee_${tag}_gold_wide`, [gWide0, 5.52, 5.48], [gWide1, 7.12, 5.76], faces(PUV.GOLD_BAND, PUV.GOLD_BAND, PUV.GOLD_SHAD));
    fn(`knee_${tag}_gold_tall`, [gTall0, 5.2, 5.48], [gTall1, 7.45, 5.76], faces(PUV.GOLD_VERT, PUV.GOLD_BAND, PUV.GOLD_SHAD));

    const [kPad0, kPad1] = spanX(0.62, 3.18);
    fn(`knee_${tag}_dark_pad`, [kPad0, 5.55, 5.32], [kPad1, 7.1, 5.48], faces(PUV.DARK_KNEE));
  }

  buildLeg(R, true);
  buildLeg(L, false);

  // =========================================================================
  // REFERENCE GUIDES (hidden, excluded from game JSON)
  // =========================================================================
  els.push(cube("reference", "steve_right_leg_ref", [4, 0, 6], [8, 12, 10], faces(PUV.DARK_REF), RLEG_PIVOT));
  els.push(cube("reference", "steve_left_leg_ref", [8, 0, 6], [12, 12, 10], faces(PUV.DARK_REF), LLEG_PIVOT));
  // mage_chestplate coat tails: Y=8.60..12.20, internal clearance 0.30 front/back (Z: 5.70..10.30) & 0.28 side (X: 3.72..12.28)
  els.push(cube("reference", "chestplate_coattails_clearance_ref", [3.72, 8.6, 5.7], [12.28, 12.2, 10.3], faces(PUV.DARK_REF), WAIST_PIVOT));

  return els;
}

const DISPLAY = {
  thirdperson_righthand: { rotation: [45, 45, 0], translation: [0, 1.5, 0], scale: [0.5, 0.5, 0.5] },
  thirdperson_lefthand: { rotation: [45, -135, 0], translation: [0, 1.5, 0], scale: [0.5, 0.5, 0.5] },
  firstperson_righthand: { rotation: [0, 135, 0], translation: [0, 1.8, 0], scale: [0.48, 0.48, 0.48] },
  firstperson_lefthand: { rotation: [0, -45, 0], translation: [0, 1.8, 0], scale: [0.48, 0.48, 0.48] },
  ground: { rotation: [0, 0, 0], translation: [0, 2.5, 0], scale: [0.45, 0.45, 0.45] },
  gui: { rotation: [18, -148, 0], translation: [0, -0.5, 0], scale: [0.95, 0.95, 0.95] },
  fixed: { rotation: [0, 180, 0], translation: [0, -0.5, 0], scale: [0.85, 0.85, 0.85] },
};

function detUuid(seed) {
  const h = crypto.createHash("sha256").update(seed).digest("hex");
  return `${h.slice(0, 8)}-${h.slice(8, 12)}-4${h.slice(13, 16)}-a${h.slice(17, 20)}-${h.slice(20, 32)}`;
}

function validateAndExport(allElements, png) {
  const REQUIRED_FACES = ["north", "south", "east", "west", "up", "down"];
  const armorElements = allElements.filter((e) => !e.guide);

  const steveLegs = [
    { name: "steve_right_leg", from: [4.01, 0.01, 6.01], to: [7.99, 11.99, 9.99] },
    { name: "steve_left_leg", from: [8.01, 0.01, 6.01], to: [11.99, 11.99, 9.99] },
  ];
  for (const e of armorElements) {
    for (const sl of steveLegs) {
      const ox = Math.min(e.to[0], sl.to[0]) - Math.max(e.from[0], sl.from[0]);
      const oy = Math.min(e.to[1], sl.to[1]) - Math.max(e.from[1], sl.from[1]);
      const oz = Math.min(e.to[2], sl.to[2]) - Math.max(e.from[2], sl.from[2]);
      if (ox > 0 && oy > 0 && oz > 0) {
        throw new Error(`Cube ${e.name} collides with ${sl.name} interior! (${e.from} -> ${e.to})`);
      }
    }
  }

  let minX = Infinity, minY = Infinity, minZ = Infinity;
  let maxX = -Infinity, maxY = -Infinity, maxZ = -Infinity;
  const counts = { waist: 0, right_leg: 0, left_leg: 0, reference: 0 };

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
        credit: "Tower of Entropy - mage_leggings_3d_proto",
        texture_size: [32, 32],
        textures: {
          "0": "towerofentropy:item/mage_leggings_3d",
          particle: "towerofentropy:item/mage_leggings_3d",
        },
        elements: mcElements,
        display: DISPLAY,
      },
      null,
      2
    )
  );

  const groupChildren = { waist: [], right_leg: [], left_leg: [], reference: [] };
  const bbElements = allElements.map((e, idx) => {
    const uid = detUuid(`toe.mage_leggings.${idx}.${e.name}`);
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
    uuid: detUuid(`toe.mage_leggings.group.${name}`),
    export: !isRef,
    mirror_uv: false,
    isOpen: !isRef,
    locked: isRef,
    visibility: !isRef,
    autouv: 0,
    children: groupChildren[name],
  });

  const outliner = [
    makeGroup("waist", [8, 12, 8], 0, false),
    makeGroup("right_leg", [6, 12, 8], 1, false),
    makeGroup("left_leg", [10, 12, 8], 2, false),
    makeGroup("reference", [8, 12, 8], 7, true),
  ];

  fs.mkdirSync(path.dirname(BBMODEL), { recursive: true });
  fs.writeFileSync(
    BBMODEL,
    JSON.stringify(
      {
        meta: { format_version: "4.10", model_format: "java_block", box_uv: false },
        name: "mage_leggings",
        resolution: { width: 32, height: 32 },
        elements: bbElements,
        outliner,
        textures: [
          {
            path: "mage_leggings_3d.png",
            name: "mage_leggings_3d.png",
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
            uuid: detUuid("toe.mage_leggings.tex0"),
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
  const W = 920, H = 260;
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

  const scale = 18;
  const views = [
    { cx: 105, cy: 135, type: "front" },
    { cx: 285, cy: 135, type: "side" },
    { cx: 465, cy: 135, type: "back" },
    { cx: 645, cy: 135, type: "top" },
  ];

  for (const v of views) {
    for (let py = 10; py < H - 10; py++) {
      for (let px = v.cx - 85; px < v.cx + 85; px++) {
        let bestDepth = Infinity;
        let bestColor = null;
        for (const e of armorElements) {
          const [x0, y0, z0] = e.from;
          const [x1, y1, z1] = e.to;
          if (v.type === "front") {
            const wx = 8 - (px - v.cx) / scale;
            const wy = 9.0 - (py - v.cy) / scale;
            if (wx >= x0 && wx <= x1 && wy >= y0 && wy <= y1 && z0 < bestDepth) {
              bestDepth = z0;
              const edge = (wx - x0 < 0.08 || x1 - wx < 0.08 || wy - y0 < 0.08 || y1 - wy < 0.08) ? 0.8 : 1.0;
              bestColor = sampleTex(e.faces.north, (x1 - wx) / (x1 - x0), (y1 - wy) / (y1 - y0), edge);
            }
          } else if (v.type === "side") {
            const wz = 8 + (px - v.cx) / scale;
            const wy = 9.0 - (py - v.cy) / scale;
            if (wz >= z0 && wz <= z1 && wy >= y0 && wy <= y1 && x0 < bestDepth) {
              bestDepth = x0;
              const edge = (wz - z0 < 0.08 || z1 - wz < 0.08 || wy - y0 < 0.08 || y1 - wy < 0.08) ? 0.8 : 1.0;
              bestColor = sampleTex(e.faces.west, (wz - z0) / (z1 - z0), (y1 - wy) / (y1 - y0), 0.94 * edge);
            }
          } else if (v.type === "back") {
            const wx = 8 + (px - v.cx) / scale;
            const wy = 9.0 - (py - v.cy) / scale;
            if (wx >= x0 && wx <= x1 && wy >= y0 && wy <= y1 && -z1 < bestDepth) {
              bestDepth = -z1;
              const edge = (wx - x0 < 0.08 || x1 - wx < 0.08 || wy - y0 < 0.08 || y1 - wy < 0.08) ? 0.8 : 1.0;
              bestColor = sampleTex(e.faces.south, (wx - x0) / (x1 - x0), (y1 - wy) / (y1 - y0), 0.92 * edge);
            }
          } else if (v.type === "top") {
            const wx = 8 + (px - v.cx) / scale;
            const wz = 8 - (py - v.cy) / scale;
            if (wx >= x0 && wx <= x1 && wz >= z0 && wz <= z1 && -y1 < bestDepth) {
              bestDepth = -y1;
              const edge = (wx - x0 < 0.08 || x1 - wx < 0.08 || wz - z0 < 0.08 || z1 - wz < 0.08) ? 0.8 : 1.0;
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
          img[66 + ty * 4 + dy][760 + tx * 4 + dx] = texPx[ty][tx];
        }
      }
    }
  }

  writePngRgba(outPath, W, H, img);
}

const { png, px } = generateTexture();
const allElements = buildMageLeggings();
const info = validateAndExport(allElements, png);
const previewPath = "C:\\Users\\balen\\.gemini\\antigravity\\brain\\8226f6ce-88df-440b-b43e-f73da3d3ce40\\scratch\\mage_leggings_preview.png";
renderOrthoPreview(info.armorElements, px, previewPath);

console.log(`Cubes: waist=${info.counts.waist}, right_leg=${info.counts.right_leg}, left_leg=${info.counts.left_leg}, total_exported=${info.armorElements.length} (+ ${info.counts.reference} hidden reference guides)`);
console.log(`Total outer bounds: ${(info.maxX - info.minX).toFixed(2)} x ${(info.maxY - info.minY).toFixed(2)} x ${(info.maxZ - info.minZ).toFixed(2)} (X: ${info.minX}..${info.maxX}, Y: ${info.minY}..${info.maxY}, Z: ${info.minZ}..${info.maxZ})`);
console.log(`Texture size: 32x32 (${png.length} bytes, 100% opaque)`);
