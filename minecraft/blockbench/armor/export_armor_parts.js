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
// 1 (upper torso): (8, 24, 8), R=RotX(180)
// 0 (head): (8, 24, 8), R=RotX(180)
// 2 (left upper arm): (13, 22, 8), R=RotX(180)  -> 102 (left forearm): (13, 18, 8)
// 3 (right upper arm): (3, 22, 8), R=RotX(180)  -> 103 (right forearm): (3, 18, 8)
// 4 (left upper leg): (9.9, 12, 8), R=RotX(180) -> 104 (left shin): (9.9, 6, 8)
// 5 (right upper leg): (6.1, 12, 8), R=RotX(180)-> 105 (right shin): (6.1, 6, 8)

const exportedModels = [];

function writePartModel(id, suffix, pivot, elements, texW, texH) {
  if (elements.length === 0) return;
  const [px, py, pz] = pivot;
  const dx = 8 - px;
  const dy = 8 - py;
  const dz = 8 - pz;

  const mcElements = elements.map((e) => {
    const from = [
      Math.round((e.from[0] + dx) * 1000) / 1000,
      Math.round((e.from[1] + dy) * 1000) / 1000,
      Math.round((e.from[2] + dz) * 1000) / 1000,
    ];
    const to = [
      Math.round((e.to[0] + dx) * 1000) / 1000,
      Math.round((e.to[1] + dy) * 1000) / 1000,
      Math.round((e.to[2] + dz) * 1000) / 1000,
    ];
    const faces = {};
    for (const [f, fd] of Object.entries(e.faces)) {
      const uv = [
        Math.round((fd.uv[0] * 16 / texW) * 1000) / 1000,
        Math.round((fd.uv[1] * 16 / texH) * 1000) / 1000,
        Math.round((fd.uv[2] * 16 / texW) * 1000) / 1000,
        Math.round((fd.uv[3] * 16 / texH) * 1000) / 1000,
      ];
      faces[f] = { uv, texture: "#0" };
    }
    return { name: e.name, from, to, faces };
  });

  const partModelName = `${id}_${suffix}`;
  fs.writeFileSync(
    path.join(MODELS_ARMOR, `${partModelName}.json`),
    JSON.stringify(
      {
        credit: `Tower of Entropy - ${partModelName} (auto-split from ${id}.bbmodel)`,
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
  fs.writeFileSync(path.join(MODELS_ITEM, `${id}.json`), JSON.stringify({ parent: `towerofentropy:item/${id}_3d_proto` }, null, 2));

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
      // Split torso at Y = 6.0 (between upper cuirass/collar/mantle and lower belt/coat tails)
      const upper = cubes.filter((e) => (e.from[1] + e.to[1]) * 0.5 >= 6.0);
      const lower = cubes.filter((e) => (e.from[1] + e.to[1]) * 0.5 < 6.0);
      writePartModel(id, "body_upper", [8, 14, 8], upper, texW, texH);
      writePartModel(id, "body_lower", [8, 2, 8], lower, texW, texH);
    } else if (slot === "chest" && group.name === "right_arm") {
      // Split right arm at elbow Y = 8.0 (shoulder pivot [3,12,8], elbow pivot [3,8,8])
      const upper = cubes.filter((e) => (e.from[1] + e.to[1]) * 0.5 >= 8.0);
      const lower = cubes.filter((e) => (e.from[1] + e.to[1]) * 0.5 < 8.0);
      writePartModel(id, "right_arm_upper", [3, 12, 8], upper, texW, texH);
      writePartModel(id, "right_arm_lower", [3, 8, 8], lower, texW, texH);
    } else if (slot === "chest" && group.name === "left_arm") {
      // Split left arm at elbow Y = 8.0 (shoulder pivot [13,12,8], elbow pivot [13,8,8])
      const upper = cubes.filter((e) => (e.from[1] + e.to[1]) * 0.5 >= 8.0);
      const lower = cubes.filter((e) => (e.from[1] + e.to[1]) * 0.5 < 8.0);
      writePartModel(id, "left_arm_upper", [13, 12, 8], upper, texW, texH);
      writePartModel(id, "left_arm_lower", [13, 8, 8], lower, texW, texH);
    } else if (slot === "legs" && group.name === "waist") {
      writePartModel(id, "waist", [8, 12, 8], cubes, texW, texH);
    } else if (slot === "legs" && group.name === "right_leg") {
      writePartModel(id, "right_leg_upper", [6.1, 12, 8], cubes, texW, texH);
    } else if (slot === "legs" && group.name === "left_leg") {
      writePartModel(id, "left_leg_upper", [9.9, 12, 8], cubes, texW, texH);
    } else if (slot === "feet" && group.name === "right_leg") {
      writePartModel(id, "right_leg_lower", [6.1, 6, 8], cubes, texW, texH);
    } else if (slot === "feet" && group.name === "left_leg") {
      writePartModel(id, "left_leg_lower", [9.9, 6, 8], cubes, texW, texH);
    }
  }
}

console.log(`Exported ${exportedModels.length} sub-bone 3D armor models:`);
console.log(exportedModels.join("\n"));
