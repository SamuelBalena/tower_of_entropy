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

// Clean old armor models before regenerating
if (fs.existsSync(MODELS_ARMOR)) {
  for (const f of fs.readdirSync(MODELS_ARMOR)) {
    if (f.endsWith(".json")) fs.unlinkSync(path.join(MODELS_ARMOR, f));
  }
}
fs.mkdirSync(MODELS_ARMOR, { recursive: true });

const round3 = (v) => Math.round(v * 1000) / 1000;

// Region IDs matching R3Armor3D.java:
// 0 = head, 1 = body/waist, 2 = left_arm, 3 = right_arm, 4 = left_leg, 5 = right_leg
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
 * Radial clearance outside the GLB 2nd-layer skin shell (in glTF px, 16px = 1 block):
 * - head (0):       X/Z in [-4.50..4.50], Y in [23.50..32.50] -> outer wall >= 4.62, crown >= 32.62
 * - body (1):       X in [-4.25..4.25], Z in [-2.25..2.25]    -> outer X >= 4.40, Z >= 2.40
 * - arms (2/3):     center X = +/-6.0, half = 2.25            -> outer |x-cx| >= 2.40, |z| >= 2.40
 * - legs/feet(4/5): center X = +/-1.9, half = 2.25            -> outer |x-cx| >= 2.40, |z| >= 2.40, boot y0 >= 0.0
 *
 * Thick relief plates (pauldrons, breastplates, brims, boot toes) that already exceed these shells
 * are left 100% untouched. Inner faces facing the body are untouched.
 */
function applyRadialClearance(region, from, to, isBoot) {
  let [x0, y0, z0] = from;
  let [x1, y1, z1] = to;

  if (region === 0) {
    if (x0 < -3.95 && x0 > -4.62) x0 = -4.62;
    if (x1 > 3.95 && x1 < 4.62) x1 = 4.62;
    if (z0 < -3.95 && z0 > -4.62) z0 = -4.62;
    if (z1 > 3.95 && z1 < 4.62) z1 = 4.62;
    if (y1 > 31.95 && y1 < 32.62) y1 = 32.62;
  } else if (region === 1) {
    if (x0 < -3.95 && x0 > -4.40) x0 = -4.40;
    if (x1 > 3.95 && x1 < 4.40) x1 = 4.40;
    if (z0 < -1.95 && z0 > -2.40) z0 = -2.40;
    if (z1 > 1.95 && z1 < 2.40) z1 = 2.40;
  } else if (region === 2 || region === 3) {
    const cx = region === 2 ? 6.0 : -6.0;
    if (x0 < cx - 1.95 && x0 > cx - 2.40) x0 = cx - 2.40;
    if (x1 > cx + 1.95 && x1 < cx + 2.40) x1 = cx + 2.40;
    if (z0 < -1.95 && z0 > -2.40) z0 = -2.40;
    if (z1 > 1.95 && z1 < 2.40) z1 = 2.40;
  } else if (region === 4 || region === 5) {
    const cx = region === 4 ? 1.9 : -1.9;
    if (x0 < cx - 1.95 && x0 > cx - 2.40) x0 = cx - 2.40;
    if (x1 > cx + 1.95 && x1 < cx + 2.40) x1 = cx + 2.40;
    if (z0 < -1.95 && z0 > -2.40) z0 = -2.40;
    if (z1 > 1.95 && z1 < 2.40) z1 = 2.40;
    if (isBoot && y0 < 0.0) y0 = 0.0;
    if (isBoot && y1 > 4.90 && y1 < 5.08) y1 = 5.08; // Seamless overlap with leggings at Y=5.0
    if (!isBoot && y1 > 10.50 && y1 < 12.05) y1 = 12.05; // Cover upper hip crease under coat/tassets
  }

  return {
    from: [round3(x0), round3(y0), round3(z0)],
    to: [round3(x1), round3(y1), round3(z1)],
  };
}

