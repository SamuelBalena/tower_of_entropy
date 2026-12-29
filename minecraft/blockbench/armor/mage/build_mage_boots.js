const fs = require("fs");
const path = require("path");
const zlib = require("zlib");
const crypto = require("crypto");

const ROOT = "c:\\Users\\balen\\Desktop\\towerofentropy\\minecraft";
const TEX_ASSET = path.join(ROOT, "src", "main", "resources", "assets", "towerofentropy", "textures", "item", "mage_boots_3d.png");
const TEX_BB = path.join(ROOT, "blockbench", "armor", "mage", "mage_boots_3d.png");
const MODEL_PROTO = path.join(ROOT, "src", "main", "resources", "assets", "towerofentropy", "models", "item", "mage_boots_3d_proto.json");
const BBMODEL = path.join(ROOT, "blockbench", "armor", "mage", "mage_boots.bbmodel");

function hexRgba(h) {
  h = h.replace("#", "");
  return [parseInt(h.slice(0, 2), 16), parseInt(h.slice(2, 4), 16), parseInt(h.slice(4, 6), 16), 255];
}

// 1. Arcane Blue Cloth / Folded Cuff (Quadrant X:0..15, Y:0..15 — Tier-variable)
const BLUE_HIGH = hexRgba("#4D6EA8");
const BLUE_BASE = hexRgba("#314B7A");
const BLUE_SHAD = hexRgba("#1F3052");

// 2. Matte Arcane Gold / Cuff Lower Trim & Side Buckles (Quadrant X:16..31, Y:0..15)
const GOLD_HIGH = hexRgba("#E6C365");
const GOLD_BASE = hexRgba("#C79E3A");
const GOLD_SHAD = hexRgba("#8E6C20");

// 3. Dark Brown Leather / Shaft, Toe, Instep Strap & Heel (Quadrant X:0..15, Y:16..31)
const LEATH_HIGH = hexRgba("#6F4A30");
const LEATH_BASE = hexRgba("#543622");
const LEATH_SHAD = hexRgba("#382214");

// 4. Dark Purple-Grey / Sole & Boot Interior (Quadrant X:16..31, Y:16..31)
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
  const px = Array.from({ length: h }, () => Array.from({ length: w }, () => LEATH_BASE));
  const fill = (x0, y0, x1, y1, color) => {
    for (let y = y0; y < y1; y++) for (let x = x0; x < x1; x++) px[y][x] = color;
  };

  // QUADRANT 1 (0..15, 0..15): ARCANE BLUE CLOTH (Folded cuff)
  fill(0, 0, 16, 16, BLUE_BASE);
  fill(0, 0, 8, 2, BLUE_HIGH);
  fill(0, 2, 2, 6, BLUE_HIGH);
  fill(0, 6, 8, 8, BLUE_SHAD);
  fill(6, 2, 8, 8, BLUE_SHAD);
  fill(8, 0, 16, 8, BLUE_BASE);
  fill(8, 0, 16, 2, BLUE_HIGH);
  fill(8, 6, 16, 8, BLUE_SHAD);
  fill(0, 8, 16, 16, BLUE_SHAD);
  fill(2, 10, 14, 14, BLUE_BASE);

  // QUADRANT 2 (16..31, 0..15): MATTE ARCANE GOLD (Cuff lower trim & side buckles)
  fill(16, 0, 24, 8, GOLD_SHAD);
  fill(17, 1, 23, 7, GOLD_HIGH);
  fill(18, 2, 22, 6, GOLD_BASE);
  fill(24, 0, 32, 8, GOLD_BASE);
  fill(24, 0, 32, 2, GOLD_HIGH);
  fill(24, 6, 32, 8, GOLD_SHAD);
  fill(16, 8, 32, 16, GOLD_SHAD);
  fill(18, 10, 30, 14, GOLD_BASE);

  // QUADRANT 3 (0..15, 16..31): DARK BROWN LEATHER (Shaft, toe, strap, heel)
  fill(0, 16, 8, 24, LEATH_BASE);
  fill(0, 16, 8, 18, LEATH_HIGH);
  fill(0, 18, 2, 22, LEATH_HIGH);
  fill(0, 22, 8, 24, LEATH_SHAD);
  fill(6, 18, 8, 24, LEATH_SHAD);

  fill(8, 16, 16, 24, LEATH_BASE);
  fill(8, 16, 16, 18, LEATH_HIGH);
  fill(8, 22, 16, 24, LEATH_SHAD);

  fill(0, 24, 16, 32, LEATH_SHAD);
  fill(0, 26, 16, 30, LEATH_BASE);
  fill(0, 26, 16, 27, LEATH_HIGH);

  // QUADRANT 4 (16..31, 16..31): DARK PURPLE-GREY (Sole & boot interior)
  fill(16, 16, 24, 24, DARK_MID);
  fill(16, 21, 24, 24, DARK_SHAD);
  fill(24, 16, 32, 32, DARK_SHAD);
  fill(16, 24, 24, 32, DARK_MID);

  const png = writePngRgba(TEX_ASSET, w, h, px);
  writePngRgba(TEX_BB, w, h, px);
  return { png, px };
}

