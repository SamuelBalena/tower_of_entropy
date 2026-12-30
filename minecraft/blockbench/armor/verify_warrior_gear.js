const fs = require("fs");
const path = require("path");
const zlib = require("zlib");

const ROOT = "c:\\Users\\balen\\Desktop\\towerofentropy\\minecraft";
const MODELS_ARMOR = path.join(ROOT, "src", "main", "resources", "assets", "towerofentropy", "models", "item", "armor");
const MODELS_ITEM = path.join(ROOT, "src", "main", "resources", "assets", "towerofentropy", "models", "item");
const TEX_ITEM = path.join(ROOT, "src", "main", "resources", "assets", "towerofentropy", "textures", "item");
const GLB_PATH = path.join(ROOT, "animation_pipeline", "converted", "wall-prototypes", "resources", "assets", "towerofentropy", "models", "gltf", "steve_a3_wall_prototypes.glb");
const OUT_DIR = path.join(ROOT, "blockbench", "armor");

// 1. Verify Warrior PNGs: alpha=255 everywhere and BR quadrant smooth matte black (avgNeighborDiff < 5.0)
function decodePng(buf) {
  let i = 8, w = 0, h = 0, idats = [];
  while (i < buf.length) {
    const len = buf.readUInt32BE(i), t = buf.slice(i+4,i+8).toString("ascii"), d = buf.slice(i+8,i+8+len);
    if (t === "IHDR") { w = d.readUInt32BE(0); h = d.readUInt32BE(4); }
    else if (t === "IDAT") idats.push(d);
    i += 12 + len;
  }
  const raw = zlib.inflateSync(Buffer.concat(idats));
  const stride = w * 4, rgba = Buffer.alloc(h * stride);
  for (let y = 0; y < h; y++) {
    const f = raw[y * (1 + stride)];
    for (let x = 0; x < stride; x++) {
      const v = raw[y * (1 + stride) + 1 + x];
      const a = x >= 4 ? rgba[y * stride + x - 4] : 0;
      const b = y > 0 ? rgba[(y - 1) * stride + x] : 0;
      const c = (x >= 4 && y > 0) ? rgba[(y - 1) * stride + x - 4] : 0;
      let val = v;
      if (f === 1) val = (v + a) & 255;
      else if (f === 2) val = (v + b) & 255;
      else if (f === 3) val = (v + ((a + b) >> 1)) & 255;
      else if (f === 4) { const pa=Math.abs(b-c), pb=Math.abs(a-c), pc=Math.abs(a+b-2*c); val=(v+(pa<=pb&&pa<=pc?a:pb<=pc?b:c))&255; }
      rgba[y * stride + x] = val;
    }
  }
  return { w, h, rgba };
}

console.log("=== 1. WARRIOR TEXTURE MATTE-CLOTH CHECK ===");
for (const piece of ["warrior_helmet", "warrior_chestplate", "warrior_leggings", "warrior_boots"]) {
  const { w, h, rgba } = decodePng(fs.readFileSync(path.join(TEX_ITEM, `${piece}_3d.png`)));
  let minA = 255, diffSum = 0, cnt = 0;
  for (let k = 3; k < rgba.length; k += 4) if (rgba[k] < minA) minA = rgba[k];
  for (let y = 16; y < 32; y++) {
    for (let x = 16; x < 31; x++) {
      const k1 = (y * w + x) * 4, k2 = (y * w + x + 1) * 4;
      diffSum += Math.abs(rgba[k1]-rgba[k2]) + Math.abs(rgba[k1+1]-rgba[k2+1]) + Math.abs(rgba[k1+2]-rgba[k2+2]);
      cnt++;
    }
  }
  const avgDiff = diffSum / cnt;
  console.log(`  ${piece}_3d.png: minAlpha=${minA}, BR_avgNeighborDiff=${avgDiff.toFixed(2)}`);
  if (minA < 255 || avgDiff > 5.0) throw new Error(`Texture check failed for ${piece}`);
}

