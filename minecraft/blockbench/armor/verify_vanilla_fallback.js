const fs = require("fs");
const path = require("path");
const zlib = require("zlib");

const ROOT = "c:\\Users\\balen\\Desktop\\towerofentropy\\minecraft";
const MODELS_ARMOR = path.join(ROOT, "src", "main", "resources", "assets", "towerofentropy", "models", "item", "armor");
const OUT_DIR = path.join(ROOT, "blockbench", "armor");

// Exact VanillaArmor3DLayer.java part pivots (in vanilla +Y-down pixels, neck=0, floor=24)
const VANILLA_PIVOTS = [
  { name: "head",     px: 0.0,  py: 24.0, vp: [0.0,  0.0,  0.0], box: [-4, -8, -4, 4, 0, 4] },
  { name: "body",     px: 0.0,  py: 24.0, vp: [0.0,  0.0,  0.0], box: [-4,  0, -2, 4, 12, 2] },
  { name: "leftArm",  px: 5.0,  py: 22.0, vp: [5.0,  2.0,  0.0], box: [-1, -2, -2, 3, 10, 2] },
  { name: "rightArm", px: -5.0, py: 22.0, vp: [-5.0, 2.0,  0.0], box: [-3, -2, -2, 1, 10, 2] },
  { name: "leftLeg",  px: 1.9,  py: 12.0, vp: [1.9,  12.0, 0.0], box: [-2,  0, -2, 2, 12, 2] },
  { name: "rightLeg", px: -1.9, py: 12.0, vp: [-1.9, 12.0, 0.0], box: [-2,  0, -2, 2, 12, 2] },
];

// Pose: right arm swung forward (as in Q drop-item / swing), left arm back slightly, walking stride
const PART_ROT_X_DEG = [0, 0, 15, -50, -18, 18];

function rotX(p, deg) {
  const r = (deg * Math.PI) / 180;
  const c = Math.cos(r), s = Math.sin(r);
  return [p[0], p[1] * c - p[2] * s, p[1] * s + p[2] * c];
}
function toWorldUp(localPt, region) {
  // Apply vanilla ModelPart rotateX then translate(vp), then convert vanilla +Y-down (floor=24) to +Y-up (floor=0)
  const r = rotX(localPt, PART_ROT_X_DEG[region]);
  const vp = VANILLA_PIVOTS[region].vp;
  return [r[0] + vp[0], 24.0 - (r[1] + vp[1]), r[2] + vp[2]];
}

const CLASS_SETS = {
  warrior: [["warrior_helmet",[170,180,195]], ["warrior_chestplate",[140,152,168]], ["warrior_leggings",[110,120,136]], ["warrior_boots",[90,96,108]]],
  archer:  [["archer_hood",[62,115,72]], ["archer_chestplate",[120,86,54]], ["archer_leggings",[78,84,90]], ["archer_boots",[92,62,38]]],
  mage:    [["mage_hat",[84,48,128]], ["mage_chestplate",[108,58,158]], ["mage_leggings",[72,42,108]], ["mage_boots",[60,36,88]]],
};

