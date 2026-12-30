const fs = require("fs");
const path = require("path");

const ROOT = "c:\\Users\\balen\\Desktop\\towerofentropy\\minecraft";
const BB_ARMOR = path.join(ROOT, "blockbench", "armor");
const MODELS_ITEM = path.join(ROOT, "src", "main", "resources", "assets", "towerofentropy", "models", "item");
const MODELS_ARMOR = path.join(MODELS_ITEM, "armor");

const PIECES = [
  ["warrior", "warrior_helmet", "head"],
  ["warrior", "warrior_chestplate", "chest"],
  ["warrior", "warrior_leggings", "legs"],
  ["warrior", "warrior_boots", "feet"],
  ["archer", "archer_hood", "head"],
  ["archer", "archer_chestplate", "chest"],
  ["archer", "archer_leggings", "legs"],
  ["archer", "archer_boots", "feet"],
  ["mage", "mage_hat", "head"],
  ["mage", "mage_chestplate", "chest"],
  ["mage", "mage_leggings", "legs"],
  ["mage", "mage_boots", "feet"],
];

if (fs.existsSync(MODELS_ARMOR)) {
  for (const f of fs.readdirSync(MODELS_ARMOR)) {
    if (f.endsWith(".json")) fs.unlinkSync(path.join(MODELS_ARMOR, f));
  }
}
fs.mkdirSync(MODELS_ARMOR, { recursive: true });

const round3 = (v) => Math.round(v * 1000) / 1000;

function makeSolidFaces(uv) {
  return {
    north: [...uv],
    south: [...uv],
    east: [...uv],
    west: [...uv],
    up: [...uv],
    down: [...uv],
  };
}

/**
 * Order-preserving radial outward shift (NO clamping to a single flat plane!).
 * Preserves relative depth between stacked relief plates while cleanly clearing the GLB 2nd-layer skin:
 * - head (0):       GLB outer shell X/Z=+/-4.50, Y=32.50 -> shift outer walls by +0.38px (preserves ordering!)
 * - body (1):       GLB outer shell X=+/-4.25, Z=+/-2.25 -> shift outer walls by +0.32px
 * - arms (2/3):     GLB outer shell |x-cx|=2.25, |z|=2.25 -> shift outer walls by +0.32px
 * - legs/feet(4/5): GLB outer shell |x-cx|=2.25, |z|=2.25 -> shift outer walls by +0.32px, boot y0 >= 0.0
 */
function applyRadialClearance(region, from, to, isBoot) {
  let [x0, y0, z0] = from;
  let [x1, y1, z1] = to;

  if (region === 0) {
    const pad = 0.38;
    if (x0 < -3.95) x0 -= pad;
    if (x1 > 3.95) x1 += pad;
    if (z0 < -3.95) z0 -= pad;
    if (z1 > 3.95) z1 += pad;
    if (y1 > 31.95) y1 += pad;
  } else if (region === 1) {
    const pad = 0.32;
    if (x0 < -3.95) x0 -= pad;
    if (x1 > 3.95) x1 += pad;
    if (z0 < -1.95) z0 -= pad;
    if (z1 > 1.95) z1 += pad;
  } else if (region === 2 || region === 3) {
    const cx = region === 2 ? 6.0 : -6.0;
    const pad = 0.32;
    if (x0 < cx - 1.95) x0 -= pad;
    if (x1 > cx + 1.95) x1 += pad;
    if (z0 < -1.95) z0 -= pad;
    if (z1 > 1.95) z1 += pad;
  } else if (region === 4 || region === 5) {
    const cx = region === 4 ? 1.9 : -1.9;
    const pad = 0.32;
    if (x0 < cx - 1.95) x0 -= pad;
    if (x1 > cx + 1.95) x1 += pad;
    if (z0 < -1.95) z0 -= pad;
    if (z1 > 1.95) z1 += pad;
    if (isBoot && y0 < 0.0) y0 = 0.0;
    if (isBoot && y1 > 4.90 && y1 < 5.08) y1 = 5.08;
    if (!isBoot && y1 > 10.50 && y1 < 12.05) y1 = 12.05;
  }

  return {
    from: [round3(x0), round3(y0), round3(z0)],
    to: [round3(x1), round3(y1), round3(z1)],
  };
}