// 2. Verify 0 coplanar overlapping face pairs across ALL 12 exported armor JSONs
console.log("\n=== 2. COPLANAR FACE OVERLAP CHECK (ALL 12 ARMOR JSONS) ===");
function overlap1D(a0, a1, b0, b1) { return Math.min(a1, b1) - Math.max(a0, b0) > 0.015; }
const armorFiles = fs.readdirSync(MODELS_ARMOR).filter((f) => f.endsWith(".json"));
let totalCoplanar = 0;
for (const f of armorFiles) {
  const j = JSON.parse(fs.readFileSync(path.join(MODELS_ARMOR, f), "utf8"));
  let pairs = 0;
  const cubes = j.cubes;
  for (let i = 0; i < cubes.length; i++) {
    for (let k = i + 1; k < cubes.length; k++) {
      const a = cubes[i], b = cubes[k];
      if (a.region !== b.region) continue;
      const checks = [
        ["west",  a.from[0], b.from[0], overlap1D(a.from[1],a.to[1],b.from[1],b.to[1]) && overlap1D(a.from[2],a.to[2],b.from[2],b.to[2])],
        ["east",  a.to[0],   b.to[0],   overlap1D(a.from[1],a.to[1],b.from[1],b.to[1]) && overlap1D(a.from[2],a.to[2],b.from[2],b.to[2])],
        ["down",  a.from[1], b.from[1], overlap1D(a.from[0],a.to[0],b.from[0],b.to[0]) && overlap1D(a.from[2],a.to[2],b.from[2],b.to[2])],
        ["up",    a.to[1],   b.to[1],   overlap1D(a.from[0],a.to[0],b.from[0],b.to[0]) && overlap1D(a.from[2],a.to[2],b.from[2],b.to[2])],
        ["north", a.from[2], b.from[2], overlap1D(a.from[0],a.to[0],b.from[0],b.to[0]) && overlap1D(a.from[1],a.to[1],b.from[1],b.to[1])],
        ["south", a.to[2],   b.to[2],   overlap1D(a.from[0],a.to[0],b.from[0],b.to[0]) && overlap1D(a.from[1],a.to[1],b.from[1],b.to[1])],
      ];
      for (const [fn, v1, v2, ov] of checks) {
        if (ov && a.faces[fn] && b.faces[fn] && Math.abs(v1 - v2) < 0.018) pairs++;
      }
    }
  }
  totalCoplanar += pairs;
  console.log(`  ${f.padEnd(26)}: coplanarOverlaps=${pairs}`);
}
if (totalCoplanar > 0) throw new Error(`Found ${totalCoplanar} coplanar overlapping face pairs!`);

// 3. Stowed sword + shield placement & clearance check + debug_warrior_gear.png render
function mat4Mul(a, b) {
  const o = new Array(16).fill(0);
  for (let c = 0; c < 4; c++) for (let r = 0; r < 4; r++)
    o[c*4+r] = a[r]*b[c*4] + a[4+r]*b[c*4+1] + a[8+r]*b[c*4+2] + a[12+r]*b[c*4+3];
  return o;
}
function mat4Translate(x, y, z) { return [1,0,0,0, 0,1,0,0, 0,0,1,0, x,y,z,1]; }
function mat4Scale(x, y, z) { return [x,0,0,0, 0,y,0,0, 0,0,z,0, 0,0,0,1]; }
function mat4RotX(deg) { const r=deg*Math.PI/180,c=Math.cos(r),s=Math.sin(r); return [1,0,0,0, 0,c,s,0, 0,-s,c,0, 0,0,0,1]; }
function mat4RotY(deg) { const r=deg*Math.PI/180,c=Math.cos(r),s=Math.sin(r); return [c,0,-s,0, 0,1,0,0, s,0,c,0, 0,0,0,1]; }
function mat4RotZ(deg) { const r=deg*Math.PI/180,c=Math.cos(r),s=Math.sin(r); return [c,s,0,0, -s,c,0,0, 0,0,1,0, 0,0,0,1]; }
function mat4FromTRS(t, q, s) {
  const [x,y,z,w] = q;
  const x2=x+x,y2=y+y,z2=z+z, xx=x*x2,xy=x*y2,xz=x*z2, yy=y*y2,yz=y*z2,zz=z*z2, wx=w*x2,wy=w*y2,wz=w*z2;
  return [(1-(yy+zz))*s[0],(xy+wz)*s[0],(xz-wy)*s[0],0, (xy-wz)*s[1],(1-(xx+zz))*s[1],(yz+wx)*s[1],0, (xz+wy)*s[2],(yz-wx)*s[2],(1-(xx+yy))*s[2],0, t[0],t[1],t[2],1];
}
function xform(m, p) { return [m[0]*p[0]+m[4]*p[1]+m[8]*p[2]+m[12], m[1]*p[0]+m[5]*p[1]+m[9]*p[2]+m[13], m[2]*p[0]+m[6]*p[1]+m[10]*p[2]+m[14]]; }
function slerp(a, b, t) {
  let [ax,ay,az,aw]=a, [bx,by,bz,bw]=b, dot=ax*bx+ay*by+az*bz+aw*bw;
  if (dot<0){dot=-dot;bx=-bx;by=-by;bz=-bz;bw=-bw;}
  if (dot>0.9995){const r=[ax+t*(bx-ax),ay+t*(by-ay),az+t*(bz-az),aw+t*(bw-aw)];const l=Math.hypot(...r)||1;return r.map(v=>v/l);}
  const th0=Math.acos(Math.min(1,Math.max(-1,dot))), th=th0*t, s0=Math.cos(th)-dot*Math.sin(th)/Math.sin(th0), s1=Math.sin(th)/Math.sin(th0);
  return [s0*ax+s1*bx,s0*ay+s1*by,s0*az+s1*bz,s0*aw+s1*bw];
}

