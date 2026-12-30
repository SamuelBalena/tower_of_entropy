const fs = require("fs");
const path = require("path");
const zlib = require("zlib");

const ROOT = "c:\\Users\\balen\\Desktop\\towerofentropy\\minecraft";
const GLB_PATH = path.join(
  ROOT,
  "animation_pipeline",
  "converted",
  "wall-prototypes",
  "resources",
  "assets",
  "towerofentropy",
  "models",
  "gltf",
  "steve_a3_wall_prototypes.glb"
);
const MODELS_ARMOR = path.join(ROOT, "src", "main", "resources", "assets", "towerofentropy", "models", "item", "armor");
const OUT_DIR = path.join(ROOT, "blockbench", "armor");

// ---------- Minimal 4x4 column-major matrix & quaternion math ----------
function mat4Identity() {
  return [1,0,0,0, 0,1,0,0, 0,0,1,0, 0,0,0,1];
}
function mat4Mul(a, b) {
  const o = new Array(16).fill(0);
  for (let c = 0; c < 4; c++) {
    for (let r = 0; r < 4; r++) {
      o[c * 4 + r] =
        a[0 * 4 + r] * b[c * 4 + 0] +
        a[1 * 4 + r] * b[c * 4 + 1] +
        a[2 * 4 + r] * b[c * 4 + 2] +
        a[3 * 4 + r] * b[c * 4 + 3];
    }
  }
  return o;
}
function mat4FromTRS(t, q, s) {
  const [x, y, z, w] = q;
  const x2 = x + x, y2 = y + y, z2 = z + z;
  const xx = x * x2, xy = x * y2, xz = x * z2;
  const yy = y * y2, yz = y * z2, zz = z * z2;
  const wx = w * x2, wy = w * y2, wz = w * z2;
  const [sx, sy, sz] = s;
  return [
    (1 - (yy + zz)) * sx, (xy + wz) * sx,       (xz - wy) * sx,       0,
    (xy - wz) * sy,       (1 - (xx + zz)) * sy, (yz + wx) * sy,       0,
    (xz + wy) * sz,       (yz - wx) * sz,       (1 - (xx + yy)) * sz, 0,
    t[0],                 t[1],                 t[2],                 1,
  ];
}
function mat4Scale(sx, sy, sz) {
  return [sx,0,0,0, 0,sy,0,0, 0,0,sz,0, 0,0,0,1];
}
function mat4RotX180() {
  return [1,0,0,0, 0,-1,0,0, 0,0,-1,0, 0,0,0,1];
}
function mat4TransformPoint(m, p) {
  return [
    m[0] * p[0] + m[4] * p[1] + m[8] * p[2] + m[12],
    m[1] * p[0] + m[5] * p[1] + m[9] * p[2] + m[13],
    m[2] * p[0] + m[6] * p[1] + m[10] * p[2] + m[14],
  ];
}
function slerp(a, b, t) {
  let [ax, ay, az, aw] = a;
  let [bx, by, bz, bw] = b;
  let dot = ax * bx + ay * by + az * bz + aw * bw;
  if (dot < 0) { dot = -dot; bx = -bx; by = -by; bz = -bz; bw = -bw; }
  if (dot > 0.9995) {
    const r = [ax + t * (bx - ax), ay + t * (by - ay), az + t * (bz - az), aw + t * (bw - aw)];
    const l = Math.hypot(...r) || 1;
    return r.map((v) => v / l);
  }
  const theta0 = Math.acos(Math.min(1, Math.max(-1, dot)));
  const theta = theta0 * t;
  const sinT = Math.sin(theta), sinT0 = Math.sin(theta0);
  const s0 = Math.cos(theta) - dot * sinT / sinT0;
  const s1 = sinT / sinT0;
  return [s0 * ax + s1 * bx, s0 * ay + s1 * by, s0 * az + s1 * bz, s0 * aw + s1 * bw];
}