/**
 * Synthesizes missing torso flanks, shoulder/armpit closures, inner sleeves, and inner leg panels.
 * Slightly inset relative to adjacent front/back plates so they never share coplanar outer faces.
 */
function syntheticFlankCubes(cls, slot, texW, texH) {
  const norm = (uv) => [
    round3(uv[0] / texW),
    round3(uv[1] / texH),
    round3(uv[2] / texW),
    round3(uv[3] / texH),
  ];
  const out = [];

  if (slot === "chest") {
    const sleeveUv = norm([16.5, 16.5, 23.5, 23.5]);
    if (cls === "mage") {
      const tunicUv = norm([0.5, 0.5, 7.5, 7.5]);
      out.push({ region: 1, name: "tunic_side_r", from: [-4.42, 13.64, -2.32], to: [-4.00, 24.36, 2.32], faces: makeSolidFaces(tunicUv), synthetic: true });
      out.push({ region: 1, name: "tunic_side_l", from: [4.00, 13.64, -2.32], to: [4.42, 24.36, 2.32], faces: makeSolidFaces(tunicUv), synthetic: true });
      out.push({ region: 1, name: "torso_top_r", from: [-4.38, 23.52, -2.30], to: [-1.75, 24.38, 2.30], faces: makeSolidFaces(tunicUv), synthetic: true });
      out.push({ region: 1, name: "torso_top_l", from: [1.75, 23.52, -2.30], to: [4.38, 24.38, 2.30], faces: makeSolidFaces(tunicUv), synthetic: true });
      out.push({ region: 3, name: "sleeve_r_in", from: [-4.00, 14.44, -2.30], to: [-3.58, 24.34, 2.30], faces: makeSolidFaces(sleeveUv), synthetic: true });
      out.push({ region: 2, name: "sleeve_l_in", from: [3.58, 14.44, -2.30], to: [4.00, 24.34, 2.30], faces: makeSolidFaces(sleeveUv), synthetic: true });
      out.push({ region: 3, name: "shoulder_r_cap_in", from: [-8.36, 24.04, -2.34], to: [-3.60, 24.40, 2.34], faces: makeSolidFaces(tunicUv), synthetic: true });
      out.push({ region: 2, name: "shoulder_l_cap_in", from: [3.60, 24.04, -2.34], to: [8.36, 24.40, 2.34], faces: makeSolidFaces(tunicUv), synthetic: true });
      out.push({ region: 3, name: "shoulder_r_in_front", from: [-4.36, 20.54, -2.44], to: [-3.60, 24.36, -2.02], faces: makeSolidFaces(tunicUv), synthetic: true });
      out.push({ region: 3, name: "shoulder_r_in_back", from: [-4.36, 20.54, 2.02], to: [-3.60, 24.36, 2.44], faces: makeSolidFaces(tunicUv), synthetic: true });
      out.push({ region: 2, name: "shoulder_l_in_front", from: [3.60, 20.54, -2.44], to: [4.36, 24.36, -2.02], faces: makeSolidFaces(tunicUv), synthetic: true });
      out.push({ region: 2, name: "shoulder_l_in_back", from: [3.60, 20.54, 2.02], to: [4.36, 24.36, 2.44], faces: makeSolidFaces(tunicUv), synthetic: true });
    } else if (cls === "archer") {
      const vestUv = norm([0.5, 16.5, 7.5, 23.5]);
      const leatherUv = norm([0.5, 0.5, 7.5, 7.5]);
      out.push({ region: 1, name: "vest_side_r", from: [-4.42, 13.64, -2.32], to: [-4.00, 24.36, 2.32], faces: makeSolidFaces(vestUv), synthetic: true });
      out.push({ region: 1, name: "vest_side_l", from: [4.00, 13.64, -2.32], to: [4.42, 24.36, 2.32], faces: makeSolidFaces(vestUv), synthetic: true });
      out.push({ region: 1, name: "torso_top_r", from: [-4.38, 23.52, -2.30], to: [-1.75, 24.38, 2.30], faces: makeSolidFaces(vestUv), synthetic: true });
      out.push({ region: 1, name: "torso_top_l", from: [1.75, 23.52, -2.30], to: [4.38, 24.38, 2.30], faces: makeSolidFaces(vestUv), synthetic: true });
      out.push({ region: 3, name: "sleeve_r_in", from: [-4.00, 14.44, -2.30], to: [-3.58, 24.34, 2.30], faces: makeSolidFaces(sleeveUv), synthetic: true });
      out.push({ region: 2, name: "sleeve_l_in", from: [3.58, 14.44, -2.30], to: [4.00, 24.34, 2.30], faces: makeSolidFaces(sleeveUv), synthetic: true });
      out.push({ region: 3, name: "shoulder_r_mid_front", from: [-8.38, 20.98, -2.44], to: [-3.60, 22.38, -2.02], faces: makeSolidFaces(sleeveUv), synthetic: true });
      out.push({ region: 3, name: "shoulder_r_mid_back", from: [-8.38, 20.98, 2.02], to: [-3.60, 22.38, 2.44], faces: makeSolidFaces(sleeveUv), synthetic: true });
      out.push({ region: 2, name: "shoulder_l_mid_front", from: [3.60, 20.98, -2.44], to: [8.38, 22.38, -2.02], faces: makeSolidFaces(sleeveUv), synthetic: true });
      out.push({ region: 2, name: "shoulder_l_mid_back", from: [3.60, 20.98, 2.02], to: [8.38, 22.38, 2.44], faces: makeSolidFaces(sleeveUv), synthetic: true });
      out.push({ region: 3, name: "shoulder_r_cap_in", from: [-8.36, 24.04, -2.34], to: [-3.60, 24.40, 2.34], faces: makeSolidFaces(leatherUv), synthetic: true });
      out.push({ region: 2, name: "shoulder_l_cap_in", from: [3.60, 24.04, -2.34], to: [8.36, 24.40, 2.34], faces: makeSolidFaces(leatherUv), synthetic: true });
      out.push({ region: 3, name: "shoulder_r_in_front", from: [-4.36, 22.32, -2.44], to: [-3.60, 24.36, -2.02], faces: makeSolidFaces(leatherUv), synthetic: true });
      out.push({ region: 3, name: "shoulder_r_in_back", from: [-4.36, 22.32, 2.02], to: [-3.60, 24.36, 2.44], faces: makeSolidFaces(leatherUv), synthetic: true });
      out.push({ region: 2, name: "shoulder_l_in_front", from: [3.60, 22.32, -2.44], to: [4.36, 24.36, -2.02], faces: makeSolidFaces(leatherUv), synthetic: true });
      out.push({ region: 2, name: "shoulder_l_in_back", from: [3.60, 22.32, 2.02], to: [4.36, 24.36, 2.44], faces: makeSolidFaces(leatherUv), synthetic: true });
    } else if (cls === "warrior") {
      const plateUv = norm([0.5, 0.5, 7.5, 7.5]);
      const mailUv = norm([16.5, 16.5, 23.5, 23.5]);
      out.push({ region: 1, name: "chest_side_r", from: [-4.42, 18.04, -2.32], to: [-4.00, 24.36, 2.32], faces: makeSolidFaces(plateUv), synthetic: true });
      out.push({ region: 1, name: "chest_side_l", from: [4.00, 18.04, -2.32], to: [4.42, 24.36, 2.32], faces: makeSolidFaces(plateUv), synthetic: true });
      out.push({ region: 1, name: "torso_top_r", from: [-4.38, 23.52, -2.30], to: [-1.75, 24.38, 2.30], faces: makeSolidFaces(plateUv), synthetic: true });
      out.push({ region: 1, name: "torso_top_l", from: [1.75, 23.52, -2.30], to: [4.38, 24.38, 2.30], faces: makeSolidFaces(plateUv), synthetic: true });
      out.push({ region: 1, name: "waist_mail_side_r", from: [-4.40, 13.64, -2.30], to: [-4.00, 17.98, 2.30], faces: makeSolidFaces(mailUv), synthetic: true });
      out.push({ region: 1, name: "waist_mail_side_l", from: [4.00, 13.64, -2.30], to: [4.40, 17.98, 2.30], faces: makeSolidFaces(mailUv), synthetic: true });
      out.push({ region: 3, name: "sleeve_r_in", from: [-4.00, 14.44, -2.30], to: [-3.58, 24.34, 2.30], faces: makeSolidFaces(sleeveUv), synthetic: true });
      out.push({ region: 2, name: "sleeve_l_in", from: [3.58, 14.44, -2.30], to: [4.00, 24.34, 2.30], faces: makeSolidFaces(sleeveUv), synthetic: true });
      out.push({ region: 3, name: "shoulder_r_cap_in", from: [-8.36, 24.04, -2.34], to: [-3.60, 24.40, 2.34], faces: makeSolidFaces(plateUv), synthetic: true });
      out.push({ region: 2, name: "shoulder_l_cap_in", from: [3.60, 24.04, -2.34], to: [8.36, 24.40, 2.34], faces: makeSolidFaces(plateUv), synthetic: true });
      out.push({ region: 3, name: "shoulder_r_in_front", from: [-4.36, 21.14, -2.44], to: [-3.60, 24.36, -2.02], faces: makeSolidFaces(plateUv), synthetic: true });
      out.push({ region: 3, name: "shoulder_r_in_back", from: [-4.36, 21.14, 2.02], to: [-3.60, 24.36, 2.44], faces: makeSolidFaces(plateUv), synthetic: true });
      out.push({ region: 2, name: "shoulder_l_in_front", from: [3.60, 21.14, -2.44], to: [4.36, 24.36, -2.02], faces: makeSolidFaces(plateUv), synthetic: true });
      out.push({ region: 2, name: "shoulder_l_in_back", from: [3.60, 21.14, 2.02], to: [4.36, 24.36, 2.44], faces: makeSolidFaces(plateUv), synthetic: true });
    }
  } else if (slot === "legs") {
    const legUv = norm([16.5, 16.5, 23.5, 23.5]);
    out.push({ region: 5, name: "leg_r_in", from: [0.00, 5.04, -2.32], to: [0.42, 12.02, 2.32], faces: makeSolidFaces(legUv), synthetic: true });
    out.push({ region: 4, name: "leg_l_in", from: [-0.42, 5.04, -2.32], to: [0.00, 12.02, 2.32], faces: makeSolidFaces(legUv), synthetic: true });
  } else if (slot === "feet") {
    const bootUv = norm([16.5, 16.5, 23.5, 23.5]);
    out.push({ region: 5, name: "boot_r_in", from: [0.00, 0.04, -2.32], to: [0.42, 5.04, 2.32], faces: makeSolidFaces(bootUv), synthetic: true });
    out.push({ region: 4, name: "boot_l_in", from: [-0.42, 0.04, -2.32], to: [0.00, 5.04, 2.32], faces: makeSolidFaces(bootUv), synthetic: true });
  }

  return out;
}