/**
 * Synthesizes missing flank panels that were absent from the static .bbmodel files:
 * 1. Chestplate torso sides (X = +/-4.0..4.40, Y = 13.6..23.5, Z = -2.40..+2.40)
 * 2. Chestplate inner arm sleeves (covering inner elbow/armpit X = +/-3.62..4.02, Z = -2.40..+2.40)
 * 3. Leggings inner leg panels (covering inner thigh/knee around X = +/-0.02..0.38, Y = 5.0..10.6)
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
      // Left & right torso flanks (Y=13.6..24.38) + torso top shoulder caps (Y=23.45..24.38)
      out.push({ region: 1, name: "tunic_side_r", from: [-4.40, 13.6, -2.40], to: [-4.00, 24.38, 2.40], faces: makeSolidFaces(tunicUv) });
      out.push({ region: 1, name: "tunic_side_l", from: [4.00, 13.6, -2.40], to: [4.40, 24.38, 2.40], faces: makeSolidFaces(tunicUv) });
      out.push({ region: 1, name: "torso_top_r", from: [-4.40, 23.45, -2.40], to: [-1.75, 24.38, 2.40], faces: makeSolidFaces(tunicUv) });
      out.push({ region: 1, name: "torso_top_l", from: [1.75, 23.45, -2.40], to: [4.40, 24.38, 2.40], faces: makeSolidFaces(tunicUv) });
      // Full-height inner sleeves + inner-shoulder front/back/top caps (covering GLB arm outer layer X=+/-3.75..8.25, Y<=24.25)
      out.push({ region: 3, name: "sleeve_r_in", from: [-4.02, 14.4, -2.40], to: [-3.60, 24.38, 2.40], faces: makeSolidFaces(sleeveUv) });
      out.push({ region: 2, name: "sleeve_l_in", from: [3.60, 14.4, -2.40], to: [4.02, 24.38, 2.40], faces: makeSolidFaces(sleeveUv) });
      out.push({ region: 3, name: "shoulder_r_cap_in", from: [-8.40, 24.00, -2.40], to: [-3.60, 24.42, 2.40], faces: makeSolidFaces(tunicUv) });
      out.push({ region: 2, name: "shoulder_l_cap_in", from: [3.60, 24.00, -2.40], to: [8.40, 24.42, 2.40], faces: makeSolidFaces(tunicUv) });
      out.push({ region: 3, name: "shoulder_r_in_front", from: [-4.40, 20.50, -2.40], to: [-3.60, 24.38, -2.02], faces: makeSolidFaces(tunicUv) });
      out.push({ region: 3, name: "shoulder_r_in_back", from: [-4.40, 20.50, 2.02], to: [-3.60, 24.38, 2.40], faces: makeSolidFaces(tunicUv) });
      out.push({ region: 2, name: "shoulder_l_in_front", from: [3.60, 20.50, -2.40], to: [4.40, 24.38, -2.02], faces: makeSolidFaces(tunicUv) });
      out.push({ region: 2, name: "shoulder_l_in_back", from: [3.60, 20.50, 2.02], to: [4.40, 24.38, 2.40], faces: makeSolidFaces(tunicUv) });
    } else if (cls === "archer") {
      const vestUv = norm([0.5, 16.5, 7.5, 23.5]);
      const leatherUv = norm([0.5, 0.5, 7.5, 7.5]);
      // Left & right torso flanks + torso top shoulder caps
      out.push({ region: 1, name: "vest_side_r", from: [-4.40, 13.6, -2.40], to: [-4.00, 24.38, 2.40], faces: makeSolidFaces(vestUv) });
      out.push({ region: 1, name: "vest_side_l", from: [4.00, 13.6, -2.40], to: [4.40, 24.38, 2.40], faces: makeSolidFaces(vestUv) });
      out.push({ region: 1, name: "torso_top_r", from: [-4.40, 23.45, -2.40], to: [-1.75, 24.38, 2.40], faces: makeSolidFaces(vestUv) });
      out.push({ region: 1, name: "torso_top_l", from: [1.75, 23.45, -2.40], to: [4.40, 24.38, 2.40], faces: makeSolidFaces(vestUv) });
      // Close the missing Y=20.95..22.40 front/back shoulder band under the tiered leather pauldrons + full inner sleeves + top caps
      out.push({ region: 3, name: "sleeve_r_in", from: [-4.02, 14.4, -2.40], to: [-3.60, 24.38, 2.40], faces: makeSolidFaces(sleeveUv) });
      out.push({ region: 2, name: "sleeve_l_in", from: [3.60, 14.4, -2.40], to: [4.02, 24.38, 2.40], faces: makeSolidFaces(sleeveUv) });
      out.push({ region: 3, name: "shoulder_r_mid_front", from: [-8.40, 20.95, -2.40], to: [-3.60, 22.40, -2.02], faces: makeSolidFaces(sleeveUv) });
      out.push({ region: 3, name: "shoulder_r_mid_back", from: [-8.40, 20.95, 2.02], to: [-3.60, 22.40, 2.40], faces: makeSolidFaces(sleeveUv) });
      out.push({ region: 2, name: "shoulder_l_mid_front", from: [3.60, 20.95, -2.40], to: [8.40, 22.40, -2.02], faces: makeSolidFaces(sleeveUv) });
      out.push({ region: 2, name: "shoulder_l_mid_back", from: [3.60, 20.95, 2.02], to: [8.40, 22.40, 2.40], faces: makeSolidFaces(sleeveUv) });
      out.push({ region: 3, name: "shoulder_r_cap_in", from: [-8.40, 24.00, -2.40], to: [-3.60, 24.42, 2.40], faces: makeSolidFaces(leatherUv) });
      out.push({ region: 2, name: "shoulder_l_cap_in", from: [3.60, 24.00, -2.40], to: [8.40, 24.42, 2.40], faces: makeSolidFaces(leatherUv) });
      out.push({ region: 3, name: "shoulder_r_in_front", from: [-4.40, 22.30, -2.40], to: [-3.60, 24.38, -2.02], faces: makeSolidFaces(leatherUv) });
      out.push({ region: 3, name: "shoulder_r_in_back", from: [-4.40, 22.30, 2.02], to: [-3.60, 24.38, 2.40], faces: makeSolidFaces(leatherUv) });
      out.push({ region: 2, name: "shoulder_l_in_front", from: [3.60, 22.30, -2.40], to: [4.40, 24.38, -2.02], faces: makeSolidFaces(leatherUv) });
      out.push({ region: 2, name: "shoulder_l_in_back", from: [3.60, 22.30, 2.02], to: [4.40, 24.38, 2.40], faces: makeSolidFaces(leatherUv) });
    } else if (cls === "warrior") {
      const plateUv = norm([0.5, 0.5, 7.5, 7.5]);
      const mailUv = norm([16.5, 16.5, 23.5, 23.5]);
      // Upper steel rib flanks + torso top shoulder caps + lower mail waist flanks
      out.push({ region: 1, name: "chest_side_r", from: [-4.40, 18.0, -2.40], to: [-4.00, 24.38, 2.40], faces: makeSolidFaces(plateUv) });
      out.push({ region: 1, name: "chest_side_l", from: [4.00, 18.0, -2.40], to: [4.40, 24.38, 2.40], faces: makeSolidFaces(plateUv) });
      out.push({ region: 1, name: "torso_top_r", from: [-4.40, 23.45, -2.40], to: [-1.75, 24.38, 2.40], faces: makeSolidFaces(plateUv) });
      out.push({ region: 1, name: "torso_top_l", from: [1.75, 23.45, -2.40], to: [4.40, 24.38, 2.40], faces: makeSolidFaces(plateUv) });
      out.push({ region: 1, name: "waist_mail_side_r", from: [-4.40, 13.6, -2.40], to: [-4.00, 18.0, 2.40], faces: makeSolidFaces(mailUv) });
      out.push({ region: 1, name: "waist_mail_side_l", from: [4.00, 13.6, -2.40], to: [4.40, 18.0, 2.40], faces: makeSolidFaces(mailUv) });
      // Full-height inner sleeves + inner-shoulder front/back/top caps
      out.push({ region: 3, name: "sleeve_r_in", from: [-4.02, 14.4, -2.40], to: [-3.60, 24.38, 2.40], faces: makeSolidFaces(sleeveUv) });
      out.push({ region: 2, name: "sleeve_l_in", from: [3.60, 14.4, -2.40], to: [4.02, 24.38, 2.40], faces: makeSolidFaces(sleeveUv) });
      out.push({ region: 3, name: "shoulder_r_cap_in", from: [-8.40, 24.00, -2.40], to: [-3.60, 24.42, 2.40], faces: makeSolidFaces(plateUv) });
      out.push({ region: 2, name: "shoulder_l_cap_in", from: [3.60, 24.00, -2.40], to: [8.40, 24.42, 2.40], faces: makeSolidFaces(plateUv) });
      out.push({ region: 3, name: "shoulder_r_in_front", from: [-4.40, 21.10, -2.40], to: [-3.60, 24.38, -2.02], faces: makeSolidFaces(plateUv) });
      out.push({ region: 3, name: "shoulder_r_in_back", from: [-4.40, 21.10, 2.02], to: [-3.60, 24.38, 2.40], faces: makeSolidFaces(plateUv) });
      out.push({ region: 2, name: "shoulder_l_in_front", from: [3.60, 21.10, -2.40], to: [4.40, 24.38, -2.02], faces: makeSolidFaces(plateUv) });
      out.push({ region: 2, name: "shoulder_l_in_back", from: [3.60, 21.10, 2.02], to: [4.40, 24.38, 2.40], faces: makeSolidFaces(plateUv) });
    }
  } else if (slot === "legs") {
    const legUv = norm([16.5, 16.5, 23.5, 23.5]);
    // Full inner-leg cover matching GLB 2nd-layer leg inner bound (+/-2.25 around +/-1.9 -> +/-0.35)
    out.push({ region: 5, name: "leg_r_in", from: [0.00, 5.0, -2.40], to: [0.40, 12.05, 2.40], faces: makeSolidFaces(legUv) });
    out.push({ region: 4, name: "leg_l_in", from: [-0.40, 5.0, -2.40], to: [0.00, 12.05, 2.40], faces: makeSolidFaces(legUv) });
  } else if (slot === "feet") {
    const bootUv = norm([16.5, 16.5, 23.5, 23.5]);
    out.push({ region: 5, name: "boot_r_in", from: [0.00, 0.0, -2.40], to: [0.40, 5.08, 2.40], faces: makeSolidFaces(bootUv) });
    out.push({ region: 4, name: "boot_l_in", from: [-0.40, 0.0, -2.40], to: [0.00, 5.08, 2.40], faces: makeSolidFaces(bootUv) });
  }

  return out;
}

const exported = [];

for (const [cls, id, slot] of PIECES) {
  // Keep inventory item parent pointing to the untouched *_3d_proto.json
  fs.writeFileSync(
    path.join(MODELS_ITEM, `${id}.json`),
    JSON.stringify({ parent: `towerofentropy:item/${id}_3d_proto` }, null, 2)
  );

  const bbPath = path.join(BB_ARMOR, cls, `${id}.bbmodel`);
  const bb = JSON.parse(fs.readFileSync(bbPath, "utf8"));
  const elemByUuid = new Map(bb.elements.map((e) => [e.uuid, e]));
  const texW = bb.resolution.width;
  const texH = bb.resolution.height;

  // Offset from Blockbench coordinates to glTF rest pixel space (16px = 1 block, floor Y=0, center X=0, Z=0)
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

  // Append synthetic torso flanks, inner sleeves, and inner leg panels
  cubes.push(...syntheticFlankCubes(cls, slot, texW, texH));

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

console.log(`Exported ${exported.length} skinned 3D armor meshes:`);
console.log(exported.join("\n"));