// ---------- Parse GLB ----------
const buf = fs.readFileSync(GLB_PATH);
const jsonLen = buf.readUInt32LE(12);
const gltf = JSON.parse(buf.slice(20, 20 + jsonLen).toString("utf8"));
const bin = buf.slice(20 + jsonLen + 8);

function readAcc(idx) {
  const acc = gltf.accessors[idx];
  const bv = gltf.bufferViews[acc.bufferView];
  const off = (bv.byteOffset || 0) + (acc.byteOffset || 0);
  const comps = { SCALAR: 1, VEC2: 2, VEC3: 3, VEC4: 4, MAT4: 16 }[acc.type];
  const bpc = acc.componentType === 5126 ? 4 : acc.componentType === 5123 ? 2 : 1;
  const stride = bv.byteStride || comps * bpc;
  const out = [];
  for (let i = 0; i < acc.count; i++) {
    const base = off + i * stride;
    if (comps === 1) {
      out.push(acc.componentType === 5126 ? bin.readFloatLE(base) : acc.componentType === 5123 ? bin.readUInt16LE(base) : bin.readUInt8(base));
    } else {
      const row = new Array(comps);
      for (let c = 0; c < comps; c++) {
        row[c] = acc.componentType === 5126 ? bin.readFloatLE(base + c * 4) : acc.componentType === 5123 ? bin.readUInt16LE(base + c * 2) : bin.readUInt8(base + c);
      }
      out.push(row);
    }
  }
  return out;
}

const nodeParent = new Array(gltf.nodes.length).fill(-1);
const nodeByName = new Map();
gltf.nodes.forEach((n, idx) => {
  if (n.name) nodeByName.set(n.name, idx);
  if (n.children) for (const c of n.children) nodeParent[c] = idx;
});

const skin = gltf.skins[0];
const ibms = readAcc(skin.inverseBindMatrices);
const skinMeshVerts = [];
const skinMeshTris = [];
for (const m of gltf.meshes) {
  for (const prim of m.primitives) {
    const baseV = skinMeshVerts.length;
    const pos = readAcc(prim.attributes.POSITION);
    const jts = readAcc(prim.attributes.JOINTS_0);
    const wts = readAcc(prim.attributes.WEIGHTS_0);
    const idx = prim.indices !== undefined ? readAcc(prim.indices) : pos.map((_, i) => i);
    for (let i = 0; i < pos.length; i++) {
      let bj = jts[i][0], bw = wts[i][0];
      for (let k = 1; k < 4; k++) if (wts[i][k] > bw) { bw = wts[i][k]; bj = jts[i][k]; }
      skinMeshVerts.push({
        pos: pos[i],
        jts: jts[i],
        wts: wts[i],
        domJoint: gltf.nodes[skin.joints[bj]].name,
      });
    }
    for (let i = 0; i < idx.length; i += 3) {
      skinMeshTris.push([baseV + idx[i], baseV + idx[i + 1], baseV + idx[i + 2]]);
    }
  }
}