const gbuf = fs.readFileSync(GLB_PATH);
const jlen = gbuf.readUInt32LE(12);
const gltf = JSON.parse(gbuf.slice(20, 20 + jlen).toString("utf8"));
const gbin = gbuf.slice(20 + jlen + 8);
function readAcc(idx) {
  const acc=gltf.accessors[idx], bv=gltf.bufferViews[acc.bufferView], off=(bv.byteOffset||0)+(acc.byteOffset||0);
  const comps={SCALAR:1,VEC2:2,VEC3:3,VEC4:4,MAT4:16}[acc.type], bpc=acc.componentType===5126?4:acc.componentType===5123?2:1, stride=bv.byteStride||comps*bpc;
  const out=[];
  for (let i=0;i<acc.count;i++){
    const b=off+i*stride;
    if(comps===1) out.push(acc.componentType===5126?gbin.readFloatLE(b):acc.componentType===5123?gbin.readUInt16LE(b):gbin.readUInt8(b));
    else { const r=[]; for(let c=0;c<comps;c++) r.push(acc.componentType===5126?gbin.readFloatLE(b+c*4):acc.componentType===5123?gbin.readUInt16LE(b+c*2):gbin.readUInt8(b+c)); out.push(r); }
  }
  return out;
}
const parent = new Array(gltf.nodes.length).fill(-1);
gltf.nodes.forEach((n,i)=>{ if(n.children) for(const c of n.children) parent[c]=i; });
const skin = gltf.skins[0], ibms = readAcc(skin.inverseBindMatrices);
const nodeIdxByName = (name) => gltf.nodes.findIndex((n) => n.name === name);
function evalPose(animName, phase) {
  const anim = gltf.animations.find((a) => a.name === animName);
  const lt = gltf.nodes.map((n)=>n.translation?[...n.translation]:[0,0,0]);
  const lr = gltf.nodes.map((n)=>n.rotation?[...n.rotation]:[0,0,0,1]);
  const ls = gltf.nodes.map((n)=>n.scale?[...n.scale]:[1,1,1]);
  let maxT = 0;
  const sc = anim.samplers.map((s)=>{ const times=readAcc(s.input), vals=readAcc(s.output); if(times.length) maxT=Math.max(maxT,times[times.length-1]); return {times,vals}; });
  const tEval = maxT * phase;
  for (const ch of anim.channels) {
    const ni = ch.target.node; if (ni === undefined) continue;
    const {times, vals} = sc[ch.sampler]; if (!times.length) continue;
    let i = 0; while (i+1<times.length && times[i+1]<=tEval) i++;
    const j = Math.min(times.length-1, i+1), frac = j===i ? 0 : (tEval-times[i])/Math.max(1e-6,times[j]-times[i]);
    if (ch.target.path==="translation") lt[ni]=[0,1,2].map(k=>vals[i][k]+frac*(vals[j][k]-vals[i][k]));
    else if (ch.target.path==="scale") ls[ni]=[0,1,2].map(k=>vals[i][k]+frac*(vals[j][k]-vals[i][k]));
    else if (ch.target.path==="rotation") lr[ni]=slerp(vals[i],vals[j],frac);
  }
  const gl = new Array(gltf.nodes.length);
  function cg(idx){ if(gl[idx]) return gl[idx]; const loc=mat4FromTRS(lt[idx],lr[idx],ls[idx]); gl[idx]=parent[idx]>=0?mat4Mul(cg(parent[idx]),loc):loc; return gl[idx]; }
  for (let i=0;i<gltf.nodes.length;i++) cg(i);
  return gl;
}

