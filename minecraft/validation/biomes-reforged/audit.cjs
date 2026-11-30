const fs = require("node:fs");
const zlib = require("node:zlib");
const path = require("node:path");
function readNbt(data) {
  let i = 0;
  const n = bytes => {
    const value = data.readIntBE(i, bytes);
    i += bytes;
    return value;
  };
  const str = () => {
    const size = data.readUInt16BE(i);
    i += 2;
    const text = data.toString("utf8", i, i + size);
    i += size;
    return text;
  };
  function read(type) {
    switch (type) {
      case 1: return n(1);
      case 2: return n(2);
      case 3: return n(4);
      case 4: i += 8; return undefined;
      case 5: i += 4; return undefined;
      case 6: i += 8; return undefined;
      case 7: { const count = n(4); i += count; return undefined; }
      case 8: return str();
      case 9: {
        const tag = n(1), count = n(4), items = [];
        for(let index=0; index<count; ++index) items.push(read(tag));
        return items;
      }
      case 10: {
        const items = Object.create(null);
        for(let tag = n(1); tag !== 0; tag = n(1)) {
          const name = str();
          items[name] = read(tag);
        }
        return items;
      }
      case 11: {
        const count = n(4);
        if (count === 6) return Array.from({length: count}, () => n(4));
        i += count * 4;
        return undefined;
      }
      case 12: {
        const count=n(4);
        
        const values=[];
        for(let item=0;item<count;item++){values.push(data.readBigUInt64BE(i)); i += 8;}
        return values;
      }
      default: throw Error("Unexpected tag " + type);
    }
  }
  if(n(1)!==10) throw Error("Expected root compound");
  str();
  return read(10);
}

const crypto = require('node:crypto');
const shader = fs.readFileSync('shaderpacks/Tower of Entropy - Fantasy Foundation/shaders/block.properties', 'utf8');
const mapping = new Map();
for (const line of shader.split(/\r?\n/)) {
    const match = line.match(/^block\.(112\d\d)=(.*)$/);
    if (!match) continue;
    for (const entry of match[2].trim().split(/\s+/)) {
        const name = entry.split(':').slice(0, 2).join(':');
        mapping.set(name, [...new Set([...(mapping.get(name) || []), match[1]])]);
    }
}
const plants = /(?:_leaves|_sapling|_tulip|_mushroom|_mushroom_block|_petals|_propagule|_dripleaf|_dripleaf_stem|flower|grass|fern|sapling|lichen|cactus|bamboo|lily_pad|roots|cocoa|azalea|mushroom_stem|sugar_cane|vine|vines|vines_plant|poppy|dandelion|orchid|allium|cornflower|blue_orchid|azure_bluet|wither_rose|oxeye_daisy|lily_of_the_valley|lilac|rose_bush|peony|dead_bush|kelp|kelp_plant|beetroots|carrots|potatoes|wheat|_stem|_crop)$/;
const foliage = id => id.endsWith('_leaves');
const add = (map, key, n = 1) => map.set(key, (map.get(key) || 0) + n);

const blockTokens = new Map();
function token(id) {
    if (!blockTokens.has(id)) blockTokens.set(id, blockTokens.size + 1);
    return blockTokens.get(id);
}