function evalPose(animName, phaseFrac) {
  const anim = gltf.animations.find((a) => a.name === animName);
  if (!anim) throw new Error(`Animation not found: ${animName}`);
  const localT = gltf.nodes.map((n) => (n.translation ? [...n.translation] : [0, 0, 0]));
  const localR = gltf.nodes.map((n) => (n.rotation ? [...n.rotation] : [0, 0, 0, 1]));
  const localS = gltf.nodes.map((n) => (n.scale ? [...n.scale] : [1, 1, 1]));

  let maxTime = 0;
  const samplerCache = anim.samplers.map((s) => {
    const times = readAcc(s.input);
    const vals = readAcc(s.output);
    if (times.length) maxTime = Math.max(maxTime, times[times.length - 1]);
    return { times, vals, interp: s.interpolation || "LINEAR" };
  });
  const tEval = maxTime * phaseFrac;

  for (const ch of anim.channels) {
    const nodeIdx = ch.target.node;
    if (nodeIdx === undefined) continue;
    const { times, vals } = samplerCache[ch.sampler];
    if (!times.length) continue;
    let i = 0;
    while (i + 1 < times.length && times[i + 1] <= tEval) i++;
    const j = Math.min(times.length - 1, i + 1);
    const frac = j === i ? 0 : (tEval - times[i]) / Math.max(1e-6, times[j] - times[i]);
    if (ch.target.path === "translation") {
      localT[nodeIdx] = [0, 1, 2].map((k) => vals[i][k] + frac * (vals[j][k] - vals[i][k]));
    } else if (ch.target.path === "scale") {
      localS[nodeIdx] = [0, 1, 2].map((k) => vals[i][k] + frac * (vals[j][k] - vals[i][k]));
    } else if (ch.target.path === "rotation") {
      localR[nodeIdx] = slerp(vals[i], vals[j], frac);
    }
  }

  const globals = new Array(gltf.nodes.length);
  function computeGlobal(idx) {
    if (globals[idx]) return globals[idx];
    const local = mat4FromTRS(localT[idx], localR[idx], localS[idx]);
    const p = nodeParent[idx];
    globals[idx] = p >= 0 ? mat4Mul(computeGlobal(p), local) : local;
    return globals[idx];
  }
  for (let i = 0; i < gltf.nodes.length; i++) computeGlobal(i);
  return globals;
}

function skinVertices(globals) {
  const jointMats = skin.joints.map((nodeIdx, ji) => mat4Mul(globals[nodeIdx], ibms[ji]));
  return skinMeshVerts.map((v) => {
    const out = [0, 0, 0];
    for (let k = 0; k < 4; k++) {
      const w = v.wts[k];
      if (w <= 0) continue;
      const p = mat4TransformPoint(jointMats[v.jts[k]], v.pos);
      out[0] += p[0] * w;
      out[1] += p[1] * w;
      out[2] += p[2] * w;
    }
    return { p: out.map((x) => x * 16), domJoint: v.domJoint };
  });
}

// Exact R3Armor3D.java bindings
const ARMOR_BINDINGS = [
  { slot: "head", suffix: "head", joint: "0", flipX180: true, scale: 1.06 },
  { slot: "chest", suffix: "body_upper", joint: "1", flipX180: true, scale: 1.05 },
  { slot: "chest", suffix: "body_lower", joint: "pelvis", flipX180: false, scale: 1.05 },
  { slot: "chest", suffix: "right_arm_upper", joint: "3", flipX180: true, scale: 1.05 },
  { slot: "chest", suffix: "right_arm_lower", joint: "103", flipX180: true, scale: 1.05 },
  { slot: "chest", suffix: "left_arm_upper", joint: "2", flipX180: true, scale: 1.05 },
  { slot: "chest", suffix: "left_arm_lower", joint: "102", flipX180: true, scale: 1.05 },
  { slot: "legs", suffix: "waist", joint: "pelvis", flipX180: false, scale: 1.05 },
  { slot: "legs", suffix: "right_leg_upper", joint: "5", flipX180: true, scale: 1.05 },
  { slot: "legs", suffix: "right_leg_lower", joint: "105", flipX180: true, scale: 1.05 },
  { slot: "legs", suffix: "left_leg_upper", joint: "4", flipX180: true, scale: 1.05 },
  { slot: "legs", suffix: "left_leg_lower", joint: "104", flipX180: true, scale: 1.05 },
  { slot: "feet", suffix: "right_leg_lower", joint: "105", flipX180: true, scale: 1.05 },
  { slot: "feet", suffix: "left_leg_lower", joint: "104", flipX180: true, scale: 1.05 },
];

const CLASS_ITEMS = {
  warrior: { head: "warrior_helmet", chest: "warrior_chestplate", legs: "warrior_leggings", feet: "warrior_boots" },
  archer:  { head: "archer_hood",    chest: "archer_chestplate",  legs: "archer_leggings",  feet: "archer_boots" },
  mage:    { head: "mage_hat",       chest: "mage_chestplate",    legs: "mage_leggings",    feet: "mage_boots" },
};