function overlap1D(a0, a1, b0, b1) {
  return Math.min(a1, b1) - Math.max(a0, b0) > 0.01;
}

/**
 * Eliminates coplanar overlapping face pairs (the #1 cause of OpenGL z-fighting / flickering)
 * by micro-insetting the secondary cube's colliding plane by 0.025px (imperceptible at 16px/block,
 * completely eliminates depth-buffer fighting).
 */
function resolveCoplanarFaces(cubes) {
  const EPS = 0.022;
  const NUDGE = 0.026;
  for (let pass = 0; pass < 4; pass++) {
    let fixed = 0;
    for (let i = 0; i < cubes.length; i++) {
      for (let k = i + 1; k < cubes.length; k++) {
        const a = cubes[i], b = cubes[k];
        if (a.region !== b.region) continue;
        // Prefer nudging synthetic cube; otherwise nudge cube k (later in list)
        const target = a.synthetic && !b.synthetic ? a : b;
        const other = target === a ? b : a;
        const planes = [
          [0, 0, overlap1D(a.from[1], a.to[1], b.from[1], b.to[1]) && overlap1D(a.from[2], a.to[2], b.from[2], b.to[2]), +1],
          [0, 1, overlap1D(a.from[1], a.to[1], b.from[1], b.to[1]) && overlap1D(a.from[2], a.to[2], b.from[2], b.to[2]), -1],
          [1, 0, overlap1D(a.from[0], a.to[0], b.from[0], b.to[0]) && overlap1D(a.from[2], a.to[2], b.from[2], b.to[2]), +1],
          [1, 1, overlap1D(a.from[0], a.to[0], b.from[0], b.to[0]) && overlap1D(a.from[2], a.to[2], b.from[2], b.to[2]), -1],
          [2, 0, overlap1D(a.from[0], a.to[0], b.from[0], b.to[0]) && overlap1D(a.from[1], a.to[1], b.from[1], b.to[1]), +1],
          [2, 1, overlap1D(a.from[0], a.to[0], b.from[0], b.to[0]) && overlap1D(a.from[1], a.to[1], b.from[1], b.to[1]), -1],
        ];
        for (const [axis, isMax, ov, dir] of planes) {
          if (!ov) continue;
          const tv = isMax ? target.to[axis] : target.from[axis];
          const ovVal = isMax ? other.to[axis] : other.from[axis];
          if (Math.abs(tv - ovVal) < EPS) {
            const span = target.to[axis] - target.from[axis];
            if (span > NUDGE * 2.2) {
              if (isMax) target.to[axis] = round3(target.to[axis] + dir * NUDGE);
              else target.from[axis] = round3(target.from[axis] + dir * NUDGE);
              fixed++;
            } else {
              // Very thin plate: remove the duplicate colliding face instead of collapsing thickness
              const faceName = axis === 0 ? (isMax ? "east" : "west") : axis === 1 ? (isMax ? "up" : "down") : (isMax ? "south" : "north");
              if (target.faces[faceName]) {
                delete target.faces[faceName];
                fixed++;
              }
            }
          }
        }
      }
    }
    if (fixed === 0) break;
  }
  for (const c of cubes) delete c.synthetic;
}