function audit(run) {
    const direct = path.join(run, 'region');
    const dir = fs.existsSync(direct) ? direct : path.join(run, 'saves', 'w005-qa', 'region');
    const leaves = new Map(), details = new Map(), biomes = new Map(), structures = new Map();
    const vegetation = new Set(), signatures = new Map();
    const pieceIndex = new Map(), detailPositions = [];
    let chunks = 0, edgeLeaves = 0, edgeVanilla = 0;
    for (const filename of fs.readdirSync(dir).filter(name => name.endsWith('.mca'))) {
        const region = fs.readFileSync(path.join(dir, filename));
        for (let slot = 0; slot < 1024 && slot * 4 + 3 <= region.length; slot++) {
            const offset = region.readUIntBE(slot * 4, 3) * 4096;
            if (!offset) continue;
            const end = offset + 4 + region.readInt32BE(offset);
            const compressed = region.subarray(offset + 5, end);
            const chunk = readNbt(region[offset + 4] === 2 ? zlib.inflateSync(compressed) :
                region[offset + 4] === 1 ? zlib.gunzipSync(compressed) : compressed);
            if (chunk.Status !== 'minecraft:full' && chunk.Status !== 'full') continue;
            chunks++;
            for (const [name,start] of Object.entries(chunk.structures?.starts ?? {})) {
                if (start.id === 'INVALID') continue;
                add(structures, name);
                for (const piece of start.Children ?? []) {
                    if (!Array.isArray(piece.BB) || piece.BB.length !== 6) continue;
                    const [x1, y1, z1, x2, y2, z2] = piece.BB;
                    for (let x = x1 >> 4; x <= x2 >> 4; x++) for (let z = z1 >> 4; z <= z2 >> 4; z++) {
                        const key = x + ',' + z;
                        if (!pieceIndex.has(key)) pieceIndex.set(key, []);
                        pieceIndex.get(key).push({name, x1, y1, z1, x2, y2, z2});
                    }
                }
            }
            const hash = crypto.createHash('sha256');
            const colorHash = crypto.createHash("sha256");
            const leafPositions = [], leafColors = [];
            let leavesInChunk = 0;
            const represented = new Set();
            for (const section of (chunk.sections ?? []).sort((a, b) => a.Y - b.Y)) {
                for (const biome of section.biomes?.palette ?? []) represented.add(biome);
                const palette = section.block_states?.palette ?? [];
                const selected = palette.map(state => state.Name);
                for (const name of selected) {
                    if (plants.test(name) || mapping.has(name)) vegetation.add(name);
                }
                if (!selected.some(id => foliage(id) || id.startsWith('towerofentropy:'))) continue;
                const packed = section.block_states.data ?? [];
                const bits = Math.max(4, Math.ceil(Math.log2(palette.length)));
                const perLong = Math.floor(64 / bits), mask = (1n << BigInt(bits)) - 1n;
                const presence = Buffer.alloc(4096);
                const colors = Buffer.alloc(8192);
                const tokens = selected.map(token);
                for (let i = 0; i < 4096; i++) {
                    const state = packed.length ? Number((packed[Math.floor(i / perLong)] >> BigInt(i % perLong * bits)) & mask) : 0;
                    const id = selected[state];
                    if (foliage(id)) {
                        leavesInChunk++;
                        add(leaves, id);
                        presence[i] = 1;
                        colors.writeUInt16LE(tokens[state], i * 2);
                        if (section.Y < 14) {
                            leafPositions.push((section.Y + 64) * 4096 + i);
                            leafColors.push(tokens[state]);
                        }
                        const x = i & 15, z = (i >> 4) & 15;
                        if (x === 0 || x === 15 || z === 0 || z === 15) {
                            edgeLeaves++;
                            if (id.startsWith('minecraft:')) edgeVanilla++;
                        }
                    } else if (id.startsWith('towerofentropy:')) {
                        add(details, id);
                        presence[i] = 2;
                        detailPositions.push([chunk.xPos * 16 + (i & 15), section.Y * 16 + (i >> 8),
                            chunk.zPos * 16 + ((i >> 4) & 15), id]);
                        colors.writeUInt16LE(tokens[state], i * 2);
                    }
                }
                if (presence.some(Boolean) && section.Y < 14) {
                    hash.update(String(section.Y)).update(presence);
                    colorHash.update(String(section.Y)).update(colors);
                }
            }
            for (const biome of represented) add(biomes, biome);
            signatures.set(chunk.xPos + ',' + chunk.zPos, {fingerprint: hash.digest('hex'), colorFingerprint: colorHash.digest('hex'), leaves: leavesInChunk,
                leafPositions: Uint32Array.from(leafPositions), leafColors: Uint16Array.from(leafColors)});
        }
    }
    const insidePieces = new Map();
    for (const [x,y,z,id] of detailPositions) {
        const pieces = pieceIndex.get((x >> 4) + ',' + (z >> 4)) || [];
        const containing = pieces.find(b => x >= b.x1 && x <= b.x2 && y >= b.y1 && y <= b.y2 && z >= b.z1 && z <= b.z2);
        if (containing) add(insidePieces, containing.name+' / '+id);
    }
    const lanterns = detailPositions
        .filter(([x,y,z,id]) => id === "towerofentropy:sapphire_lantern_cap" && y < 224)
        .sort((a,b) => (a[0] + 32) ** 2 + a[2] ** 2 - ((b[0] + 32) ** 2 + b[2] ** 2))
        .slice(0, 8).map(([x,y,z,id]) => ({x,y,z,id}));
    return {summary: {run, chunks, lanterns, leaves: Object.fromEntries(leaves), details: Object.fromEntries(details),
        edgeLeaves, edgeVanilla, biomes: Object.fromEntries(biomes), structures: Object.fromEntries(structures), insidePieces: Object.fromEntries(insidePieces),
        vegetation: [...vegetation].sort().map(id => ({id, shader: mapping.get(id) || [],
            status: mapping.has(id) ? 'material registrado; movimento individual ainda nao auditado' : 'sem mapeamento ou elemento estrutural'}))},
        signatures};
}

const results = process.argv.slice(2).map(audit);
const compare = [];
for (let i = 1; i < results.length; i++) {
    const a = results[0], b = results[i];
    let common = 0, vegetated = 0, identical = 0, identicalVegetated = 0, identicalColors = 0;
    let leafUnion = 0, leafIntersection = 0, sharedColor = 0;
    for (const [key, entry] of a.signatures) {
        const other = b.signatures.get(key);
        if (!other) continue;
        common++;
        let left = 0, right = 0, shared = 0;
        while (left < entry.leafPositions.length && right < other.leafPositions.length) {
            const x = entry.leafPositions[left], y = other.leafPositions[right];
            if (x < y) left++;
            else if (x > y) right++;
            else {
                shared++;
                sharedColor += Number(entry.leafColors[left] === other.leafColors[right]);
                left++;
                right++;
            }
        }
        leafIntersection += shared;
        leafUnion += entry.leafPositions.length + other.leafPositions.length - shared;
        if (entry.leaves || other.leaves) vegetated++;
        if (entry.colorFingerprint === other.colorFingerprint) identicalColors++;
        if (entry.fingerprint === other.fingerprint) {
            identical++;
            if (entry.leaves) identicalVegetated++;
        }
    }
    compare.push({a: a.summary.run, b: b.summary.run, common, identical, vegetated, identicalVegetated, identicalColors,
        leafPositionJaccard: leafUnion ? leafIntersection / leafUnion : null,
        colorAgreementAtSharedLeafPositions: leafIntersection ? sharedColor / leafIntersection : null});
}
console.log(JSON.stringify({runs: results.map(result => result.summary), compare}, null, 2));