const POSES = [
  { name: "idle",             anim: "UAL_idle",        phase: 0.25 },
  { name: "walk",             anim: "UAL_walk",        phase: 0.25 },
  { name: "attack_sword",     anim: "UAL_sword",       phase: 0.40 },
  { name: "crouch_idle",      anim: "UAL_crouch_idle", phase: 0.25 },
  { name: "crouch_walk_back", anim: "UAL_crouch_move", phase: 0.25 },
];

const S_NEG_X = mat4Scale(-1, 1, 1);
const R_X_180 = mat4RotX180();

function loadArmorModel(modelName) {
  const p = path.join(MODELS_ARMOR, `${modelName}.json`);
  const json = JSON.parse(fs.readFileSync(p, "utf8"));
  // Validate bounds & UVs
  for (const el of json.elements) {
    for (let a = 0; a < 3; a++) {
      if (el.from[a] < -16 || el.to[a] > 32 || el.from[a] > el.to[a] + 1e-4) {
        throw new Error(`Invalid cube bounds in ${modelName} (${el.name})`);
      }
    }
    for (const [fn, fd] of Object.entries(el.faces)) {
      for (const u of fd.uv) {
        if (u < -0.01 || u > 16.01) throw new Error(`Invalid UV in ${modelName} (${el.name}.${fn}): ${fd.uv}`);
      }
    }
  }
  return json;
}

function transformArmorCubeCorners(el, boneMat) {
  const [x0, y0, z0] = el.from.map((v) => (v - 8) / 16);
  const [x1, y1, z1] = el.to.map((v) => (v - 8) / 16);
  const corners = [
    [x0,y0,z0],[x1,y0,z0],[x1,y1,z0],[x0,y1,z0],
    [x0,y0,z1],[x1,y0,z1],[x1,y1,z1],[x0,y1,z1],
  ];
  return corners.map((c) => mat4TransformPoint(boneMat, c).map((v) => v * 16));
}

function centroid(pts) {
  const s = [0, 0, 0];
  for (const p of pts) { s[0] += p[0]; s[1] += p[1]; s[2] += p[2]; }
  return s.map((v) => v / Math.max(1, pts.length));
}
function dist3(a, b) {
  return Math.hypot(a[0] - b[0], a[1] - b[1], a[2] - b[2]);
}

// ---------- Run mathematical verification across all 3 classes x 5 poses ----------
let totalChecks = 0;
let failures = [];
const reportRows = [];