// Compute stowed sword matrix matching PlayerRendererR3.sheathed() + iron_sword_3d_proto display.fixed
const swordModel = JSON.parse(fs.readFileSync(path.join(MODELS_ITEM, "iron_sword_3d_proto.json"), "utf8"));
const shieldModel = JSON.parse(fs.readFileSync(path.join(MODELS_ITEM, "shield_3d_proto.json"), "utf8"));

function itemTransform(disp) {
  let m = [1,0,0,0, 0,1,0,0, 0,0,1,0, 0,0,0,1];
  if (disp?.translation) m = mat4Mul(m, mat4Translate(disp.translation[0]/16, disp.translation[1]/16, disp.translation[2]/16));
  if (disp?.rotation) {
    m = mat4Mul(m, mat4RotX(disp.rotation[0]));
    m = mat4Mul(m, mat4RotY(disp.rotation[1]));
    m = mat4Mul(m, mat4RotZ(disp.rotation[2]));
  }
  if (disp?.scale) m = mat4Mul(m, mat4Scale(disp.scale[0], disp.scale[1], disp.scale[2]));
  return m;
}

function modelTris(model, worldMat, col) {
  const CUBE_FACES = [[0,1,2,3],[5,4,7,6],[4,0,3,7],[1,5,6,2],[3,2,6,7],[4,5,1,0]];
  const tris = [];
  for (const el of model.elements) {
    const [x0,y0,z0] = el.from.map(v=>(v-8)/16);
    const [x1,y1,z1] = el.to.map(v=>(v-8)/16);
    const c = [[x0,y0,z0],[x1,y0,z0],[x1,y1,z0],[x0,y1,z0],[x0,y0,z1],[x1,y0,z1],[x1,y1,z1],[x0,y1,z1]]
      .map(p => xform(worldMat, p).map(v => v * 16));
    for (const [i0,i1,i2,i3] of CUBE_FACES) {
      tris.push({a:c[i0],b:c[i1],c:c[i2],col},{a:c[i0],b:c[i2],c:c[i3],col});
    }
  }
  return tris;
}

console.log("\n=== 3. STOWED SWORD & SHIELD CLEARANCE AUDIT (WARRIOR) ===");
const swordDisp = itemTransform(swordModel.display.fixed);
const shieldDisp = itemTransform(shieldModel.display.thirdperson_lefthand);