console.log("=== VANILLA FALLBACK LAYER ALIGNMENT AUDIT (3 CLASSES) ===");
for (const [cls, items] of Object.entries(CLASS_SETS)) {
  const boundsByRegion = Array.from({ length: 6 }, () => ({ min: [99,99,99], max: [-99,-99,-99], n: 0 }));
  for (const [id] of items) {
    const j = JSON.parse(fs.readFileSync(path.join(MODELS_ARMOR, `${id}.json`), "utf8"));
    for (const c of j.cubes) {
      const r = c.region;
      const { px, py } = VANILLA_PIVOTS[r];
      const x0 = c.from[0] - px, x1 = c.to[0] - px;
      const yTop = py - c.to[1], yBot = py - c.from[1];
      const z0 = c.from[2], z1 = c.to[2];
      const b = boundsByRegion[r];
      b.min[0] = Math.min(b.min[0], x0); b.max[0] = Math.max(b.max[0], x1);
      b.min[1] = Math.min(b.min[1], yTop); b.max[1] = Math.max(b.max[1], yBot);
      b.min[2] = Math.min(b.min[2], z0); b.max[2] = Math.max(b.max[2], z1);
      b.n++;
    }
  }
  for (let r = 0; r < 6; r++) {
    const b = boundsByRegion[r];
    const vb = VANILLA_PIVOTS[r].box;
    // Verify armor covers vanilla box in X and Z with positive clearance, and boots never sink below floor Y=12 (world Y=24)
    const okX = b.min[0] <= vb[0] && b.max[0] >= vb[3];
    const okZ = b.min[2] <= vb[2] && b.max[2] >= vb[5];
    const okFloor = r < 4 || b.max[1] <= 12.01;
    if (!okX || !okZ || !okFloor) {
      throw new Error(`Vanilla alignment failure in ${cls}/${VANILLA_PIVOTS[r].name}: armor=[${b.min}..${b.max}] vs vanilla=[${vb}]`);
    }
  }
  console.log(`  ${cls.padEnd(8)}: ALL 6 vanilla ModelParts aligned (rightArm X=[${boundsByRegion[3].min[0].toFixed(2)}..${boundsByRegion[3].max[0].toFixed(2)}], leftArm X=[${boundsByRegion[2].min[0].toFixed(2)}..${boundsByRegion[2].max[0].toFixed(2)}], boots floor Y=${(12 + boundsByRegion[4].max[1]).toFixed(2)}px)`);
}

// Render debug_vanilla_fallback.png (3 rows: warrior, archer, mage x 3 cols: Front, Right Side, Back)
function crc32(b){let c=0xffffffff;for(let i=0;i<b.length;i++){c^=b[i];for(let k=0;k<8;k++)c=(c>>>1)^(0xedb88320&-(c&1));}return(c^0xffffffff)>>>0;}
function chunk(t,d){const l=Buffer.alloc(4);l.writeUInt32BE(d.length,0);const tb=Buffer.from(t,"ascii");const c=Buffer.alloc(4);c.writeUInt32BE(crc32(Buffer.concat([tb,d])),0);return Buffer.concat([l,tb,d,c]);}
function writePng(fp,w,h,rgba){const ih=Buffer.alloc(13);ih.writeUInt32BE(w,0);ih.writeUInt32BE(h,4);ih[8]=8;ih[9]=6;const raw=Buffer.alloc(h*(1+w*4));for(let y=0;y<h;y++){raw[y*(1+w*4)]=0;rgba.copy(raw,y*(1+w*4)+1,y*w*4,(y+1)*w*4);}fs.writeFileSync(fp,Buffer.concat([Buffer.from([137,80,78,71,13,10,26,10]),chunk("IHDR",ih),chunk("IDAT",zlib.deflateSync(raw)),chunk("IEND",Buffer.alloc(0))]));}
function makeProj(yaw,pitch){const yr=yaw*Math.PI/180,pr=pitch*Math.PI/180,cy=Math.cos(yr),sy=Math.sin(yr),cp=Math.cos(pr),sp=Math.sin(pr);return p=>{const x1=p[0]*cy-p[2]*sy,z1=p[0]*sy+p[2]*cy;return[x1,p[1]*cp-z1*sp,p[1]*sp+z1*cp];};}

const cw = 210, ch = 250, W = cw * 3, H = ch * 3;
const rgba = Buffer.alloc(W * H * 4);
for (let i = 0; i < W * H; i++) { rgba[i*4]=26; rgba[i*4+1]=29; rgba[i*4+2]=36; rgba[i*4+3]=255; }
const zbuf = new Float32Array(W * H).fill(-1e9);

