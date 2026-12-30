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

// Clean old per-bone models before regenerating
if (fs.existsSync(MODELS_ARMOR)) {
  for (const f of fs.readdirSync(MODELS_ARMOR)) {
    if (f.endsWith(".json")) fs.unlinkSync(path.join(MODELS_ARMOR, f));
  }
}
fs.mkdirSync(MODELS_ARMOR, { recursive: true });

// Exact R3 GLB rest world positions (in 16px = 1 block Steve coordinates, floor Y = 0, center X = 8, center Z = 8):
// pelvis: (8, 12, 8), R=identity
// waist:  (8, 18, 8), R=identity
// 1 (upper torso):     (8, 24, 8),    R=RotX(180)
// 0 (head):            (8, 24, 8),    R=RotX(180)
// 2 (left upper arm):  (13, 22, 8),   R=RotX(180) -> 102 (left forearm):  (13, 18, 8)
// 3 (right upper arm): (3, 22, 8),    R=RotX(180) -> 103 (right forearm): (3, 18, 8)
// 4 (left upper leg):  (9.9, 12, 8),  R=RotX(180) -> 104 (left shin):     (9.9, 6, 8)
// 5 (right upper leg): (6.1, 12, 8),  R=RotX(180) -> 105 (right shin):    (6.1, 6, 8)
//
// IMPORTANT COORDINATE CONTRACT WITH R3Armor3D.java:
// PlayerRendererR3 applies root ps.scale(-0.9375, 0.9375, 0.9375) (det < 0).
// To restore positive determinant (+1) and prevent OpenGL backface culling in ItemRenderer,
// R3Armor3D applies pose.scale(-1, 1, 1) (plus RotX(180) for flipX180 joints).
// That scale(-1, 1, 1) negates model-local X: a model vertex at mx lands at -(mx - 8) in glTF bone space.
// Because Blockbench (+X, +Y, -Z) already matches glTF (+X, +Y, -Z) with ZERO X flip, we MUST pre-mirror X
// around 8 here:
//   mx_from = 8 + px - bx_to
//   mx_to   = 8 + px - bx_from
// and swap east <-> west faces + flip horizontal UVs (u1 <-> u2) so that after R3Armor3D's scale(-1, 1, 1)
// every single armor cube lands at its exact glTF position with exact UV orientation and positive winding!

const exportedModels = [];
const round3 = (v) => Math.round(v * 1000) / 1000;
const EPS = 1e-4;

function cloneFace(fd) {
  return { ...fd, uv: [...fd.uv] };
}

/**
 * Geometrically splits cubes crossing the horizontal plane Y = yCut into { upper, lower },
 * proportionally rescaling vertical UVs on side faces (north, south, east, west).
 */
function splitAtY(cubes, yCut) {
  const upper = [];
  const lower = [];
  for (const e of cubes) {
    const y0 = Math.min(e.from[1], e.to[1]);
    const y1 = Math.max(e.from[1], e.to[1]);
    if (y0 >= yCut - EPS) {
      upper.push(e);
    } else if (y1 <= yCut + EPS) {
      lower.push(e);
    } else {
      // Cube strictly crosses yCut: geometrically split with proportional UV interpolation.
      // In Minecraft/Blockbench side faces, v1 is top (y1) and v2 is bottom (y0).
      const tTop = (y1 - yCut) / (y1 - y0);
      const hiFaces = {};
      const loFaces = {};
      for (const [fname, fd] of Object.entries(e.faces)) {
        const hiF = cloneFace(fd);
        const loF = cloneFace(fd);
        if (fname === "north" || fname === "south" || fname === "east" || fname === "west") {
          const [u1, v1, u2, v2] = fd.uv;
          const vMid = v1 + (v2 - v1) * tTop;
          hiF.uv = [u1, v1, u2, vMid];
          loF.uv = [u1, vMid, u2, v2];
        }
        hiFaces[fname] = hiF;
        loFaces[fname] = loF;
      }
      upper.push({
        ...e,
        name: `${e.name}_hi`,
        from: [e.from[0], yCut, e.from[2]],
        to: [e.to[0], y1, e.to[2]],
        faces: hiFaces,
      });
      lower.push({
        ...e,
        name: `${e.name}_lo`,
        from: [e.from[0], y0, e.from[2]],
        to: [e.to[0], yCut, e.to[2]],
        faces: loFaces,
      });
    }
  }
  return { upper, lower };
}

