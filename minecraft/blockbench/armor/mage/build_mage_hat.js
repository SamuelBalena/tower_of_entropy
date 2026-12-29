const fs = require("fs");
const path = require("path");
const zlib = require("zlib");
const crypto = require("crypto");

const ROOT = "c:\\Users\\balen\\Desktop\\towerofentropy\\minecraft";
const TEX_ASSET = path.join(ROOT, "src", "main", "resources", "assets", "towerofentropy", "textures", "item", "mage_hat_3d.png");
const TEX_BB = path.join(ROOT, "blockbench", "armor", "mage", "mage_hat_3d.png");
const MODEL_PROTO = path.join(ROOT, "src", "main", "resources", "assets", "towerofentropy", "models", "item", "mage_hat_3d_proto.json");
const BBMODEL = path.join(ROOT, "blockbench", "armor", "mage", "mage_hat.bbmodel");

function hexRgba(h) {
  h = h.replace("#", "");
  return [parseInt(h.slice(0, 2), 16), parseInt(h.slice(2, 4), 16), parseInt(h.slice(4, 6), 16), 255];
}

// 1. Arcane Blue Cloth (Quadrant X:0..15, Y:0..15 — Tier-variable)
const BLUE_HIGH = hexRgba("#4D6EA8");
const BLUE_BASE = hexRgba("#314B7A");
const BLUE_SHAD = hexRgba("#1F3052");

// 2. Matte Arcane Gold / Diamond Clasp (Quadrant X:16..31, Y:0..15)
const GOLD_HIGH = hexRgba("#E6C365");
const GOLD_BASE = hexRgba("#C79E3A");
const GOLD_SHAD = hexRgba("#8E6C20");

// 3. Dark Brown Leather / Hatband (Quadrant X:0..15, Y:16..31)
const LEATH_HIGH = hexRgba("#6F4A30");
const LEATH_BASE = hexRgba("#543622");
const LEATH_SHAD = hexRgba("#382214");

// 4. Dark Purple-Grey / Interior & Brim Shadow (Quadrant X:16..31, Y:16..31)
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

  fill(0, 8, 8, 16, BLUE_SHAD);
  fill(1, 9, 7, 15, BLUE_BASE);
  fill(1, 9, 7, 11, BLUE_HIGH);

  fill(8, 8, 16, 16, BLUE_SHAD);
  fill(10, 10, 14, 14, BLUE_BASE);

  // QUADRANT 2 (16..31, 0..15): MATTE ARCANE GOLD (Diamond clasp)
  fill(16, 0, 24, 8, GOLD_BASE);
  fill(16, 0, 24, 2, GOLD_HIGH);
  fill(16, 6, 24, 8, GOLD_SHAD);

  fill(24, 0, 32, 8, GOLD_SHAD);
  fill(25, 1, 31, 7, GOLD_BASE);
  fill(25, 1, 30, 3, GOLD_HIGH);

  fill(16, 8, 32, 16, GOLD_SHAD);
  fill(18, 10, 30, 14, GOLD_BASE);

  // QUADRANT 3 (0..15, 16..31): DARK BROWN LEATHER (Hatband)
  fill(0, 16, 16, 24, LEATH_SHAD);
  fill(0, 18, 16, 22, LEATH_BASE);
  fill(0, 18, 16, 19, LEATH_HIGH);
  fill(0, 24, 16, 32, LEATH_SHAD);
  fill(2, 26, 14, 30, LEATH_BASE);

  // QUADRANT 4 (16..31, 16..31): DARK PURPLE-GREY (Interior & brim underside shadow)
  fill(16, 16, 24, 24, DARK_MID);
  fill(16, 22, 24, 24, DARK_SHAD);
  fill(24, 16, 32, 32, DARK_SHAD);
  fill(16, 24, 24, 32, DARK_MID);

  const png = writePngRgba(TEX_ASSET, w, h, px);
  writePngRgba(TEX_BB, w, h, px);
  return { png, px };
}