const exported = [];

for (const [cls, id, slot] of PIECES) {
  fs.writeFileSync(
    path.join(MODELS_ITEM, `${id}.json`),
    JSON.stringify({ parent: `towerofentropy:item/${id}_3d_proto` }, null, 2)
  );

  const bbPath = path.join(BB_ARMOR, cls, `${id}.bbmodel`);
  const bb = JSON.parse(fs.readFileSync(bbPath, "utf8"));
  const elemByUuid = new Map(bb.elements.map((e) => [e.uuid, e]));
  const texW = bb.resolution.width;
  const texH = bb.resolution.height;

  const yOff = slot === "head" ? 20.0 : slot === "chest" ? 10.0 : 0.0;
  const cubes = [];

  for (const group of bb.outliner) {
    if (typeof group === "string") continue;
    if (group.name === "reference" || group.export === false) continue;

    let region = -1;
    if (slot === "head" && group.name === "head") region = 0;
    else if (slot === "chest" && group.name === "body") region = 1;
    else if (slot === "chest" && group.name === "left_arm") region = 2;
    else if (slot === "chest" && group.name === "right_arm") region = 3;
    else if (slot === "legs" && group.name === "waist") region = 1;
    else if ((slot === "legs" || slot === "feet") && group.name === "left_leg") region = 4;
    else if ((slot === "legs" || slot === "feet") && group.name === "right_leg") region = 5;
    if (region < 0) continue;

    for (const uid of group.children) {
      const e = elemByUuid.get(uid);
      if (!e || e.export === false) continue;

      const rawFrom = [
        Math.min(e.from[0], e.to[0]) - 8.0,
        Math.min(e.from[1], e.to[1]) + yOff,
        Math.min(e.from[2], e.to[2]) - 8.0,
      ];
      const rawTo = [
        Math.max(e.from[0], e.to[0]) - 8.0,
        Math.max(e.from[1], e.to[1]) + yOff,
        Math.max(e.from[2], e.to[2]) - 8.0,
      ];

      const { from, to } = applyRadialClearance(region, rawFrom, rawTo, slot === "feet");
      const faces = {};
      for (const [fn, fd] of Object.entries(e.faces)) {
        faces[fn] = [
          round3(fd.uv[0] / texW),
          round3(fd.uv[1] / texH),
          round3(fd.uv[2] / texW),
          round3(fd.uv[3] / texH),
        ];
      }
      cubes.push({ region, name: e.name, from, to, faces });
    }
  }

  cubes.push(...syntheticFlankCubes(cls, slot, texW, texH));
  resolveCoplanarFaces(cubes);

  const outPath = path.join(MODELS_ARMOR, `${id}.json`);
  fs.writeFileSync(
    outPath,
    JSON.stringify(
      {
        credit: `Tower of Entropy - ${id} skinned 3D armor mesh (auto-generated from ${id}.bbmodel)`,
        texture: `towerofentropy:textures/item/${id}_3d.png`,
        cubes,
      },
      null,
      2
    )
  );
  exported.push(`${id}.json (${cubes.length} cubes)`);
}

console.log(`Exported ${exported.length} de-coplanarized skinned 3D armor meshes:`);
console.log(exported.join("\n"));
