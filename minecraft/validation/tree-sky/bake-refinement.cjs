const fs = require('node:fs');
const path = require('node:path');
const zlib = require('node:zlib');

function png(width, height, pixel) {
    function chunk(type, data) {
        const body = Buffer.concat([Buffer.from(type), data]);
        let crc = -1;
        for (const byte of body) {
            crc ^= byte;
            for (let bit = 0; bit < 8; bit++) crc = (crc >>> 1) ^ ((crc & 1) ? 0xedb88320 : 0);
        }
        const prefix = Buffer.alloc(4), suffix = Buffer.alloc(4);
        prefix.writeUInt32BE(data.length);
        suffix.writeUInt32BE((crc ^ -1) >>> 0);
        return Buffer.concat([prefix, body, suffix]);
    }
    const header = Buffer.alloc(13);
    header.writeUInt32BE(width);
    header.writeUInt32BE(height, 4);
    header[8] = 8;
    header[9] = 6;
    const stride = 1 + 4 * width, data = Buffer.alloc(height * stride);
    for (let y = 0; y < height; y++) {
        for (let x = 0; x < width; x++) {
            const offset = y * stride + 1 + 4 * x;
            const rgba = pixel(x, y);
            for (let i = 0; i < 4; i++) data[offset + i] = Math.round(Math.max(0, Math.min(255, rgba[i])));
        }
    }
    return Buffer.concat([Buffer.from([137,80,78,71,13,10,26,10]), chunk('IHDR', header),
        chunk('IDAT', zlib.deflateSync(data)), chunk('IEND', Buffer.alloc(0))]);
}

const mix = (a, b, t) => a + (b - a) * t;
const smooth = (a, b, n) => {
    const t = Math.max(0, Math.min(1, (n-a)/(b-a)));
    return t*t*(3-2*t);
};
function hash(x, y, z) {
    let n = Math.imul(x, 0x9e3779b1) ^ Math.imul(y, 0x85ebca77) ^ Math.imul(z, 0xc2b2ae3d);
    n = Math.imul(n ^ (n >>> 15), 0x2c1b3c6d);
    return ((n ^ (n >>> 12)) >>> 0) / 4294967296;
}
function noise(x, y, z) {
    const ix = Math.floor(x), iy = Math.floor(y), iz = Math.floor(z);
    const X = smooth(0,1,x-ix), Y = smooth(0,1,y-iy), Z = smooth(0,1,z-iz);
    function slice(dz) {
        return mix(mix(hash(ix,iy,iz+dz),hash(ix+1,iy,iz+dz),X),
            mix(hash(ix,iy+1,iz+dz),hash(ix+1,iy+1,iz+dz),X),Y);
    }
    return mix(slice(0),slice(1),Z);
}
function detail(x, y, z) {
    return 0.53*noise(x,y,z) + 0.27*noise(2.11*x+17,2.11*y,2.11*z)
        + 0.14*noise(4.37*x,4.37*y-19,4.37*z) + 0.06*noise(9.03*x,9.03*y,9.03*z+7);
}

const root = path.resolve(__dirname, '../..');
function write(relative, data) {
    const target = path.join(root, relative);
    fs.mkdirSync(path.dirname(target), {recursive:true});
    fs.writeFileSync(target, data);
}

const size = 512;
write('shaderpacks/Tower of Entropy - Fantasy Foundation/shaders/textures/fantasy/cosmos.png',
    png(size, size, (u,v) => {
        const a = 2*(u+0.5)/size-1, b = 2*(v+0.5)/size-1;
        const h = Math.max(0,1-Math.abs(a)-Math.abs(b));
        const length = Math.hypot(a,h,b);
        const x = a/length, y = h/length, z = b/length;
        const flow = detail(x*3.5+11,y*3.5-8,z*3.5);
        const knots = detail(x*9.2+flow*2,y*9.2+7,z*9.2-flow*2);
        const dust = detail(x*15+3,y*15+2,z*15-11);
        const disk = Math.abs(0.42*x+0.50*y-0.75*z+(flow-0.48)*0.45);
        const plane = (1-smooth(0.02,0.37,disk))*smooth(0.33,0.68,knots);
        const clouds = smooth(0.46,0.70,flow)*smooth(0.35,0.71,knots)*(0.35+0.65*dust);
        return [clouds*255,plane*255,smooth(0.26,0.70,noise(2*x+26,2*y-7,2*z))*255,255];
    }));

const foliage = {
    maple_red: [177,47,42], maple_gold: [193,130,31], amethyst: [94,50,135], lilac: [163,107,200],
    pearl: [198,201,218], ink: [44,39,59], rose: [196,88,132], ember: [187,79,33],
    azure: [51,104,179], teal: [40,121,157], magenta: [156,47,114]
};
for (const [index,[name,palette]] of Object.entries(foliage).entries()) {
    write('src/main/resources/assets/towerofentropy/textures/block/'+name+'_leaves.png',
        png(16,16,(x,y) => {
            const clump = noise(x*0.42,y*0.50,index*11);
            const grit = hash(x,y,index+71);
            const shade = (clump-0.48)*64 + (grit-0.5)*28;
            return [...palette.map(c => c+shade), (clump < 0.22 || (clump < 0.45 && grit < 0.29)) ? 0 : 255];
        }));
}