for (const cls of ["warrior", "archer", "mage"]) {
  for (const pose of POSES) {
    const globals = evalPose(pose.anim, pose.phase);
    const skinned = skinVertices(globals);

    // Compute GLB skin centroid per joint
    const skinByJoint = {};
    for (const v of skinned) {
      if (!skinByJoint[v.domJoint]) skinByJoint[v.domJoint] = [];
      skinByJoint[v.domJoint].push(v.p);
    }
    const skinCenter = {};
    for (const [j, pts] of Object.entries(skinByJoint)) skinCenter[j] = centroid(pts);

    let maxLimbErr = 0;
    const armRightErrs = [];
    const armLeftErrs = [];

    for (const b of ARMOR_BINDINGS) {
      const itemId = CLASS_ITEMS[cls][b.slot];
      const modelName = `${itemId}_${b.suffix}`;
      const json = loadArmorModel(modelName);
      const nodeIdx = nodeByName.get(b.joint);
      let m = mat4Mul(globals[nodeIdx], mat4Scale(-b.scale, b.scale, b.scale));
      if (b.flipX180) m = mat4Mul(m, R_X_180);

      const pts = [];
      for (const el of json.elements) {
        pts.push(...transformArmorCubeCorners(el, m));
      }
      const cArmor = centroid(pts);
      const cSkin = skinCenter[b.joint];
      const dOwn = dist3(cArmor, cSkin);
      totalChecks++;

      // For limbs, verify armor is strictly closer to its own limb than opposite limb or torso!
      if (b.joint === "3" || b.joint === "103") {
        armRightErrs.push(dOwn);
        const opp = b.joint === "3" ? "2" : "102";
        const dOpp = dist3(cArmor, skinCenter[opp]);
        const dTorso = dist3(cArmor, skinCenter["1"]);
        if (dOwn >= dOpp || dOwn >= dTorso || dOwn > 3.5) {
          failures.push(`${cls}/${pose.name}/${modelName}: dOwn=${dOwn.toFixed(2)} dOpp=${dOpp.toFixed(2)} dTorso=${dTorso.toFixed(2)}`);
        }
        maxLimbErr = Math.max(maxLimbErr, dOwn);
      } else if (b.joint === "2" || b.joint === "102") {
        armLeftErrs.push(dOwn);
        const opp = b.joint === "2" ? "3" : "103";
        const dOpp = dist3(cArmor, skinCenter[opp]);
        const dTorso = dist3(cArmor, skinCenter["1"]);
        if (dOwn >= dOpp || dOwn >= dTorso || dOwn > 3.5) {
          failures.push(`${cls}/${pose.name}/${modelName}: dOwn=${dOwn.toFixed(2)} dOpp=${dOpp.toFixed(2)} dTorso=${dTorso.toFixed(2)}`);
        }
        maxLimbErr = Math.max(maxLimbErr, dOwn);
      } else if (b.joint === "5" || b.joint === "105") {
        const opp = b.joint === "5" ? "4" : "104";
        const dOpp = dist3(cArmor, skinCenter[opp]);
        const limit = b.slot === "legs" && b.suffix.endsWith("_lower") ? 4.2 : 3.5; // knee pad sits at top of shin (Y=5..6 vs shin center Y=2.5)
        if (dOwn >= dOpp || dOwn > limit) {
          failures.push(`${cls}/${pose.name}/${modelName}: dOwn=${dOwn.toFixed(2)} dOpp=${dOpp.toFixed(2)}`);
        }
        maxLimbErr = Math.max(maxLimbErr, dOwn);
      } else if (b.joint === "4" || b.joint === "104") {
        const opp = b.joint === "4" ? "5" : "105";
        const dOpp = dist3(cArmor, skinCenter[opp]);
        const limit = b.slot === "legs" && b.suffix.endsWith("_lower") ? 4.2 : 3.5;
        if (dOwn >= dOpp || dOwn > limit) {
          failures.push(`${cls}/${pose.name}/${modelName}: dOwn=${dOwn.toFixed(2)} dOpp=${dOpp.toFixed(2)}`);
        }
        maxLimbErr = Math.max(maxLimbErr, dOwn);
      }
    }

    reportRows.push({
      cls,
      pose: pose.name,
      rArmMax: Math.max(...armRightErrs).toFixed(2),
      lArmMax: Math.max(...armLeftErrs).toFixed(2),
      maxLimb: maxLimbErr.toFixed(2),
    });
  }
}

console.log("=== 5-POSE x 3-CLASS MATHEMATICAL RIGGING AUDIT ===");
for (const r of reportRows) {
  console.log(`${r.cls.padEnd(8)} | ${r.pose.padEnd(16)} | R-Arm err=${r.rArmMax}px | L-Arm err=${r.lArmMax}px | Max limb err=${r.maxLimb}px`);
}
console.log(`Total bone checks: ${totalChecks}, Failures: ${failures.length}`);
if (failures.length) {
  console.error("FAILURES:\n" + failures.join("\n"));
  process.exit(1);
}