for (const [pName, anim, phase] of [["idle","UAL_idle",0.25],["walk","UAL_walk",0.25],["crouch_idle","UAL_crouch_idle",0.25],["crouch_walk_back","UAL_crouch_move",0.25]]) {
  const gl = evalPose(anim, phase);
  const torsoMat = gl[nodeIdxByName("1")];
  const forearmMat = gl[nodeIdxByName("102")];
  // Exact PlayerRendererR3.sheathed() for sword with chestplate
  let swMat = mat4Mul(torsoMat, mat4Translate(0.02, 0.34, -5.1/16));
  swMat = mat4Mul(swMat, mat4RotZ(15));
  swMat = mat4Mul(swMat, mat4Scale(-0.83, 0.83, 0.83));
  swMat = mat4Mul(swMat, swordDisp);

  // Exact PlayerRendererR3.attachment() for shield on left forearm ("102") with chestplate
  let shMat = mat4Mul(forearmMat, mat4Scale(1, 1, -1));
  shMat = mat4Mul(shMat, mat4Translate(1/16, 6/16, -2/16));
  shMat = mat4Mul(shMat, mat4RotX(-90));
  shMat = mat4Mul(shMat, mat4RotY(180));
  shMat = mat4Mul(shMat, mat4Translate(-0.16, 0.08, -0.44));
  shMat = mat4Mul(shMat, shieldDisp);

  const swCenter = xform(swMat, [0, 0, 0]).map(v=>v*16);
  const torsoCenter = xform(torsoMat, [0, 6/16, 0]).map(v=>v*16);
  const shCenter = xform(shMat, [0, 0, 0]).map(v=>v*16);
  const forearmCenter = xform(forearmMat, [0, 3/16, 0]).map(v=>v*16);
  const swDist = Math.hypot(swCenter[0]-torsoCenter[0], swCenter[1]-torsoCenter[1], swCenter[2]-torsoCenter[2]);
  const shDist = Math.hypot(shCenter[0]-forearmCenter[0], shCenter[1]-forearmCenter[1], shCenter[2]-forearmCenter[2]);
  const swShDist = Math.hypot(swCenter[0]-shCenter[0], swCenter[1]-shCenter[1], swCenter[2]-shCenter[2]);
  console.log(`  ${pName.padEnd(16)} | sword->backCenter=${swDist.toFixed(2)}px | shield->forearm=${shDist.toFixed(2)}px | sword<->shield=${swShDist.toFixed(2)}px`);
  if (swDist < 4.5 || shDist < 3.0 || swShDist < 6.0) {
    throw new Error(`Gear clearance failure in ${pName}`);
  }
}

// Render debug_warrior_gear.png (2 rows: idle, walk x 4 cols: Back, Left Side, Front, Rear-Left 3/4)
function crc32(b){let c=0xffffffff;for(let i=0;i<b.length;i++){c^=b[i];for(let k=0;k<8;k++)c=(c>>>1)^(0xedb88320&-(c&1));}return(c^0xffffffff)>>>0;}
function chunk(t,d){const l=Buffer.alloc(4);l.writeUInt32BE(d.length,0);const tb=Buffer.from(t,"ascii");const c=Buffer.alloc(4);c.writeUInt32BE(crc32(Buffer.concat([tb,d])),0);return Buffer.concat([l,tb,d,c]);}
function writePng(fp,w,h,rgba){const ih=Buffer.alloc(13);ih.writeUInt32BE(w,0);ih.writeUInt32BE(h,4);ih[8]=8;ih[9]=6;const raw=Buffer.alloc(h*(1+w*4));for(let y=0;y<h;y++){raw[y*(1+w*4)]=0;rgba.copy(raw,y*(1+w*4)+1,y*w*4,(y+1)*w*4);}fs.writeFileSync(fp,Buffer.concat([Buffer.from([137,80,78,71,13,10,26,10]),chunk("IHDR",ih),chunk("IDAT",zlib.deflateSync(raw)),chunk("IEND",Buffer.alloc(0))]));}
function makeProj(yaw,pitch){const yr=yaw*Math.PI/180,pr=pitch*Math.PI/180,cy=Math.cos(yr),sy=Math.sin(yr),cp=Math.cos(pr),sp=Math.sin(pr);return p=>{const x1=p[0]*cy-p[2]*sy,z1=p[0]*sy+p[2]*cy;return[x1,p[1]*cp-z1*sp,p[1]*sp+z1*cp];};}

const JOINTS = ["0","1","waist","pelvis","2","102","3","103","4","104","5","105"];
const jInfo = JOINTS.map(name => { const si = skin.joints.findIndex(ni => gltf.nodes[ni].name === name); return { nodeIdx: skin.joints[si], ibm: ibms[si] }; });
function bindV(p, reg) {
  const y = p[1]*16;
  if (reg===0) return {p,prox:0,dist:0,w:0};
  if (reg===1) { if(y>=24) return {p,prox:1,dist:1,w:0}; if(y>=18) return {p,prox:1,dist:2,w:(24-y)/6}; if(y>=12) return {p,prox:2,dist:3,w:(18-y)/6}; return {p,prox:3,dist:3,w:0}; }
  const u = reg*2;
  if (reg<=3) return {p,prox:u,dist:u+1,w:Math.max(0,Math.min(1,(19-y)/2))};
  if (y>10) return {p,prox:3,dist:u,w:Math.max(0,Math.min(1,(12-y)/2))};
  return {p,prox:u,dist:u+1,w:Math.max(0,Math.min(1,(7-y)/2))};
}
function defV(bv, pal) {
  const p1=xform(pal[bv.prox],bv.p);
  if (bv.w<=0) return p1.map(v=>v*16);
  const p2=xform(pal[bv.dist],bv.p);
  return [(p1[0]+(p2[0]-p1[0])*bv.w)*16,(p1[1]+(p2[1]-p1[1])*bv.w)*16,(p1[2]+(p2[2]-p1[2])*bv.w)*16];
}

