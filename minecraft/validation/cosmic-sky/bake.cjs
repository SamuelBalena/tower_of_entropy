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

module.exports = { png, smooth, detail, write };
if (require.main === module) {
    const size = 512;
    write('shaderpacks/Tower of Entropy - Fantasy Foundation/shaders/textures/fantasy/cosmos-s008.png',
        png(size, size, (u,v) => {
            const a = 2*(u+0.5)/size-1, b = 2*(v+0.5)/size-1;
            const h = Math.max(0,1-Math.abs(a)-Math.abs(b));
            const length = Math.hypot(a,h,b);
            const x = a/length, y = h/length, z = b/length;
            const flow = detail(x*3.8+11,y*3.8-8,z*3.8);
            const curls = detail(x*7.7+flow*2.1,y*7.7+7,z*7.7-flow*2.7);
            const grains = detail(x*23+3,y*23+2,z*23-11);
            // Great-circle distance with two warped lanes and a discontinuous dust rift.
            const plane = 0.48*x+0.42*y-0.77*z+(flow-0.48)*0.31;
            const halo = 1-smooth(0.02,0.29,Math.abs(plane));
            const lane = Math.exp(-43*(plane+0.035)**2);
            const rift = Math.exp(-390*(plane-0.006-(curls-0.48)*0.19)**2);
            const band = halo*(0.29+0.71*lane)*(0.31+0.69*smooth(0.32,0.64,curls))*(1-0.64*rift);
            const ridge = smooth(0.44,0.72,flow)*smooth(0.30,0.69,curls)*(0.34+0.66*grains);
            const nebula = ridge*(0.40+0.60*halo);
            const pigment = smooth(0.24,0.74,noise(2.1*x+26,2.1*y-7,2.1*z));
            const nucleus = Math.exp(-10*((x+0.63)**2+(y-0.55)**2+(z+0.08)**2));
            const secondary = Math.exp(-19*((x-0.18)**2+(y-0.68)**2+(z-0.70)**2));
            const clusters = halo*smooth(0.50,0.68,curls)*(0.62*nucleus+0.40*secondary+0.22*lane*smooth(0.47,0.72,grains));
            return [nebula*255,band*255,pigment*255,clusters*255];
        }));

    write('shaderpacks/Tower of Entropy - Fantasy Foundation/shaders/textures/fantasy/cosmos-s008.png.mcmeta',
        JSON.stringify({texture:{blur:true,clamp:true}}) + '\n');
}
