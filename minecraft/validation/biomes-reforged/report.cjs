const fs = require('node:fs');
const path = require('node:path');
const folder = process.argv[2];
if (!folder) throw Error('Pass the W005 QA directory');
function read(file) {
    const bytes = fs.readFileSync(file);
    return bytes[0] === 255 && bytes[1] === 254 ? bytes.toString('utf16le').slice(1) : bytes.toString('utf8');
}
const sites = [], metrics = [], passes = [], missing = [], worldgen = [], travel = [];
for (const log of fs.readdirSync(folder).filter(file => file.endsWith('.log'))) {
    const run = log.slice(0, -4);
    const gpuFile = path.join(folder, run + '-gpu.csv');
    const gpu = fs.existsSync(gpuFile) ? read(gpuFile).trim().split(/\r?\n/).map(line => line.split(', ').map((e,i) => i ? Number(e) : e.slice(11,23))) : [];
    let start;
    for (const line of read(path.join(folder, log)).split(/\r?\n/)) {
        const time = line.match(/^\[(\d\d:\d\d:\d\d)\]/)?.[1];
        if (line.includes('TOE_BIOME MEASURE')) start = time;
        const spawn = line.match(/\]: Time elapsed: (\d+) ms/);
        if (spawn && line.includes('LoggerChunkProgressListener')) worldgen.push({run, kind:'spawn', elapsedMs:+spawn[1]});
        const force = line.match(/TOE_BIOME SERVER_CHUNK seed=(-?\d+) view=(\w+) loaded=(true|false) elapsedMs=(\S+)/);
        if (force) worldgen.push({run, kind:'serverChunk', seed:+force[1], biome:force[2], cached:force[3]==='true', elapsedMs:+force[4]});
        const pass = line.match(/TOE_BIOME PASS (\w+) seed=(-?\d+)/);
        if (pass) passes.push({run, mode:pass[1], seed:+pass[2]});
        const unavailable = line.match(/TOE_BIOME NOT_FOUND seed=(-?\d+) biome=(\w+)/);
        if (unavailable) missing.push({run, seed:+unavailable[1], biome:unavailable[2]});
        const site = line.match(/TOE_BIOME SITE seed=(-?\d+) name=(\w+) x=(-?\d+) z=(-?\d+) surface=(-?\d+) panorama=(-?\d+)/);
        if (site) {
            const [,seed,biome,x,z,surface,y] = site;
            sites.push({run, seed:+seed, biome, x:+x, y:+y, z:+z, surface:+surface});
        }
        const route = line.match(/TOE_BIOME TRAVEL (\w+) (\w+) distance=([\d.]+) ready=(\d+)\/(\d+)/);
        if (route) travel.push({run, mode:route[1], scene:route[2], distance:+route[3], ready:+route[4], ticks:+route[5]});
        const result = line.match(/TOE_BIOME RESULT (\w+) (\w+) framebuffer=(\d+x\d+) frames=(\d+) fps=(\S+) low1=(\S+) low01=(\S+) meanMs=(\S+) p95=(\S+) p99=(\S+) heapMiB=(\d+) rssMiB=(\d+) mspt=(\S+)(?: cpuProcessPct=(\S+) seconds=(\S+))?(?: tps=(\S+))?(?: hitches50=(\d+))?/);
        if (!result) continue;
        const [,mode,scene,framebuffer,frames,fps,low1,low01,mean,p95,p99,heap,rss,mspt,cpu,duration,tps,hitches] = result;
        const samples = gpu.filter(([t]) => t >= start+'.000' && t < time+'.000');
        metrics.push({run,mode,scene,framebuffer,frames:+frames,fps:+fps,low1:+low1,
            low01:Number.isFinite(+low01)?+low01:null,mean:+mean,p95:+p95,p99:+p99,heap:+heap,rss:+rss,mspt:+mspt,
            cpu:cpu?+cpu:null,duration:duration?+duration:null,tps:tps?+tps:null,hitches50:hitches?+hitches:null,
            gpuMean:samples.length?samples.reduce((sum,[,p])=>sum+p,0)/samples.length:null,
            vram:samples.length?Math.max(...samples.map(([, ,mem])=>mem)):null});
    }
}
console.log(JSON.stringify({sites,metrics,passes,missing,worldgen,travel},null,2));