const cw = 220, ch = 260, W = cw * 4, H = ch * 2;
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

const views = [makeProj(0, 5), makeProj(-90, 5), makeProj(180, 5), makeProj(-40, 12)];
[["UAL_idle", 0.25], ["UAL_walk", 0.25]].forEach(([anim, phase], row) => {
  const gl = evalPose(anim, phase);
  const pal = jInfo.map(ji => mat4Mul(gl[ji.nodeIdx], ji.ibm));
  const tris = [];
  // Warrior armor (color matte black cloth darker so we see it clearly!)
  for (const id of ["warrior_helmet","warrior_chestplate","warrior_leggings","warrior_boots"]) {
    const j = JSON.parse(fs.readFileSync(path.join(MODELS_ARMOR, `${id}.json`), "utf8"));
    for (const cb of j.cubes) {
      const isCloth = /sleeve|mail|leg_r_in|leg_l_in|boot_r_in|boot_l_in|waist_mail/i.test(cb.name);
      const col = isCloth ? [26, 26, 32] : [150, 160, 175];
      const [x0,y0,z0]=cb.from.map(v=>v/16), [x1,y1,z1]=cb.to.map(v=>v/16);
      const corners=[[x0,y0,z0],[x1,y0,z0],[x1,y1,z0],[x0,y1,z0],[x0,y0,z1],[x1,y0,z1],[x1,y1,z1],[x0,y1,z1]].map(p=>defV(bindV(p,cb.region),pal));
      for (const [i0,i1,i2,i3] of [[0,1,2,3],[5,4,7,6],[4,0,3,7],[1,5,6,2],[3,2,6,7],[4,5,1,0]]) {
        tris.push({a:corners[i0],b:corners[i1],c:corners[i2],col},{a:corners[i0],b:corners[i2],c:corners[i3],col});
      }
    }
  }
  // Stowed sword (bright steel silver-blue)
  let swMat = mat4Mul(gl[nodeIdxByName("1")], mat4Translate(0.02, 0.34, -5.1/16));
  swMat = mat4Mul(swMat, mat4RotZ(15));
  swMat = mat4Mul(swMat, mat4Scale(-0.83, 0.83, 0.83));
  swMat = mat4Mul(swMat, swordDisp);
  tris.push(...modelTris(swordModel, swMat, [215, 225, 240]));

  // Shield on left forearm (warm wood/brown)
  let shMat = mat4Mul(gl[nodeIdxByName("102")], mat4Scale(1, 1, -1));
  shMat = mat4Mul(shMat, mat4Translate(1/16, 6/16, -2/16));
  shMat = mat4Mul(shMat, mat4RotX(-90));
  shMat = mat4Mul(shMat, mat4RotY(180));
  shMat = mat4Mul(shMat, mat4Translate(-0.16, 0.08, -0.44));
  shMat = mat4Mul(shMat, shieldDisp);
  tris.push(...modelTris(shieldModel, shMat, [145, 96, 56]));

  views.forEach((proj, colIdx) => {
    for (const t of tris) drawTri(colIdx * cw, row * ch, proj(t.a), proj(t.b), proj(t.c), t.col);
  });
});

for (let i = 1; i < 4; i++) for (let y = 0; y < H; y++) { const k=(y*W+i*cw)*4; rgba[k]=70;rgba[k+1]=76;rgba[k+2]=90; }
for (let x = 0; x < W; x++) { const k=(ch*W+x)*4; rgba[k]=70;rgba[k+1]=76;rgba[k+2]=90; }
const outGear = path.join(OUT_DIR, "debug_warrior_gear.png");
writePng(outGear, W, H, rgba);
console.log("Wrote warrior gear preview:", outGear);
console.log("ALL WARRIOR GEAR, TEXTURE & COPLANAR ASSERTIONS PASSED!");