const PUV = {
  BLUE_CLOTH: [0.5, 0.5, 7.5, 7.5],
  BLUE_CROWN: [8.5, 0.5, 15.5, 7.5],
  BLUE_BRIM: [0.5, 8.5, 7.5, 15.5],
  BLUE_SHAD: [8.5, 8.5, 15.5, 15.5],
  BLUE_HIGH: [0.5, 0.5, 7.5, 1.8],

  GOLD_BAND: [16.5, 0.5, 23.5, 7.5],
  GOLD_CLASP: [24.5, 0.5, 31.5, 7.5],
  GOLD_SHAD: [16.5, 8.5, 31.5, 15.5],

  LEATH_BAND: [0.5, 16.5, 15.5, 23.5],

  DARK_UNDER: [24.5, 16.5, 31.5, 31.5],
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

function buildMageHat() {
  const els = [];
  const PIVOT = [8, 4, 8];
  const H = (name, f, t, fm) => els.push(cube("head", name, f, t, fm, PIVOT));

  // 1. WIDE OCTAGONAL / FACETED BRIM (hollow around [4..12]^3, gentle backward tilt!)
  // Front brim (Y: 11.15..11.85, highest in front so eyes stay visible under shadow)
  H("brim_front_main", [4.2, 11.15, 0.0], [11.8, 11.85, 3.98], faces(PUV.BLUE_BRIM, PUV.BLUE_CLOTH, PUV.DARK_UNDER));
  H("brim_front_diag_w", [1.5, 11.0, 1.5], [4.2, 11.7, 3.98], faces(PUV.BLUE_BRIM, PUV.BLUE_CLOTH, PUV.DARK_UNDER));
  H("brim_front_diag_e", [11.8, 11.0, 1.5], [14.5, 11.7, 3.98], faces(PUV.BLUE_BRIM, PUV.BLUE_CLOTH, PUV.DARK_UNDER));

  // Mid-side brim (Y: 10.75..11.45, left & right wings outside Steve head [4..12])
  H("brim_side_w_main", [0.0, 10.75, 4.2], [3.98, 11.45, 11.8], faces(PUV.BLUE_BRIM, PUV.BLUE_CLOTH, PUV.DARK_UNDER));
  H("brim_side_e_main", [12.02, 10.75, 4.2], [16.0, 11.45, 11.8], faces(PUV.BLUE_BRIM, PUV.BLUE_CLOTH, PUV.DARK_UNDER));
  H("brim_side_w_front_join", [1.5, 10.85, 3.98], [3.98, 11.55, 4.2], faces(PUV.BLUE_BRIM, PUV.BLUE_CLOTH, PUV.DARK_UNDER));
  H("brim_side_e_front_join", [12.02, 10.85, 3.98], [14.5, 11.55, 4.2], faces(PUV.BLUE_BRIM, PUV.BLUE_CLOTH, PUV.DARK_UNDER));

  // Rear brim (Y: 10.25..10.95, gently sloped down at back, clears future high collar!)
  H("brim_back_main", [4.2, 10.25, 12.02], [11.8, 10.95, 16.0], faces(PUV.BLUE_BRIM, PUV.BLUE_CLOTH, PUV.DARK_UNDER));
  H("brim_back_diag_w", [1.5, 10.45, 12.02], [4.2, 11.15, 14.5], faces(PUV.BLUE_BRIM, PUV.BLUE_CLOTH, PUV.DARK_UNDER));
  H("brim_back_diag_e", [11.8, 10.45, 12.02], [14.5, 11.15, 14.5], faces(PUV.BLUE_BRIM, PUV.BLUE_CLOTH, PUV.DARK_UNDER));
  H("brim_side_w_back_join", [1.5, 10.55, 11.8], [3.98, 11.25, 12.02], faces(PUV.BLUE_BRIM, PUV.BLUE_CLOTH, PUV.DARK_UNDER));
  H("brim_side_e_back_join", [12.02, 10.55, 11.8], [14.5, 11.25, 12.02], faces(PUV.BLUE_BRIM, PUV.BLUE_CLOTH, PUV.DARK_UNDER));

  // Inner dark headliner ring right above Steve's crown (Y: 12.02..12.25)
  H("hat_inner_ceiling", [3.98, 12.02, 3.98], [12.02, 12.25, 12.02], faces(PUV.DARK_UNDER));

  // 2. DARK BROWN LEATHER HATBAND & DIAMOND ARCANE GOLD CLASP
  H("hatband_base", [3.75, 12.25, 3.75], [12.25, 13.6, 12.25], faces(PUV.LEATH_BAND, PUV.BLUE_SHAD, PUV.DARK_UNDER));
  // Lower collar join covering step between brim & hatband (outside [4..12]^3)
  H("hatband_front_lip", [3.75, 11.85, 3.75], [12.25, 12.25, 3.98], faces(PUV.LEATH_BAND));
  H("hatband_back_lip", [3.75, 10.95, 12.02], [12.25, 12.25, 12.25], faces(PUV.LEATH_BAND));
  H("hatband_side_w_lip", [3.75, 11.45, 3.98], [3.98, 12.25, 12.02], faces(PUV.LEATH_BAND));
  H("hatband_side_e_lip", [12.02, 11.45, 3.98], [12.25, 12.25, 12.02], faces(PUV.LEATH_BAND));

  // Diamond / rotated-square matte arcane gold clasp centered on front (-Z)
  H("clasp_gold_wide", [7.0, 12.55, 3.42], [9.0, 13.55, 3.75], faces(PUV.GOLD_BAND, PUV.GOLD_BAND, PUV.GOLD_SHAD));
  H("clasp_gold_tall", [7.45, 12.1, 3.42], [8.55, 14.0, 3.75], faces(PUV.GOLD_BAND, PUV.GOLD_BAND, PUV.GOLD_SHAD));
  H("clasp_gold_core", [7.4, 12.5, 3.22], [8.6, 13.6, 3.42], faces(PUV.GOLD_CLASP, PUV.GOLD_BAND, PUV.GOLD_SHAD));

  // 3. CONICAL STEPPED CROWN CURVING BACKWARD TO A BENT TIP (Y: 13.60..20.25)
  H("crown_tier_1", [4.25, 13.6, 4.35], [11.75, 15.15, 11.95], faces(PUV.BLUE_CROWN, PUV.BLUE_HIGH, PUV.BLUE_SHAD));
  H("crown_tier_2", [4.85, 15.15, 5.15], [11.15, 16.65, 11.85], faces(PUV.BLUE_CROWN, PUV.BLUE_HIGH, PUV.BLUE_SHAD));
  H("crown_tier_3", [5.5, 16.65, 6.15], [10.5, 18.05, 11.85], faces(PUV.BLUE_CROWN, PUV.BLUE_HIGH, PUV.BLUE_SHAD));
  H("crown_tier_4", [6.2, 18.05, 7.45], [9.8, 19.3, 12.15], faces(PUV.BLUE_CROWN, PUV.BLUE_HIGH, PUV.BLUE_SHAD));
  H("crown_peak_bend", [6.8, 19.3, 8.8], [9.2, 20.25, 12.65], faces(PUV.BLUE_CROWN, PUV.BLUE_HIGH, PUV.BLUE_SHAD));
  // Bent tip drooping cleanly backward (+Z)
  H("crown_tip_mid", [7.1, 18.1, 12.65], [8.9, 19.6, 14.05], faces(PUV.BLUE_CLOTH, PUV.BLUE_HIGH, PUV.BLUE_SHAD));
  H("crown_tip_end", [7.4, 17.1, 13.6], [8.6, 18.45, 14.85], faces(PUV.BLUE_CLOTH, PUV.BLUE_HIGH, PUV.BLUE_SHAD));

  // 4. HIDDEN REFERENCE GUIDE: steve_head_ref (8x8x8, excluded from game JSON)
  els.push(cube("reference", "steve_head_ref", [4, 4, 4], [12, 12, 12], faces(PUV.DARK_REF), PIVOT));

  return els;
}

const DISPLAY = {
  thirdperson_righthand: { rotation: [35, 45, 0], translation: [0, 0.5, 0], scale: [0.42, 0.42, 0.42] },
  thirdperson_lefthand: { rotation: [35, -135, 0], translation: [0, 0.5, 0], scale: [0.42, 0.42, 0.42] },
  firstperson_righthand: { rotation: [0, 135, 0], translation: [0, 0.8, 0], scale: [0.4, 0.4, 0.4] },
  firstperson_lefthand: { rotation: [0, -45, 0], translation: [0, 0.8, 0], scale: [0.4, 0.4, 0.4] },
  ground: { rotation: [0, 0, 0], translation: [0, 1.5, 0], scale: [0.4, 0.4, 0.4] },
  gui: { rotation: [20, -145, 0], translation: [0, -2.5, 0], scale: [0.68, 0.68, 0.68] },
  fixed: { rotation: [0, 180, 0], translation: [0, -2.5, 0], scale: [0.65, 0.65, 0.65] },
  head: { rotation: [0, 0, 0], translation: [0, 0, 0], scale: [1.6, 1.6, 1.6] },
};

function detUuid(seed) {
  const h = crypto.createHash("sha256").update(seed).digest("hex");
  return `${h.slice(0, 8)}-${h.slice(8, 12)}-4${h.slice(13, 16)}-a${h.slice(17, 20)}-${h.slice(20, 32)}`;
}

function validateAndExport(allElements, png) {
  const REQUIRED_FACES = ["north", "south", "east", "west", "up", "down"];
  const hatElements = allElements.filter((e) => !e.guide);
  const guideElements = allElements.filter((e) => e.guide);

  for (const e of hatElements) {
    const ox = Math.min(e.to[0], 11.99) - Math.max(e.from[0], 4.01);
    const oy = Math.min(e.to[1], 11.99) - Math.max(e.from[1], 4.01);
    const oz = Math.min(e.to[2], 11.99) - Math.max(e.from[2], 4.01);
    if (ox > 0 && oy > 0 && oz > 0) {
      throw new Error(`Cube ${e.name} collides with steve_head interior! (${e.from} -> ${e.to})`);
    }
  }

  let minX = Infinity, minY = Infinity, minZ = Infinity;
  let maxX = -Infinity, maxY = -Infinity, maxZ = -Infinity;

  for (const e of allElements) {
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

  const mcElements = hatElements.map((e) => ({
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
        credit: "Tower of Entropy - mage_hat_3d_proto",
        texture_size: [32, 32],
        textures: {
          "0": "towerofentropy:item/mage_hat_3d",
          particle: "towerofentropy:item/mage_hat_3d",
        },
        elements: mcElements,
        display: DISPLAY,
      },
      null,
      2
    )
  );

  const headChildren = [];
  const refChildren = [];
  const bbElements = allElements.map((e, idx) => {
    const uid = detUuid(`toe.mage_hat.${idx}.${e.name}`);
    if (e.guide) refChildren.push(uid);
    else headChildren.push(uid);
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

  const outliner = [
    {
      name: "head",
      origin: [8, 4, 8],
      color: 0,
      uuid: detUuid("toe.mage_hat.group.head"),
      export: true,
      mirror_uv: false,
      isOpen: true,
      locked: false,
      visibility: true,
      autouv: 0,
      children: headChildren,
    },
    {
      name: "reference",
      origin: [8, 4, 8],
      color: 7,
      uuid: detUuid("toe.mage_hat.group.reference"),
      export: false,
      mirror_uv: false,
      isOpen: false,
      locked: true,
      visibility: false,
      autouv: 0,
      children: refChildren,
    },
  ];

  fs.mkdirSync(path.dirname(BBMODEL), { recursive: true });
  fs.writeFileSync(
    BBMODEL,
    JSON.stringify(
      {
        meta: { format_version: "4.10", model_format: "java_block", box_uv: false },
        name: "mage_hat",
        resolution: { width: 32, height: 32 },
        elements: bbElements,
        outliner,
        textures: [
          {
            path: "mage_hat_3d.png",
            name: "mage_hat_3d.png",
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
            uuid: detUuid("toe.mage_hat.tex0"),
            source: `data:image/png;base64,${png.toString("base64")}`,
          },
        ],
        display: DISPLAY,
      },
      null,
      2
    )
  );

  return { hatElements, minX, maxX, minY, maxY, minZ, maxZ, guideCount: guideElements.length };
}

function renderOrthoPreview(hatElements, texPx, outPath) {
  const W = 960, H = 260;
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

  const scale = 10.5;
  const views = [
    { cx: 110, cy: 135, type: "front" },
    { cx: 300, cy: 135, type: "side" },
    { cx: 490, cy: 135, type: "back" },
    { cx: 680, cy: 135, type: "top" },
  ];

  for (const v of views) {
    for (let py = 10; py < H - 10; py++) {
      for (let px = v.cx - 95; px < v.cx + 95; px++) {
        if (px < 0 || px >= W) continue;
        let bestDepth = Infinity;
        let bestColor = null;
        for (const e of hatElements) {
          const [x0, y0, z0] = e.from;
          const [x1, y1, z1] = e.to;
          if (v.type === "front") {
            const wx = 8 - (px - v.cx) / scale;
            const wy = 15.2 - (py - v.cy) / scale;
            if (wx >= x0 && wx <= x1 && wy >= y0 && wy <= y1 && z0 < bestDepth) {
              bestDepth = z0;
              const edge = (wx - x0 < 0.09 || x1 - wx < 0.09 || wy - y0 < 0.09 || y1 - wy < 0.09) ? 0.8 : 1.0;
              bestColor = sampleTex(e.faces.north, (x1 - wx) / (x1 - x0), (y1 - wy) / (y1 - y0), edge);
            }
          } else if (v.type === "side") {
            const wz = 8 + (px - v.cx) / scale;
            const wy = 15.2 - (py - v.cy) / scale;
            if (wz >= z0 && wz <= z1 && wy >= y0 && wy <= y1 && x0 < bestDepth) {
              bestDepth = x0;
              const edge = (wz - z0 < 0.09 || z1 - wz < 0.09 || wy - y0 < 0.09 || y1 - wy < 0.09) ? 0.8 : 1.0;
              bestColor = sampleTex(e.faces.west, (wz - z0) / (z1 - z0), (y1 - wy) / (y1 - y0), 0.94 * edge);
            }
          } else if (v.type === "back") {
            const wx = 8 + (px - v.cx) / scale;
            const wy = 15.2 - (py - v.cy) / scale;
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
          img[66 + ty * 4 + dy][805 + tx * 4 + dx] = texPx[ty][tx];
        }
      }
    }
  }

  writePngRgba(outPath, W, H, img);
}

const { png, px } = generateTexture();
const allElements = buildMageHat();
const info = validateAndExport(allElements, png);
const previewPath = "C:\\Users\\balen\\.gemini\\antigravity\\brain\\8226f6ce-88df-440b-b43e-f73da3d3ce40\\scratch\\mage_hat_preview.png";
renderOrthoPreview(info.hatElements, px, previewPath);

console.log(`Hat cubes (exported): ${info.hatElements.length} (+ ${info.guideCount} hidden steve_head_ref guide)`);
console.log(`Total outer bounds: ${(info.maxX - info.minX).toFixed(2)} x ${(info.maxY - info.minY).toFixed(2)} x ${(info.maxZ - info.minZ).toFixed(2)} (X: ${info.minX}..${info.maxX}, Y: ${info.minY}..${info.maxY}, Z: ${info.minZ}..${info.maxZ})`);
console.log(`Texture size: 32x32 (${png.length} bytes, 100% opaque)`);
