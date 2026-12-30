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

// ---------- 4x4 column-major matrix & quaternion math ----------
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
gltf.nodes.forEach((n, idx) => {
  if (n.children) for (const c of n.children) nodeParent[c] = idx;
});

const skin = gltf.skins[0];
const ibms = readAcc(skin.inverseBindMatrices);
const JOINTS = ["0", "1", "waist", "pelvis", "2", "102", "3", "103", "4", "104", "5", "105"];
const jointInfo = JOINTS.map((name) => {
  const si = skin.joints.findIndex((ni) => gltf.nodes[ni].name === name);
  if (si < 0) throw new Error("Missing joint: " + name);
  return { name, nodeIdx: skin.joints[si], ibm: ibms[si] };
});

// Load GLB skin mesh triangles with rest Y and dominant joint for coverage testing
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
      const restPx = pos[i].map((v) => v * 16);
      const jName = gltf.nodes[skin.joints[bj]].name;
      // Classify covered zones for exposure testing
      let zone = "other";
      if ((jName === "2" || jName === "102" || jName === "3" || jName === "103") && restPx[1] >= 15.2 && restPx[1] <= 20.0) {
        zone = "elbow";
      } else if ((jName === "1" || jName === "waist" || jName === "pelvis") && restPx[1] >= 13.8 && restPx[1] <= 22.8 && Math.abs(restPx[0]) >= 3.9) {
        zone = "waist_side";
      } else if ((jName === "4" || jName === "104" || jName === "5" || jName === "105") && restPx[1] >= 5.2 && restPx[1] <= 10.0) {
        zone = "knee";
      }
      skinMeshVerts.push({ pos: pos[i], restPx, jts: jts[i], wts: wts[i], domJoint: jName, zone });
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
    return { times, vals };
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

function skinGlbVertices(globals) {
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
    return { p: out.map((x) => x * 16), domJoint: v.domJoint, zone: v.zone };
  });
}

// ---------- Exact R3Armor3D.java smooth skinning implementation ----------
const TORSO_CUTS = [12, 14, 16, 18, 20, 22, 24];
const ARM_CUTS = [12, 16, 17, 18, 19, 20, 24];
const LEG_CUTS = [0, 4, 5, 6, 7, 8, 10, 12];

function bindVertex(p, region) {
  const yPx = p[1] * 16;
  if (region === 0) return { p, prox: 0, dist: 0, w: 0 };
  if (region === 1) {
    if (yPx >= 24) return { p, prox: 1, dist: 1, w: 0 };
    if (yPx >= 18) return { p, prox: 1, dist: 2, w: Math.max(0, Math.min(1, (24 - yPx) / 6)) };
    if (yPx >= 12) return { p, prox: 2, dist: 3, w: Math.max(0, Math.min(1, (18 - yPx) / 6)) };
    return { p, prox: 3, dist: 3, w: 0 };
  }
  const upper = region * 2;
  if (region <= 3) return { p, prox: upper, dist: upper + 1, w: Math.max(0, Math.min(1, (19 - yPx) / 2)) };
  if (yPx > 10) return { p, prox: 3, dist: upper, w: Math.max(0, Math.min(1, (12 - yPx) / 2)) };
  return { p, prox: upper, dist: upper + 1, w: Math.max(0, Math.min(1, (7 - yPx) / 2)) };
}

function lerp3(a, b, t) {
  return [a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t];
}