function snapAngle(deg) {
  const allowed = [-45, -22.5, 0, 22.5, 45];
  let best = 0;
  let bestDist = Infinity;
  for (const a of allowed) {
    const d = Math.abs(deg - a);
    if (d < bestDist) {
      bestDist = d;
      best = a;
    }
  }
  return best;
}

function writePartModel(id, suffix, pivot, elements, texW, texH) {
  if (elements.length === 0) return;
  const [px, py, pz] = pivot;
  const dy = 8 - py;
  const dz = 8 - pz;

  const mcElements = elements.map((e) => {
    const bx0 = Math.min(e.from[0], e.to[0]);
    const bx1 = Math.max(e.from[0], e.to[0]);
    const by0 = Math.min(e.from[1], e.to[1]);
    const by1 = Math.max(e.from[1], e.to[1]);
    const bz0 = Math.min(e.from[2], e.to[2]);
    const bz1 = Math.max(e.from[2], e.to[2]);

    // Pre-mirror X around 8 to cancel R3Armor3D's pose.scale(-1, 1, 1)
    const from = [
      round3(8 + px - bx1),
      round3(by0 + dy),
      round3(bz0 + dz),
    ];
    const to = [
      round3(8 + px - bx0),
      round3(by1 + dy),
      round3(bz1 + dz),
    ];

    for (let axis = 0; axis < 3; axis++) {
      if (from[axis] < -16 || to[axis] > 32) {
        throw new Error(
          `Out-of-bounds element in ${id}_${suffix} (${e.name}): axis ${axis} [${from[axis]}..${to[axis]}] outside [-16, 32]`
        );
      }
      if (from[axis] > to[axis] + EPS) {
        throw new Error(`Inverted bounds in ${id}_${suffix} (${e.name}): axis ${axis} ${from[axis]} > ${to[axis]}`);
      }
    }

    // Mirror faces: swap east <-> west and flip u1 <-> u2 on every face
    const faces = {};
    for (const [f, fd] of Object.entries(e.faces)) {
      const targetFace = f === "east" ? "west" : f === "west" ? "east" : f;
      const u1 = round3((fd.uv[0] * 16) / texW);
      const v1 = round3((fd.uv[1] * 16) / texH);
      const u2 = round3((fd.uv[2] * 16) / texW);
      const v2 = round3((fd.uv[3] * 16) / texH);
      faces[targetFace] = { uv: [u2, v1, u1, v2], texture: "#0" };
    }

    const out = { name: e.name, from, to, faces };

    // Preserve single-axis cube rotation if present, mirroring origin X and Y/Z angles
    if (e.rotation && e.rotation.some((v) => Math.abs(v) > 1e-4)) {
      const axes = ["x", "y", "z"];
      let bestAxis = 0;
      for (let i = 1; i < 3; i++) {
        if (Math.abs(e.rotation[i]) > Math.abs(e.rotation[bestAxis])) bestAxis = i;
      }
      const rawAngle = e.rotation[bestAxis];
      const mirroredAngle = bestAxis === 0 ? rawAngle : -rawAngle;
      const orig = e.origin || [px, py, pz];
      out.rotation = {
        origin: [
          round3(8 + px - orig[0]),
          round3(orig[1] + dy),
          round3(orig[2] + dz),
        ],
        axis: axes[bestAxis],
        angle: snapAngle(mirroredAngle),
      };
    }

    return out;
  });

  const partModelName = `${id}_${suffix}`;
  fs.writeFileSync(
    path.join(MODELS_ARMOR, `${partModelName}.json`),
    JSON.stringify(
      {
        credit: `Tower of Entropy - ${partModelName} (auto-split & X-mirrored for R3Armor3D from ${id}.bbmodel)`,
        texture_size: [texW, texH],
        textures: {
          "0": `towerofentropy:item/${id}_3d`,
          particle: `towerofentropy:item/${id}_3d`,
        },
        elements: mcElements,
        display: {
          fixed: { rotation: [0, 0, 0], translation: [0, 0, 0], scale: [1, 1, 1] },
        },
      },
      null,
      2
    )
  );
  exportedModels.push(partModelName);
}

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

  for (const group of bb.outliner) {
    if (typeof group === "string") continue;
    if (group.name === "reference" || group.export === false) continue;

    const cubes = group.children
      .map((uid) => elemByUuid.get(uid))
      .filter((e) => e && e.export !== false);

    if (slot === "head" && group.name === "head") {
      writePartModel(id, "head", [8, 4, 8], cubes, texW, texH);
    } else if (slot === "chest" && group.name === "body") {
      // Geometrically split torso at Y = 6.0 (upper cuirass -> joint "1", lower belt/skirt -> "pelvis")
      const { upper, lower } = splitAtY(cubes, 6.0);
      writePartModel(id, "body_upper", [8, 14, 8], upper, texW, texH);
      writePartModel(id, "body_lower", [8, 2, 8], lower, texW, texH);
    } else if (slot === "chest" && group.name === "right_arm") {
      // Geometrically split right arm at elbow Y = 8.0 (shoulder -> "3", forearm -> "103")
      const { upper, lower } = splitAtY(cubes, 8.0);
      writePartModel(id, "right_arm_upper", [3, 12, 8], upper, texW, texH);
      writePartModel(id, "right_arm_lower", [3, 8, 8], lower, texW, texH);
    } else if (slot === "chest" && group.name === "left_arm") {
      // Geometrically split left arm at elbow Y = 8.0 (shoulder -> "2", forearm -> "102")
      const { upper, lower } = splitAtY(cubes, 8.0);
      writePartModel(id, "left_arm_upper", [13, 12, 8], upper, texW, texH);
      writePartModel(id, "left_arm_lower", [13, 8, 8], lower, texW, texH);
    } else if (slot === "legs" && group.name === "waist") {
      writePartModel(id, "waist", [8, 12, 8], cubes, texW, texH);
    } else if (slot === "legs" && group.name === "right_leg") {
      // Geometrically split right leg at knee Y = 6.0 (thigh -> "5", below-knee guard -> "105")
      const { upper, lower } = splitAtY(cubes, 6.0);
      writePartModel(id, "right_leg_upper", [6.1, 12, 8], upper, texW, texH);
      writePartModel(id, "right_leg_lower", [6.1, 6, 8], lower, texW, texH);
    } else if (slot === "legs" && group.name === "left_leg") {
      // Geometrically split left leg at knee Y = 6.0 (thigh -> "4", below-knee guard -> "104")
      const { upper, lower } = splitAtY(cubes, 6.0);
      writePartModel(id, "left_leg_upper", [9.9, 12, 8], upper, texW, texH);
      writePartModel(id, "left_leg_lower", [9.9, 6, 8], lower, texW, texH);
    } else if (slot === "feet" && group.name === "right_leg") {
      writePartModel(id, "right_leg_lower", [6.1, 6, 8], cubes, texW, texH);
    } else if (slot === "feet" && group.name === "left_leg") {
      writePartModel(id, "left_leg_lower", [9.9, 6, 8], cubes, texW, texH);
    }
  }
}

console.log(`Exported ${exportedModels.length} sub-bone 3D armor models:`);
console.log(exportedModels.join("\n"));