const PUV = {
  BLUE_CUFF: [0.5, 0.5, 7.5, 7.5],
  BLUE_TOP: [8.5, 0.5, 15.5, 7.5],
  BLUE_SHAD: [0.5, 8.5, 15.5, 15.5],

  GOLD_BUCKLE: [16.5, 0.5, 23.5, 7.5],
  GOLD_BAND: [24.5, 0.5, 31.5, 7.5],
  GOLD_SHAD: [16.5, 8.5, 31.5, 15.5],

  LEATH_SHAFT: [0.5, 16.5, 7.5, 23.5],
  LEATH_TOE: [8.5, 16.5, 15.5, 23.5],
  LEATH_STRAP: [0.5, 24.5, 15.5, 31.5],
  LEATH_HIGH: [0.5, 16.5, 7.5, 17.8],
  LEATH_SHAD: [0.5, 22.2, 7.5, 23.5],

  DARK_SOLE: [16.5, 16.5, 23.5, 23.5],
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

function buildMageBoots() {
  const els = [];
  const RLEG_PIVOT = [6, 12, 8];
  const LLEG_PIVOT = [10, 12, 8];

  const R = (name, f, t, fm) => els.push(cube("right_leg", name, f, t, fm, RLEG_PIVOT));
  const L = (name, f, t, fm) => els.push(cube("left_leg", name, f, t, fm, LLEG_PIVOT));

  function buildBoot(fn, isRight) {
    const lx0 = isRight ? 4.0 : 8.0;
    const lx1 = isRight ? 8.0 : 12.0;
    const tag = isRight ? "r" : "l";

    const spanX = (outA, outB) => {
      const a = isRight ? lx0 + outA : lx1 - outB;
      const b = isRight ? lx0 + outB : lx1 - outA;
      return [a, b];
    };

    // 1. Dark Purple-Grey Sole strictly locked at Y >= 0.00 (subtle heel arch step at Z=7.4..8.4)
    const [sFull0, sFull1] = spanX(-0.34, 3.9);
    const [sOut0, sOut1] = spanX(-0.34, -0.02);
    fn(`boot_${tag}_sole_front`, [sFull0, 0.0, 4.8], [sFull1, 0.5, 5.98], faces(PUV.DARK_SOLE, PUV.DARK_FLOOR, PUV.DARK_FLOOR));
    fn(`boot_${tag}_sole_out_fore`, [sOut0, 0.0, 5.98], [sOut1, 0.5, 7.45], faces(PUV.DARK_SOLE));
    fn(`boot_${tag}_sole_out_arch`, [sOut0, 0.14, 7.45], [sOut1, 0.5, 8.4], faces(PUV.DARK_FLOOR));
    fn(`boot_${tag}_sole_out_heel`, [sOut0, 0.0, 8.4], [sOut1, 0.5, 10.02], faces(PUV.DARK_SOLE));
    fn(`boot_${tag}_sole_back`, [sFull0, 0.0, 10.02], [sFull1, 0.5, 10.38], faces(PUV.DARK_SOLE, PUV.DARK_FLOOR, PUV.DARK_FLOOR));

    // 2. Sleek Leather Toe Cap (-Z projection: +1.15 beyond Steve Z=6.0 -> Z: 4.85..5.98)
    const [tMain0, tMain1] = spanX(-0.26, 3.84);
    const [tTop0, tTop1] = spanX(0.0, 3.65);
    fn(`boot_${tag}_toe_main`, [tMain0, 0.5, 4.85], [tMain1, 1.65, 5.98], faces(PUV.LEATH_TOE, PUV.LEATH_HIGH, PUV.LEATH_SHAD));
    fn(`boot_${tag}_toe_slope`, [tTop0, 1.65, 5.2], [tTop1, 2.0, 5.98], faces(PUV.LEATH_TOE, PUV.LEATH_HIGH, PUV.LEATH_SHAD));

    // 3. Instep Strap + Outer-Side Matte Arcane-Gold Square Buckle
    const [stF0, stF1] = spanX(-0.28, 3.86);
    fn(`boot_${tag}_instep_strap`, [stF0, 1.88, 5.14], [stF1, 2.34, 5.98], faces(PUV.LEATH_STRAP));
    const [stO0, stO1] = spanX(-0.34, -0.26);
    fn(`boot_${tag}_side_strap_up`, [stO0, 1.55, 5.98], [stO1, 2.1, 7.25], faces(PUV.LEATH_STRAP));
    fn(`boot_${tag}_side_strap_low`, [stO0, 0.95, 7.05], [stO1, 1.55, 8.35], faces(PUV.LEATH_STRAP));
    // Square gold buckle on outer face (-X on right_leg, +X on left_leg)
    const [bk0, bk1] = spanX(-0.48, -0.32);
    fn(`boot_${tag}_buckle_gold`, [bk0, 1.35, 6.35], [bk1, 2.15, 7.15], faces(PUV.GOLD_BUCKLE));

    // 4. Medium Dark-Brown Leather Shaft & Reinforced Heel Counter (Y: 0.50..3.60)
    const [shOut0, shOut1] = spanX(-0.26, -0.02);
    const [shFb0, shFb1] = spanX(-0.02, 3.86);
    fn(`boot_${tag}_shaft_front`, [shFb0, 2.0, 5.74], [shFb1, 3.6, 5.98], faces(PUV.LEATH_SHAFT));
    fn(`boot_${tag}_shaft_out`, [shOut0, 0.5, 5.98], [shOut1, 3.6, 10.02], faces(PUV.LEATH_SHAFT));
    fn(`boot_${tag}_shaft_back`, [shFb0, 0.5, 10.02], [shFb1, 3.6, 10.26], faces(PUV.LEATH_SHAFT));
    fn(`boot_${tag}_heel_back`, [shFb0, 0.5, 10.26], [shFb1, 1.48, 10.38], faces(PUV.LEATH_STRAP));

    // 5. Folded Arcane-Blue Cuff (Y: 3.55..4.98) with Gold Lower Trim, Front V-Notch & Straight Horizontal Back!
    const [cOut0, cOut1] = spanX(-0.42, -0.02);
    const [cFb0, cFb1] = spanX(-0.02, 3.88);
    // Outer cuff + lower gold trim
    fn(`boot_${tag}_cuff_out_blue`, [cOut0, 3.82, 5.6], [cOut1, 4.98, 10.4], faces(PUV.BLUE_CUFF, PUV.BLUE_TOP, PUV.BLUE_SHAD));
    fn(`boot_${tag}_cuff_out_gold`, [cOut0, 3.55, 5.6], [cOut1, 3.82, 10.4], faces(PUV.GOLD_BAND, PUV.GOLD_BAND, PUV.GOLD_SHAD));

    // Front split blue cuff panels with crisp V-notch + lower gold trim
    const [cfL0, cfL1] = spanX(-0.02, 1.65);
    const [cfR0, cfR1] = spanX(2.25, 3.88);
    const [cfM0, cfM1] = spanX(1.65, 2.25);
    fn(`boot_${tag}_cuff_front_l_blue`, [cfL0, 3.82, 5.6], [cfL1, 4.98, 5.98], faces(PUV.BLUE_CUFF, PUV.BLUE_TOP, PUV.BLUE_SHAD));
    fn(`boot_${tag}_cuff_front_r_blue`, [cfR0, 3.82, 5.6], [cfR1, 4.98, 5.98], faces(PUV.BLUE_CUFF, PUV.BLUE_TOP, PUV.BLUE_SHAD));
    fn(`boot_${tag}_cuff_front_l_gold`, [cfL0, 3.55, 5.6], [cfL1, 3.82, 5.98], faces(PUV.GOLD_BAND, PUV.GOLD_BAND, PUV.GOLD_SHAD));
    fn(`boot_${tag}_cuff_front_r_gold`, [cfR0, 3.55, 5.6], [cfR1, 3.82, 5.98], faces(PUV.GOLD_BAND, PUV.GOLD_BAND, PUV.GOLD_SHAD));
    fn(`boot_${tag}_cuff_front_v_leath`, [cfM0, 3.55, 5.68], [cfM1, 4.25, 5.98], faces(PUV.LEATH_SHAFT));

    // Back cuff — STRAIGHT & HORIZONTAL (no rear notch, matching mage_boots_ref.png!)
    fn(`boot_${tag}_cuff_back_blue`, [cFb0, 3.82, 10.02], [cFb1, 4.98, 10.4], faces(PUV.BLUE_CUFF, PUV.BLUE_TOP, PUV.BLUE_SHAD));
    fn(`boot_${tag}_cuff_back_gold`, [cFb0, 3.55, 10.02], [cFb1, 3.82, 10.4], faces(PUV.GOLD_BAND, PUV.GOLD_BAND, PUV.GOLD_SHAD));
  }

  buildBoot(R, true);
  buildBoot(L, false);

  // =========================================================================
  // REFERENCE GUIDES (hidden, excluded from game JSON)
  // =========================================================================
  els.push(cube("reference", "steve_right_leg_ref", [4, 0, 6], [8, 12, 10], faces(PUV.DARK_REF), RLEG_PIVOT));
  els.push(cube("reference", "steve_left_leg_ref", [8, 0, 6], [12, 12, 10], faces(PUV.DARK_REF), LLEG_PIVOT));
  els.push(cube("reference", "leggings_cutoff_clearance_ref", [3.7, 5.0, 5.32], [12.3, 5.2, 10.28], faces(PUV.DARK_REF), [8, 12, 8]));

  return els;
}

const DISPLAY = {
  thirdperson_righthand: { rotation: [45, 45, 0], translation: [0, 2.5, 0], scale: [0.55, 0.55, 0.55] },
  thirdperson_lefthand: { rotation: [45, -135, 0], translation: [0, 2.5, 0], scale: [0.55, 0.55, 0.55] },
  firstperson_righthand: { rotation: [0, 135, 0], translation: [0, 3.0, 0], scale: [0.52, 0.52, 0.52] },
  firstperson_lefthand: { rotation: [0, -45, 0], translation: [0, 3.0, 0], scale: [0.52, 0.52, 0.52] },
  ground: { rotation: [0, 0, 0], translation: [0, 3.5, 0], scale: [0.5, 0.5, 0.5] },
  gui: { rotation: [22, -145, 0], translation: [0, 3.5, 0], scale: [1.05, 1.05, 1.05] },
  fixed: { rotation: [0, 180, 0], translation: [0, 3.5, 0], scale: [0.95, 0.95, 0.95] },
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
    if (e.from[1] < 0) {
      throw new Error(`Cube ${e.name} extends below Y=0.00! from=${e.from}`);
    }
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
  const counts = { right_leg: 0, left_leg: 0, reference: 0 };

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
        credit: "Tower of Entropy - mage_boots_3d_proto",
        texture_size: [32, 32],
        textures: {
          "0": "towerofentropy:item/mage_boots_3d",
          particle: "towerofentropy:item/mage_boots_3d",
        },
        elements: mcElements,
        display: DISPLAY,
      },
      null,
      2
    )
  );

  const groupChildren = { right_leg: [], left_leg: [], reference: [] };
  const bbElements = allElements.map((e, idx) => {
    const uid = detUuid(`toe.mage_boots.${idx}.${e.name}`);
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
    uuid: detUuid(`toe.mage_boots.group.${name}`),
    export: !isRef,
    mirror_uv: false,
    isOpen: !isRef,
    locked: isRef,
    visibility: !isRef,
    autouv: 0,
    children: groupChildren[name],
  });

  const outliner = [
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
        name: "mage_boots",
        resolution: { width: 32, height: 32 },
        elements: bbElements,
        outliner,
        textures: [
          {
            path: "mage_boots_3d.png",
            name: "mage_boots_3d.png",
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
            uuid: detUuid("toe.mage_boots.tex0"),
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
  const W = 920, H = 240;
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

  const scale = 19;
  const views = [
    { cx: 105, cy: 130, type: "front" },
    { cx: 285, cy: 130, type: "side" },
    { cx: 465, cy: 130, type: "back" },
    { cx: 645, cy: 130, type: "top" },
  ];

  for (const v of views) {
    for (let py = 10; py < H - 10; py++) {
      for (let px = v.cx - 88; px < v.cx + 88; px++) {
        let bestDepth = Infinity;
        let bestColor = null;
        for (const e of armorElements) {
          const [x0, y0, z0] = e.from;
          const [x1, y1, z1] = e.to;
          if (v.type === "front") {
            const wx = 8 - (px - v.cx) / scale;
            const wy = 2.4 - (py - v.cy) / scale;
            if (wx >= x0 && wx <= x1 && wy >= y0 && wy <= y1 && z0 < bestDepth) {
              bestDepth = z0;
              const edge = (wx - x0 < 0.08 || x1 - wx < 0.08 || wy - y0 < 0.08 || y1 - wy < 0.08) ? 0.8 : 1.0;
              bestColor = sampleTex(e.faces.north, (x1 - wx) / (x1 - x0), (y1 - wy) / (y1 - y0), edge);
            }
          } else if (v.type === "side") {
            const wz = 7.6 + (px - v.cx) / scale;
            const wy = 2.4 - (py - v.cy) / scale;
            if (wz >= z0 && wz <= z1 && wy >= y0 && wy <= y1 && x0 < bestDepth) {
              bestDepth = x0;
              const edge = (wz - z0 < 0.08 || z1 - wz < 0.08 || wy - y0 < 0.08 || y1 - wy < 0.08) ? 0.8 : 1.0;
              bestColor = sampleTex(e.faces.west, (wz - z0) / (z1 - z0), (y1 - wy) / (y1 - y0), 0.94 * edge);
            }
          } else if (v.type === "back") {
            const wx = 8 + (px - v.cx) / scale;
            const wy = 2.4 - (py - v.cy) / scale;
            if (wx >= x0 && wx <= x1 && wy >= y0 && wy <= y1 && -z1 < bestDepth) {
              bestDepth = -z1;
              const edge = (wx - x0 < 0.08 || x1 - wx < 0.08 || wy - y0 < 0.08 || y1 - wy < 0.08) ? 0.8 : 1.0;
              bestColor = sampleTex(e.faces.south, (wx - x0) / (x1 - x0), (y1 - wy) / (y1 - y0), 0.92 * edge);
            }
          } else if (v.type === "top") {
            const wx = 8 + (px - v.cx) / scale;
            const wz = 7.6 - (py - v.cy) / scale;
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
          img[56 + ty * 4 + dy][760 + tx * 4 + dx] = texPx[ty][tx];
        }
      }
    }
  }

  writePngRgba(outPath, W, H, img);
}

const { png, px } = generateTexture();
const allElements = buildMageBoots();
const info = validateAndExport(allElements, png);
const previewPath = "C:\\Users\\balen\\.gemini\\antigravity\\brain\\8226f6ce-88df-440b-b43e-f73da3d3ce40\\scratch\\mage_boots_preview.png";
renderOrthoPreview(info.armorElements, px, previewPath);

console.log(`Cubes: right_leg=${info.counts.right_leg}, left_leg=${info.counts.left_leg}, total_exported=${info.armorElements.length} (+ ${info.counts.reference} hidden reference guides)`);
console.log(`Total outer bounds: ${(info.maxX - info.minX).toFixed(2)} x ${(info.maxY - info.minY).toFixed(2)} x ${(info.maxZ - info.minZ).toFixed(2)} (X: ${info.minX}..${info.maxX}, Y: ${info.minY}..${info.maxY}, Z: ${info.minZ}..${info.maxZ})`);
console.log(`Texture size: 32x32 (${png.length} bytes, 100% opaque)`);