function drawTri(ox, oy, a, b, c, rgb) {
  const ux=b[0]-a[0],uy=b[1]-a[1],uz=b[2]-a[2], vx=c[0]-a[0],vy=c[1]-a[1],vz=c[2]-a[2];
  let nx=uy*vz-uz*vy, ny=uz*vx-ux*vz, nz=ux*vy-uy*vx; const nl=Math.hypot(nx,ny,nz)||1;
  const shade = 0.55 + 0.45 * Math.abs((nx/nl)*0.25 + (ny/nl)*0.55 + (nz/nl)*0.8);
  const cr=Math.min(255,Math.round(rgb[0]*shade)), cg=Math.min(255,Math.round(rgb[1]*shade)), cb=Math.min(255,Math.round(rgb[2]*shade));
  const sc=5.2, sx=p=>ox+cw*0.5+p[0]*sc, sy=p=>oy+ch*0.5-(p[1]-15)*sc;
  const ax=sx(a),ay=sy(a), bx=sx(b),by=sy(b), cx=sx(c),cy=sy(c);
  const minX=Math.max(ox,Math.floor(Math.min(ax,bx,cx))), maxX=Math.min(ox+cw-1,Math.ceil(Math.max(ax,bx,cx)));
  const minY=Math.max(oy,Math.floor(Math.min(ay,by,cy))), maxY=Math.min(oy+ch-1,Math.ceil(Math.max(ay,by,cy)));
  const area=(bx-ax)*(cy-ay)-(cx-ax)*(by-ay); if(Math.abs(area)<1e-4) return;
  const invA=1/area;
  for(let py=minY;py<=maxY;py++) for(let px=minX;px<=maxX;px++){
    const w0=((bx-px)*(cy-py)-(cx-px)*(by-py))*invA, w1=((cx-px)*(ay-py)-(ax-px)*(cy-py))*invA, w2=1-w0-w1;
    if(w0>=-1e-4&&w1>=-1e-4&&w2>=-1e-4){
      const z=w0*a[2]+w1*b[2]+w2*c[2], idx=py*W+px;
      if(z>zbuf[idx]){zbuf[idx]=z;rgba[idx*4]=cr;rgba[idx*4+1]=cg;rgba[idx*4+2]=cb;rgba[idx*4+3]=255;}
    }
  }
}

const CUBE_FACES = [[0,1,2,3],[5,4,7,6],[4,0,3,7],[1,5,6,2],[3,2,6,7],[4,5,1,0]];
function boxTris(x0, y0, z0, x1, y1, z1, region, col) {
  const c = [[x0,y0,z0],[x1,y0,z0],[x1,y1,z0],[x0,y1,z0],[x0,y0,z1],[x1,y0,z1],[x1,y1,z1],[x0,y1,z1]].map(p => toWorldUp(p, region));
  const out = [];
  for (const [i0,i1,i2,i3] of CUBE_FACES) {
    out.push({a:c[i0],b:c[i1],c:c[i2],col},{a:c[i0],b:c[i2],c:c[i3],col});
  }
  return out;
}

const views = [makeProj(180, 5), makeProj(90, 5), makeProj(0, 5)];
["warrior", "archer", "mage"].forEach((cls, row) => {
  const tris = [];
  // Draw vanilla Steve ModelPart boxes
  VANILLA_PIVOTS.forEach((vp, r) => {
    const [x0,y0,z0,x1,y1,z1] = vp.box;
    tris.push(...boxTris(x0,y0,z0,x1,y1,z1, r, r===0||r===2||r===3 ? [222,180,145] : [120,140,165]));
  });
  // Draw VanillaArmor3DLayer geometry
  for (const [id, col] of CLASS_SETS[cls]) {
    const j = JSON.parse(fs.readFileSync(path.join(MODELS_ARMOR, `${id}.json`), "utf8"));
    for (const c of j.cubes) {
      const { px, py } = VANILLA_PIVOTS[c.region];
      tris.push(...boxTris(c.from[0]-px, py-c.to[1], c.from[2], c.to[0]-px, py-c.from[1], c.to[2], c.region, col));
    }
  }
  views.forEach((proj, colIdx) => {
    for (const t of tris) drawTri(colIdx * cw, row * ch, proj(t.a), proj(t.b), proj(t.c), t.col);
  });
});

for (let i = 1; i < 3; i++) {
  for (let y = 0; y < H; y++) { const k=(y*W+i*cw)*4; rgba[k]=70;rgba[k+1]=76;rgba[k+2]=90; }
  for (let x = 0; x < W; x++) { const k=(i*ch*W+x)*4; rgba[k]=70;rgba[k+1]=76;rgba[k+2]=90; }
}
const outPath = path.join(OUT_DIR, "debug_vanilla_fallback.png");
writePng(outPath, W, H, rgba);
console.log("Wrote vanilla fallback preview:", outPath);
console.log("ALL VANILLA FALLBACK ALIGNMENT CHECKS PASSED!");