// ---------- Software Z-buffered Orthographic Debug Preview Renderer ----------
function crc32(b) {
  let c = 0xffffffff;
  for (let i = 0; i < b.length; i++) {
    c ^= b[i];
    for (let k = 0; k < 8; k++) c = (c >>> 1) ^ (0xedb88320 & -(c & 1));
  }
  return (c ^ 0xffffffff) >>> 0;
}
function pngChunk(type, data) {
  const len = Buffer.alloc(4); len.writeUInt32BE(data.length, 0);
  const t = Buffer.from(type, "ascii");
  const crc = Buffer.alloc(4); crc.writeUInt32BE(crc32(Buffer.concat([t, data])), 0);
  return Buffer.concat([len, t, data, crc]);
}
function writePng(filePath, w, h, rgba) {
  const ihdr = Buffer.alloc(13);
  ihdr.writeUInt32BE(w, 0); ihdr.writeUInt32BE(h, 4);
  ihdr[8] = 8; ihdr[9] = 6;
  const raw = Buffer.alloc(h * (1 + w * 4));
  for (let y = 0; y < h; y++) {
    raw[y * (1 + w * 4)] = 0;
    rgba.copy(raw, y * (1 + w * 4) + 1, y * w * 4, (y + 1) * w * 4);
  }
  const png = Buffer.concat([
    Buffer.from([137,80,78,71,13,10,26,10]),
    pngChunk("IHDR", ihdr),
    pngChunk("IDAT", zlib.deflateSync(raw)),
    pngChunk("IEND", Buffer.alloc(0)),
  ]);
  fs.writeFileSync(filePath, png);
}

const CUBE_FACES = [
  [0,1,2,3], // -Z north
  [5,4,7,6], // +Z south
  [4,0,3,7], // -X west
  [1,5,6,2], // +X east
  [3,2,6,7], // +Y up
  [4,5,1,0], // -Y down
];

const CLASS_COLORS = {
  warrior: { head: [170,180,195], chest: [140,152,168], legs: [110,120,136], feet: [90,96,108] },
  archer:  { head: [62,115,72],   chest: [120,86,54],   legs: [78,84,90],    feet: [92,62,38] },
  mage:    { head: [84,48,128],   chest: [108,58,158],  legs: [72,42,108],   feet: [60,36,88] },
};