function loadSkinnedArmorTris(modelId, col) {
  const json = JSON.parse(fs.readFileSync(path.join(MODELS_ARMOR, `${modelId}.json`), "utf8"));
  const tris = [];
  function emitFace(region, faces, name, a, b, c, d, side) {
    if (!faces[name]) return;
    if (!side || region === 0) {
      const ba = bindVertex(a, region), bb = bindVertex(b, region), bc = bindVertex(c, region), bd = bindVertex(d, region);
      tris.push({ a: ba, b: bb, c: bc, col }, { a: ba, b: bc, c: bd, col });
      return;
    }
    const cuts = region === 1 ? TORSO_CUTS : region <= 3 ? ARM_CUTS : LEG_CUTS;
    const topPx = a[1] * 16, botPx = d[1] * 16;
    let curL = a, curR = b;
    for (let i = cuts.length - 1; i >= 0; i--) {
      const yCut = cuts[i];
      if (yCut >= topPx - 1e-3 || yCut <= botPx + 1e-3) continue;
      const t = (topPx - yCut) / (topPx - botPx);
      const nextL = lerp3(a, d, t), nextR = lerp3(b, c, t);
      const ba = bindVertex(curL, region), bb = bindVertex(curR, region), bc = bindVertex(nextR, region), bd = bindVertex(nextL, region);
      tris.push({ a: ba, b: bb, c: bc, col }, { a: ba, b: bc, c: bd, col });
      curL = nextL; curR = nextR;
    }
    const ba = bindVertex(curL, region), bb = bindVertex(curR, region), bc = bindVertex(c, region), bd = bindVertex(d, region);
    tris.push({ a: ba, b: bb, c: bc, col }, { a: ba, b: bc, c: bd, col });
  }

  for (const cube of json.cubes) {
    const [x0, y0, z0] = cube.from.map((v) => v / 16);
    const [x1, y1, z1] = cube.to.map((v) => v / 16);
    // Validate UVs in [0, 1]
    for (const [fn, uv] of Object.entries(cube.faces)) {
      for (const u of uv) if (u < -0.01 || u > 1.01) throw new Error(`Invalid UV in ${modelId}.${cube.name}.${fn}`);
    }
    emitFace(cube.region, cube.faces, "north", [x1,y1,z0],[x0,y1,z0],[x0,y0,z0],[x1,y0,z0], true);
    emitFace(cube.region, cube.faces, "south", [x0,y1,z1],[x1,y1,z1],[x1,y0,z1],[x0,y0,z1], true);
    emitFace(cube.region, cube.faces, "west",  [x0,y1,z0],[x0,y1,z1],[x0,y0,z1],[x0,y0,z0], true);
    emitFace(cube.region, cube.faces, "east",  [x1,y1,z1],[x1,y1,z0],[x1,y0,z0],[x1,y0,z1], true);
    emitFace(cube.region, cube.faces, "up",    [x0,y1,z0],[x1,y1,z0],[x1,y1,z1],[x0,y1,z1], false);
    emitFace(cube.region, cube.faces, "down",  [x0,y0,z1],[x1,y0,z1],[x1,y0,z0],[x0,y0,z0], false);
  }
  return tris;
}

function deformVertex(bv, palette) {
  const p1 = mat4TransformPoint(palette[bv.prox], bv.p);
  if (bv.w <= 0) return p1.map((v) => v * 16);
  const p2 = mat4TransformPoint(palette[bv.dist], bv.p);
  return [
    (p1[0] + (p2[0] - p1[0]) * bv.w) * 16,
    (p1[1] + (p2[1] - p1[1]) * bv.w) * 16,
    (p1[2] + (p2[2] - p1[2]) * bv.w) * 16,
  ];
}

// ---------- PNG writer ----------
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
  fs.writeFileSync(filePath, Buffer.concat([
    Buffer.from([137,80,78,71,13,10,26,10]),
    pngChunk("IHDR", ihdr),
    pngChunk("IDAT", zlib.deflateSync(raw)),
    pngChunk("IEND", Buffer.alloc(0)),
  ]));
}

const CLASS_ITEMS = {
  warrior: [
    ["warrior_helmet",     [170,180,195]],
    ["warrior_chestplate", [140,152,168]],
    ["warrior_leggings",   [110,120,136]],
    ["warrior_boots",      [90,96,108]],
  ],
  archer: [
    ["archer_hood",        [62,115,72]],
    ["archer_chestplate",  [120,86,54]],
    ["archer_leggings",    [78,84,90]],
    ["archer_boots",       [92,62,38]],
  ],
  mage: [
    ["mage_hat",           [84,48,128]],
    ["mage_chestplate",    [108,58,158]],
    ["mage_leggings",      [72,42,108]],
    ["mage_boots",         [60,36,88]],
  ],
};

function makeProj(yawDeg, pitchDeg) {
  const yr = (yawDeg * Math.PI) / 180;
  const pr = (pitchDeg * Math.PI) / 180;
  const cy = Math.cos(yr), sy = Math.sin(yr);
  const cp = Math.cos(pr), sp = Math.sin(pr);
  return (p) => {
    const x1 = p[0] * cy - p[2] * sy;
    const z1 = p[0] * sy + p[2] * cy;
    const y2 = p[1] * cp - z1 * sp;
    const z2 = p[1] * sp + z1 * cp;
    return [x1, y2, z2];
  };
}

function rasterizeCell(rgba, zbuf, tagBuf, W, ox, oy, cellW, cellH, center2d, scale, proj, skinned, armorTris) {
  function drawTri(a, b, c, rgb, tag) {
    const ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2];
    const vx = c[0] - a[0], vy = c[1] - a[1], vz = c[2] - a[2];
    let nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
    const nl = Math.hypot(nx, ny, nz) || 1;
    nx /= nl; ny /= nl; nz /= nl;
    const shade = 0.55 + 0.45 * Math.abs(nx * 0.25 + ny * 0.55 + nz * 0.8);
    const cr = Math.min(255, Math.round(rgb[0] * shade));
    const cg = Math.min(255, Math.round(rgb[1] * shade));
    const cb = Math.min(255, Math.round(rgb[2] * shade));

    const ax = ox + cellW * 0.5 + (a[0] - center2d[0]) * scale;
    const ay = oy + cellH * 0.5 - (a[1] - center2d[1]) * scale;
    const bx = ox + cellW * 0.5 + (b[0] - center2d[0]) * scale;
    const by = oy + cellH * 0.5 - (b[1] - center2d[1]) * scale;
    const cx = ox + cellW * 0.5 + (c[0] - center2d[0]) * scale;
    const cy = oy + cellH * 0.5 - (c[1] - center2d[1]) * scale;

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
          const z = w0 * a[2] + w1 * b[2] + w2 * c[2];
          const idx = py * W + px;
          if (z > zbuf[idx]) {
            zbuf[idx] = z;
            if (tagBuf) tagBuf[idx] = tag;
            rgba[idx * 4] = cr;
            rgba[idx * 4 + 1] = cg;
            rgba[idx * 4 + 2] = cb;
            rgba[idx * 4 + 3] = 255;
          }
        }
      }
    }
  }

  for (const [i0, i1, i2] of skinMeshTris) {
    const v0 = skinned[i0], v1 = skinned[i1], v2 = skinned[i2];
    const r0 = skinMeshVerts[i0].restPx, r1 = skinMeshVerts[i1].restPx, r2 = skinMeshVerts[i2].restPx;
    const avgY = (r0[1] + r1[1] + r2[1]) / 3;
    const avgX = (r0[0] + r1[0] + r2[0]) / 3;
    const j = v0.domJoint;
    let zTag = 4;
    if ((j === "2" || j === "3") && avgY >= 20.0 && Math.abs(avgX) <= 4.35) zTag = 6; // armpit / inner shoulder
    else if ((j === "2" || j === "3") && avgY >= 20.0) zTag = 5; // shoulder outer/front/back/top
    else if ((j === "2" || j === "102" || j === "3" || j === "103") && avgY >= 15.5 && avgY < 20.0) zTag = 1; // elbow
    else if ((j === "1" || j === "waist" || j === "pelvis") && avgY >= 13.8 && avgY <= 22.8 && Math.abs(avgX) >= 3.9) zTag = 2; // waist side
    else if ((j === "4" || j === "104" || j === "5" || j === "105") && avgY >= 5.2 && avgY <= 10.0 && Math.abs(avgX) >= 0.35) zTag = 3; // knee
    // Highlight skin in bright peach/yellow/cyan so any leak stands out immediately!
    const col = zTag === 5 ? [255, 170, 120] : zTag === 6 ? [255, 220, 110] : zTag === 1 ? [255, 195, 150] : zTag === 2 ? [100, 190, 220] : zTag === 3 ? [120, 155, 200] : [220, 180, 145];
    drawTri(proj(v0.p), proj(v1.p), proj(v2.p), col, zTag);
  }
  for (const t of armorTris) {
    drawTri(proj(t.a), proj(t.b), proj(t.c), t.col, 10);
  }
}