function renderPreviewForClass(cls) {
  const cellW = 220, cellH = 260;
  const previewPoses = [
    { name: "idle", anim: "UAL_idle", phase: 0.25 },
    { name: "walk", anim: "UAL_walk", phase: 0.25 },
    { name: "crouch_walk_back", anim: "UAL_crouch_move", phase: 0.25 },
  ];
  const views = [
    { name: "front", proj: (p) => [-p[0], p[1], -p[2]] }, // looking at -Z (front)
    { name: "side",  proj: (p) => [-p[2], p[1], -p[0]] }, // looking from -X (right side)
    { name: "back",  proj: (p) => [p[0],  p[1],  p[2]] }, // looking at +Z (back)
  ];

  const W = cellW * 3, H = cellH * 3;
  const rgba = Buffer.alloc(W * H * 4);
  for (let i = 0; i < W * H; i++) {
    rgba[i*4] = 28; rgba[i*4+1] = 31; rgba[i*4+2] = 38; rgba[i*4+3] = 255;
  }

  function drawTri(zbuf, x0, y0, ox, oy, a, b, c, rgb) {
    // Compute face normal for simple directional lighting
    const ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2];
    const vx = c[0] - a[0], vy = c[1] - a[1], vz = c[2] - a[2];
    let nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
    const nl = Math.hypot(nx, ny, nz) || 1;
    nx /= nl; ny /= nl; nz /= nl;
    const shade = 0.55 + 0.45 * Math.abs(nx * 0.25 + ny * 0.55 + nz * 0.8);
    const cr = Math.min(255, Math.round(rgb[0] * shade));
    const cg = Math.min(255, Math.round(rgb[1] * shade));
    const cb = Math.min(255, Math.round(rgb[2] * shade));

    const scale = 5.4;
    const sx = (p) => ox + cellW * 0.5 + p[0] * scale;
    const sy = (p) => oy + cellH * 0.88 - p[1] * scale;
    const ax = sx(a), ay = sy(a), az = a[2];
    const bx = sx(b), by = sy(b), bz = b[2];
    const cx = sx(c), cy = sy(c), cz = c[2];

    const minX = Math.max(ox, Math.floor(Math.min(ax, bx, cx)));
    const maxX = Math.min(ox + cellW - 1, Math.ceil(Math.max(ax, bx, cx)));
    const minY = Math.max(oy, Math.floor(Math.min(ay, by, cy)));
    const maxY = Math.min(oy + cellH - 1, Math.ceil(Math.max(ay, by, cy)));
    const area = (bx - ax) * (cy - ay) - (cx - ax) * (by - ay);
    if (Math.abs(area) < 1e-4) return;
    const invA = 1 / area;

    for (let py = minY; py <= maxY; py++) {
      for (let px = minX; px <= maxX; px++) {
        const w0 = ((bx - px) * (cy - py) - (cx - px) * (by - py)) * invA;
        const w1 = ((cx - px) * (ay - py) - (ax - px) * (cy - py)) * invA;
        const w2 = 1 - w0 - w1;
        if (w0 >= -1e-4 && w1 >= -1e-4 && w2 >= -1e-4) {
          const z = w0 * az + w1 * bz + w2 * cz;
          const idx = py * W + px;
          if (z > zbuf[idx]) {
            zbuf[idx] = z;
            rgba[idx * 4] = cr;
            rgba[idx * 4 + 1] = cg;
            rgba[idx * 4 + 2] = cb;
            rgba[idx * 4 + 3] = 255;
          }
        }
      }
    }
  }

  const zbuf = new Float32Array(W * H).fill(-1e9);

  previewPoses.forEach((pose, row) => {
    const globals = evalPose(pose.anim, pose.phase);
    const skinned = skinVertices(globals);

    // Precompute armor triangles in glTF px space
    const armorTris = [];
    for (const b of ARMOR_BINDINGS) {
      const itemId = CLASS_ITEMS[cls][b.slot];
      const json = loadArmorModel(`${itemId}_${b.suffix}`);
      const nodeIdx = nodeByName.get(b.joint);
      let m = mat4Mul(globals[nodeIdx], mat4Scale(-b.scale, b.scale, b.scale));
      if (b.flipX180) m = mat4Mul(m, R_X_180);
      const col = CLASS_COLORS[cls][b.slot];
      for (const el of json.elements) {
        const c = transformArmorCubeCorners(el, m);
        for (const [i0, i1, i2, i3] of CUBE_FACES) {
          armorTris.push({ a: c[i0], b: c[i1], c: c[i2], col });
          armorTris.push({ a: c[i0], b: c[i2], c: c[i3], col });
        }
      }
    }

    views.forEach((view, colIdx) => {
      const ox = colIdx * cellW, oy = row * cellH;
      // Draw GLB Steve skin first
      for (const [i0, i1, i2] of skinMeshTris) {
        const a = view.proj(skinned[i0].p);
        const b = view.proj(skinned[i1].p);
        const c = view.proj(skinned[i2].p);
        const j = skinned[i0].domJoint;
        const skinCol = j === "0" || j === "2" || j === "3" || j === "102" || j === "103"
          ? [222, 180, 146] : [130, 145, 165];
        drawTri(zbuf, 0, 0, ox, oy, a, b, c, skinCol);
      }
      // Draw 3D armor
      for (const t of armorTris) {
        drawTri(zbuf, 0, 0, ox, oy, view.proj(t.a), view.proj(t.b), view.proj(t.c), t.col);
      }
    });
  });

  // Subtle grid dividers
  for (let i = 1; i < 3; i++) {
    for (let y = 0; y < H; y++) { const k = (y * W + i * cellW) * 4; rgba[k]=65; rgba[k+1]=70; rgba[k+2]=82; }
    for (let x = 0; x < W; x++) { const k = (i * cellH * W + x) * 4; rgba[k]=65; rgba[k+1]=70; rgba[k+2]=82; }
  }

  const outPath = path.join(OUT_DIR, `debug_preview_${cls}.png`);
  writePng(outPath, W, H, rgba);
  console.log("Wrote preview:", outPath);
}

for (const cls of ["warrior", "archer", "mage"]) {
  renderPreviewForClass(cls);
}