function buildPoseData(cls, animName, phase) {
  const globals = evalPose(animName, phase);
  const palette = jointInfo.map((ji) => mat4Mul(globals[ji.nodeIdx], ji.ibm));
  const skinned = skinGlbVertices(globals);
  const armorTris = [];
  for (const [id, col] of CLASS_ITEMS[cls]) {
    for (const t of loadSkinnedArmorTris(id, col)) {
      armorTris.push({
        a: deformVertex(t.a, palette),
        b: deformVertex(t.b, palette),
        c: deformVertex(t.c, palette),
        col: t.col,
      });
    }
  }
  return { globals, skinned, armorTris };
}

// ---------- 1. Run 6-pose skin exposure coverage check across all 3 classes ----------
const COVERAGE_POSES = [
  ["idle", "UAL_idle", 0.25],
  ["walk", "UAL_walk", 0.25],
  ["attack_sword", "UAL_sword", 0.40],
  ["bow_aim", "UAL_bow_hold", 0.25],
  ["crouch_idle", "UAL_crouch_idle", 0.25],
  ["crouch_walk_back", "UAL_crouch_move", 0.25],
];
const COVERAGE_VIEWS = [
  makeProj(180, 0),  // front
  makeProj(90, 0),   // right side
  makeProj(-90, 0),  // left side
  makeProj(0, 0),    // back
  makeProj(45, 20),  // rear-right top 3/4
  makeProj(135, 20), // front-right top 3/4
];

console.log("=== 6-POSE x 3-CLASS SKIN-EXPOSURE COVERAGE AUDIT (SMOOTH-SKINNED R3Armor3D) ===");
let totalFailures = 0;
for (const cls of ["archer", "warrior", "mage"]) {
  for (const [pName, anim, phase] of COVERAGE_POSES) {
    const { skinned, armorTris } = buildPoseData(cls, anim, phase);
    let elbowPx = 0, waistSidePx = 0, kneePx = 0, shoulderPx = 0, armpitPx = 0, armorPx = 0;
    const cw = 160, ch = 180;
    const rgba = Buffer.alloc(cw * ch * 4);
    for (const proj of COVERAGE_VIEWS) {
      const zbuf = new Float32Array(cw * ch).fill(-1e9);
      const tagBuf = new Uint8Array(cw * ch);
      rasterizeCell(rgba, zbuf, tagBuf, cw, 0, 0, cw, ch, [0, 15], 4.2, proj, skinned, armorTris);
      for (let i = 0; i < tagBuf.length; i++) {
        if (tagBuf[i] === 1) elbowPx++;
        else if (tagBuf[i] === 2) waistSidePx++;
        else if (tagBuf[i] === 3) kneePx++;
        else if (tagBuf[i] === 5) shoulderPx++;
        else if (tagBuf[i] === 6) armpitPx++;
        else if (tagBuf[i] === 10) armorPx++;
      }
    }
    const sPct = ((shoulderPx / Math.max(1, armorPx)) * 100).toFixed(2);
    const aPct = ((armpitPx / Math.max(1, armorPx)) * 100).toFixed(2);
    const ePct = ((elbowPx / Math.max(1, armorPx)) * 100).toFixed(2);
    const wPct = ((waistSidePx / Math.max(1, armorPx)) * 100).toFixed(2);
    const kPct = ((kneePx / Math.max(1, armorPx)) * 100).toFixed(2);
    console.log(`${cls.padEnd(8)} | ${pName.padEnd(16)} | shoulder=${shoulderPx}px (${sPct}%) | armpit=${armpitPx}px (${aPct}%) | elbow=${elbowPx}px (${ePct}%) | waistSide=${waistSidePx}px (${wPct}%) | knee=${kneePx}px (${kPct}%)`);
    if (parseFloat(sPct) > 0.25 || parseFloat(aPct) > 0.25 || parseFloat(ePct) > 0.5 || parseFloat(wPct) > 0.5 || parseFloat(kPct) > 0.5) {
      totalFailures++;
    }
  }
}

// ---------- 2. Render full-body previews + zoomed bend close-up previews ----------
for (const cls of ["warrior", "archer", "mage"]) {
  // Full-body 3x3 preview (idle, walk, crouch_walk_back x front, side, back)
  {
    const cw = 220, ch = 260, W = cw * 3, H = ch * 3;
    const rgba = Buffer.alloc(W * H * 4);
    for (let i = 0; i < W * H; i++) { rgba[i*4]=28; rgba[i*4+1]=31; rgba[i*4+2]=38; rgba[i*4+3]=255; }
    const zbuf = new Float32Array(W * H).fill(-1e9);
    const rows = [["UAL_idle", 0.25], ["UAL_walk", 0.25], ["UAL_crouch_move", 0.25]];
    const views = [makeProj(180, 0), makeProj(90, 0), makeProj(0, 0)];
    rows.forEach(([anim, phase], r) => {
      const { skinned, armorTris } = buildPoseData(cls, anim, phase);
      views.forEach((proj, c) => {
        rasterizeCell(rgba, zbuf, null, W, c * cw, r * ch, cw, ch, [0, 15], 5.4, proj, skinned, armorTris);
      });
    });
    for (let i = 1; i < 3; i++) {
      for (let y = 0; y < H; y++) { const k = (y * W + i * cw) * 4; rgba[k]=65; rgba[k+1]=70; rgba[k+2]=82; }
      for (let x = 0; x < W; x++) { const k = (i * ch * W + x) * 4; rgba[k]=65; rgba[k+1]=70; rgba[k+2]=82; }
    }
    writePng(path.join(OUT_DIR, `debug_preview_${cls}.png`), W, H, rgba);
  }

  // Zoomed 3x2 close-up preview (Row 1: attack_sword elbow/side/waist-3/4; Row 2: crouch_walk_back elbow/waist-side/knee)
  {
    const cw = 260, ch = 260, W = cw * 3, H = ch * 2;
    const rgba = Buffer.alloc(W * H * 4);
    for (let i = 0; i < W * H; i++) { rgba[i*4]=24; rgba[i*4+1]=27; rgba[i*4+2]=34; rgba[i*4+3]=255; }
    const zbuf = new Float32Array(W * H).fill(-1e9);

    const sword = buildPoseData(cls, "UAL_sword", 0.40);
    const crouch = buildPoseData(cls, "UAL_crouch_move", 0.25);

    const cells = [
      // Row 0 (attack_sword): elbow side, elbow rear-3/4, waist side rear-3/4
      { r: 0, c: 0, data: sword,  proj: makeProj(90, 5),   center: [0, 18.5], scale: 13.5 },
      { r: 0, c: 1, data: sword,  proj: makeProj(40, 8),   center: [0, 18.5], scale: 13.5 },
      { r: 0, c: 2, data: sword,  proj: makeProj(-45, 5),  center: [0, 16.5], scale: 13.5 },
      // Row 1 (crouch_walk_back): elbow front-3/4, waist side, knee side-3/4
      { r: 1, c: 0, data: crouch, proj: makeProj(140, 10), center: [0, 14.0], scale: 13.5 },
      { r: 1, c: 1, data: crouch, proj: makeProj(85, 5),   center: [0, 13.0], scale: 13.5 },
      { r: 1, c: 2, data: crouch, proj: makeProj(120, 5),  center: [0, 6.5],  scale: 15.0 },
    ];
    for (const cell of cells) {
      rasterizeCell(rgba, zbuf, null, W, cell.c * cw, cell.r * ch, cw, ch, cell.center, cell.scale, cell.proj, cell.data.skinned, cell.data.armorTris);
    }
    for (let i = 1; i < 3; i++) for (let y = 0; y < H; y++) { const k = (y * W + i * cw) * 4; rgba[k]=70; rgba[k+1]=76; rgba[k+2]=90; }
    for (let x = 0; x < W; x++) { const k = (ch * W + x) * 4; rgba[k]=70; rgba[k+1]=76; rgba[k+2]=90; }
    const outPath = path.join(OUT_DIR, `debug_closeup_${cls}.png`);
    writePng(outPath, W, H, rgba);
    console.log("Wrote closeup:", outPath);
  }

  // Dedicated 4x2 SHOULDERS close-up preview:
  // Row 0 (idle - arms down): Front | Side | Back | Top 3/4
  // Row 1 (bow_aim / attack_sword - arms raised): Front (bow_aim) | Side (bow_aim) | Back (bow_aim) | Top 3/4 (attack_sword)
  {
    const cw = 240, ch = 240, W = cw * 4, H = ch * 2;
    const rgba = Buffer.alloc(W * H * 4);
    for (let i = 0; i < W * H; i++) { rgba[i*4]=24; rgba[i*4+1]=27; rgba[i*4+2]=34; rgba[i*4+3]=255; }
    const zbuf = new Float32Array(W * H).fill(-1e9);

    const idle = buildPoseData(cls, "UAL_idle", 0.25);
    const bow = buildPoseData(cls, "UAL_bow_hold", 0.25);
    const sword = buildPoseData(cls, "UAL_sword", 0.40);

    const cells = [
      { r: 0, c: 0, data: idle,  proj: makeProj(180, 5),  center: [0, 21.5], scale: 12.5 },
      { r: 0, c: 1, data: idle,  proj: makeProj(90, 5),   center: [0, 21.5], scale: 12.5 },
      { r: 0, c: 2, data: idle,  proj: makeProj(0, 5),    center: [0, 21.5], scale: 12.5 },
      { r: 0, c: 3, data: idle,  proj: makeProj(140, 28), center: [0, 21.5], scale: 12.5 },
      { r: 1, c: 0, data: bow,   proj: makeProj(180, 5),  center: [0, 21.5], scale: 12.5 },
      { r: 1, c: 1, data: bow,   proj: makeProj(90, 5),   center: [0, 21.5], scale: 12.5 },
      { r: 1, c: 2, data: bow,   proj: makeProj(0, 5),    center: [0, 21.5], scale: 12.5 },
      { r: 1, c: 3, data: sword, proj: makeProj(45, 25),  center: [0, 21.0], scale: 12.5 },
    ];
    for (const cell of cells) {
      rasterizeCell(rgba, zbuf, null, W, cell.c * cw, cell.r * ch, cw, ch, cell.center, cell.scale, cell.proj, cell.data.skinned, cell.data.armorTris);
    }
    for (let i = 1; i < 4; i++) for (let y = 0; y < H; y++) { const k = (y * W + i * cw) * 4; rgba[k]=70; rgba[k+1]=76; rgba[k+2]=90; }
    for (let x = 0; x < W; x++) { const k = (ch * W + x) * 4; rgba[k]=70; rgba[k+1]=76; rgba[k+2]=90; }
    const outPath = path.join(OUT_DIR, `debug_shoulders_${cls}.png`);
    writePng(outPath, W, H, rgba);
    console.log("Wrote shoulders closeup:", outPath);
  }
}

if (totalFailures > 0) {
  console.error(`FAILED: ${totalFailures} pose/class combinations exceeded skin exposure threshold!`);
  process.exit(1);
}
console.log("ALL COVERAGE ASSERTIONS PASSED!");
