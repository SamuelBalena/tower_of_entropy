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
const root = path.resolve(__dirname, '../../src/main/resources');
const mod = 'towerofentropy:';
const asset = 'assets/towerofentropy';
const data = 'data/towerofentropy';
function write(relative, content) {
    const target = path.join(root, relative);
    fs.mkdirSync(path.dirname(target), {recursive: true});
    fs.writeFileSync(target, Buffer.isBuffer(content) ? content : JSON.stringify(content, null, 2) + '\n');
}
function add(relative, content) {
    const target = path.join(root, relative);
    write(relative, {...JSON.parse(fs.readFileSync(target, 'utf8')), ...content});
}
const palettes = {
    rose_lantern: ['Rose Lantern', 'Lanterna rosa', 'flower', 'e75fa4', '632c65', 9, 0],
    scarlet_bell: ['Scarlet Bell', 'Sino escarlate', 'flower', 'ed515e', '7a293f', 12, 1],
    amber_star: ['Amber Star', 'Estrela de âmbar', 'flower', 'fa994e', '975645', 10, 2],
    sunlace: ['Sunlace', 'Renda solar', 'flower', 'f9cf63', '8f6342', 11, 3],
    ivory_comet: ['Ivory Comet', 'Cometa de marfim', 'flower', 'f7e6d7', '82729c', 8, 2],
    lilac_orchid: ['Lilac Orchid', 'Orquídea lilás', 'flower', 'cf8cfc', '683a91', 13, 0],
    azure_spire: ['Azure Spire', 'Espiga celeste', 'flower', '719bf4', '514482', 15, 4],
    rose_thicket: ['Rose Thicket', 'Moita rosada', 'shrub', 'c95391', '723361', 11, 0],
    ink_thicket: ['Ink Thicket', 'Moita de tinta', 'shrub', '62527b', '262031', 10, 1],
    copper_fern: ['Copper Fern', 'Samambaia de cobre', 'fern', 'e49350', '794842', 11, 0],
    violet_fern: ['Violet Fern', 'Samambaia violeta', 'fern', 'b57bed', '57366d', 10, 1],
    azure_cap: ['Azure Cap', 'Cogumelo celeste', 'cap', '537bf0', '342957', 10, 0],
    cyan_cap: ['Cyan Cap', 'Cogumelo ciano', 'cap', '64dbc9', '3d6280', 8, 1],
    violet_cap: ['Violet Cap', 'Cogumelo violeta', 'cap', 'ac61da', '442950', 12, 2],
    rose_cap: ['Rose Cap', 'Cogumelo rosa', 'cap', 'f180bd', '794560', 9, 3],
    ivory_cap: ['Ivory Cap', 'Cogumelo marfim', 'cap', 'eae0d4', '756785', 7, 4],
    ink_cap: ['Ink Cap', 'Cogumelo de tinta', 'cap', '6c618f', '262139', 11, 5],
    silk_cascade: ['Silk Cascade', 'Cascata de seda', 'hanging', 'bb82ea', '523268', 16, 0],
    tidal_reed: ['Tidal Reed', 'Junco de maré', 'reed', '64c7be', '3c566f', 15, 0],
    pearl_sedge: ['Pearl Sedge', 'Caniço perolado', 'reed', 'e6d5bb', '516885', 12, 1],
    rose_litter: ['Rose Petals', 'Pétalas rosadas', 'mat', 'f07db6', '9d4e7d', 0, 0],
    violet_moss: ['Violet Moss', 'Musgo violeta', 'mat', '9164bf', '523962', 0, 1],
    amber_tuft: ['Amber Tuft', 'Tufo de âmbar', 'fern', 'e5bb69', '805749', 6, 2],
    mirror_blossom: ['Mirror Blossom', 'Flor de espelho', 'mat', 'a2cdfa', '575f9e', 0, 2],
    slate_pebbles: ['Slate Pebbles', 'Seixos de ardósia', 'rock', '717c93', '363944', 0, 0],
    veilstone: ['Veilstone', 'Pedra do véu', 'rock', '887ca4', '454356', 0, 1],
    mossy_veilstone: ['Mossy Veilstone', 'Pedra do véu musgosa', 'rock', '9983b4', '494252', 0, 2],
    azure_crystal: ['Azure Crystal', 'Cristal celeste', 'crystal', '6eabfb', '36448d', 0, 0],
    cyan_crystal: ['Cyan Crystal', 'Cristal ciano', 'crystal', '72ebdf', '375e9c', 0, 1],
    violet_crystal: ['Violet Crystal', 'Cristal violeta', 'crystal', 'c991ef', '5d4188', 0, 2],
    rose_crystal: ['Rose Crystal', 'Cristal rosa', 'crystal', 'ffaacb', '914e83', 0, 3],
    pearl_crystal: ['Pearl Crystal', 'Cristal perolado', 'crystal', 'f4f1f3', '8296b2', 0, 4],
    exposed_roots: ['Exposed Roots', 'Raízes expostas', 'roots', '997366', '543a39', 0, 0]
};
const rgb = hex => hex.match(/../g).map(c => parseInt(c, 16));
const blend = (a, b, t) => a.map((c, i) => mix(c, b[i], t));
const grit = (x, y, n) => ((Math.imul(x + n * 19, 723813) ^ Math.imul(y + 47, 941129)) >>> 4) % 101 / 100;

function sprite(kind, light, dark, h, variant, x, y) {
    const dx = x - 7.5;
    const rise = 15 - y;
    const g = grit(x, y, variant);
    const outline = (color, shade) => [...blend(color, shade, 0.12 + g * 0.22), 255];
    const stem = blend(dark, [104, 114, 98], 0.48);
    switch (kind) {
        case 'flower': {
            const lean = (variant - 1) * rise * 0.075;
            const bloom = rise - h + 3;
            const body = dx - lean;
            const petals = Math.hypot(body, bloom);
            const angle = Math.atan2(bloom, body);
            if (variant === 4 && Math.abs(body) < 2.8 - Math.abs(bloom + 1) * 0.39 && Math.abs(bloom + 1) < 6) {
                return outline((x + y) % 4 === 0 ? [218, 222, 255] : light, dark);
            }
            if (variant !== 4 && petals < (variant === 1 ? 3.3 : 3.6) + Math.cos(angle * (variant + 4)) * 1.2) {
                return outline(petals < 1.4 ? [255, 221, 141] : light, petals < 2.8 ? light : dark);
            }
            if (rise < h - 2 && (Math.abs(body) < 0.8 || (rise > 2 && rise < 7 &&
                    Math.abs(body - (rise - 4) * (rise < 5 ? -1.1 : 1.7)) < 1.2))) return outline(stem, dark);
            break;
        }
        case 'shrub':
            if (rise < 10 && Math.abs(dx) < 6.7 * Math.sin((rise + 3) / 14 * Math.PI) &&
                    (g > 0.18 || rise < 3)) {
                return outline(g > 0.79 ? blend(light, [253, 192, 195], 0.52) : light, g > 0.36 ? dark : light);
            }
            break;
        case 'fern':
        case 'reed':
            for (let stalk = -2; stalk <= 2; stalk++) {
                const center = stalk * (0.7 + rise * (kind === 'reed' ? 0.12 : 0.28));
                const top = h - Math.abs(stalk) * 2;
                if (rise <= top && Math.abs(dx - center) <
                        (rise === top ? 1.14 : 0.66 + (kind === 'fern' && rise % 3 === 0 ? 1 : 0))) {
                    return outline(rise >= top - 1 || g > 0.4 ? light : stem, dark);
                }
            }
            break;
        case 'cap': {
            const top = h - 2;
            const width = 4.25 + variant % 3 * 0.55;
            const curve = (dx / width) ** 2 + ((rise - (top - 1)) / 3.6) ** 2;
            if (curve < 1 && rise >= top - 3) {
                return outline(g > 0.83 && rise > top - 2 ? blend(light, [255, 235, 232], 0.68) :
                    (rise === top - 3 ? dark : light), dark);
            }
            if (rise < top - 2 && Math.abs(dx + (rise - 2) * 0.14) < 1.4) {
                return outline(blend(light, [237, 212, 224], 0.68), dark);
            }
            break;
        }
        case 'hanging': {
            const thread = dx - Math.sin(y * 0.58 + 0.4) * 1.7;
            const side = y % 5 < 3 ? -1 : 1;
            if (Math.abs(thread) < 0.85 || (y < 14 && Math.abs(thread - side * (y % 3 + 1)) < 1.1)) {
                return outline(y % 4 === 0 ? blend(light, [247, 214, 249], 0.5) : light, dark);
            }
            break;
        }
        case 'mat':
            if (variant === 2) {
                const dy = y - 7.5, radius = Math.hypot(dx, dy);
                const petals = 5 + Math.cos(Math.atan2(dy, dx) * 6) * 1.6;
                if (radius < petals) return outline(radius < 1.6 ? [247, 194, 137] : light, dark);
                break;
            }
            if ((variant === 0 && g > 0.76 && Math.abs(dx) + Math.abs(y - 8) < 12) ||
                    (variant === 1 && g > 0.35 && Math.sin(x * 0.8) + Math.cos(y * 0.67) < 1.1)) {
                return outline(light, dark);
            }
            break;
        case 'rock':
            return [...blend(dark, light, 0.28 + g * 0.49 + Math.sin(x * 0.55 + y * 0.36) * 0.15), 255];
        case 'crystal': {
            const streak = (x + Math.floor(y / 5)) % 6;
            return [...blend(streak === 1 ? [249, 241, 250] : dark, light, 0.4 + g * 0.15 + (15-y) * 0.023), 255];
        }
        case 'roots':
            return [...blend(dark, light, 0.30 + (y % 3) * 0.20 + g * 0.10), 255];
    }
    return [0, 0, 0, 0];
}

const directions = ['north', 'east', 'south', 'west', 'up', 'down'];
function box(from, to, texture = '#surface', angle, axis = 'z', faces = directions) {
    const model = {from, to, faces: Object.fromEntries(faces.map(face => [face, {uv: [0, 0, 16, 16], texture}]))};
    if (angle) model.rotation = {origin: from.map((v, i) => (v + to[i]) / 2), axis, angle};
    return model;
}

const en = {}, pt = {};
for (const [name, [english, portuguese, kind, color, shade, h, variant]] of Object.entries(palettes)) {
    const key = 'block.towerofentropy.' + name;
    en[key] = english;
    pt[key] = portuguese;
    const texture = mod + 'block/' + name;
    write(asset + '/textures/block/' + name + '.png', png(16, 16, (x, y) =>
        sprite(kind, rgb(color), rgb(shade), h, variant, x, y)));
    const textures = {surface: texture, particle: texture};
    let model;
    if (kind === 'mat') {
        model = {render_type: 'minecraft:cutout', ambientocclusion: false, textures,
            elements: [box([0, 0.15, 0], [16, 0.15, 16], '#surface', 0, 'z', ['up'])]};
    } else if (kind === 'crystal') {
        const tall = 7 + variant % 3;
        model = {textures, elements: [
            box([6, 0, 6], [10, tall, 10], '#surface', 22.5, 'y'),
            box([6.6, tall - 1.3, 6.6], [9.4, tall + 1.5, 9.4], '#surface', 45, 'z'),
            box([3, 0, 4], [6, 5 + variant % 2, 7], '#surface', 22.5),
            box([9, 0, 9], [13, 4, 12], '#surface', -22.5)
        ]};
    } else if (kind === 'rock') {
        const elements = variant === 0 ? [
            box([2, 0, 4], [7, 2, 9], '#surface', 22.5, 'y'),
            box([8, 0, 5], [13, 3, 10], '#surface', -22.5, 'y'),
            box([6, 0, 11], [9, 1, 14])
        ] : [box([3, 0, 3], [13, 3, 12], '#surface', 22.5, 'y'),
            box([5, 3, 5], [11, 5.5, 10], '#surface', -22.5, 'y')];
        if (variant === 2) {
            textures.moss = mod + 'block/veilstone_coating';
            write(asset + '/textures/block/veilstone_coating.png', png(16, 16, (x, y) =>
                [...blend(rgb('483756'), rgb('a187bd'), grit(x, y, 8)), 255]));
            elements.push(box([5.5, 5.49, 5], [10.5, 5.7, 9.6], '#moss', -22.5, 'y'));
        }
        model = {textures, elements};
    } else if (kind === 'roots') {
        model = {textures, elements: [box([3, 0, 6], [13, 2.5, 9], '#surface', -22.5, 'y'),
            box([7, 0, 7], [15, 1.5, 9], '#surface', 22.5, 'y'),
            box([1, 0, 6], [7, 1.5, 8], '#surface', 22.5, 'y')]};
    } else {
        model = {parent: 'minecraft:block/cross', render_type: 'minecraft:cutout',
            textures: {cross: texture, particle: texture}};
    }
    write(asset + '/models/block/' + name + '.json', model);
    write(asset + '/blockstates/' + name + '.json', {variants: {'': {model: texture}}});
    write(asset + '/models/item/' + name + '.json', model.parent ? {parent: 'minecraft:item/generated',
        textures: {layer0: texture}} : {parent: texture});
    write(data + '/loot_tables/blocks/' + name + '.json', {
        type: 'minecraft:block', pools: [{rolls: 1, entries: [{type: 'minecraft:item', name: mod + name}],
            conditions: [{condition: 'minecraft:survives_explosion'}]}]
    });
}
en['generator.towerofentropy.flora_geology'] = 'Tower of Entropy — Flora and Geology';
pt['generator.towerofentropy.flora_geology'] = 'Tower of Entropy — Flora e Geologia';
en['commands.towerofentropy.flora_gallery'] = 'Flora and Geology gallery placed at %s %s %s.';
pt['commands.towerofentropy.flora_gallery'] = 'Galeria de Flora e Geologia montada em %s %s %s.';
en['commands.towerofentropy.flora_gallery.space'] = 'Stand in unobstructed air with clear space to the southeast.';
pt['commands.towerofentropy.flora_gallery.space'] = 'Fique no ar com espaço livre a sudeste.';
add(asset + '/lang/en_us.json', en);
add(asset + '/lang/pt_br.json', pt);

const worldgen = data + '/worldgen/';
const preset = JSON.parse(fs.readFileSync(path.join(root, worldgen + 'world_preset/tree_foundation.json'), 'utf8'));
preset.dimensions['minecraft:overworld'].generator.settings = mod + 'flora_geology';
write(worldgen + 'world_preset/flora_geology.json', preset);
write(worldgen + 'noise_settings/flora_geology.json',
    fs.readFileSync(path.join(root, worldgen + 'noise_settings/tree_foundation.json')));
const presetTags = 'data/minecraft/tags/worldgen/world_preset/normal.json';
const normal = JSON.parse(fs.readFileSync(path.join(root, presetTags), 'utf8'));
if (!normal.values.includes(mod + 'flora_geology')) normal.values.push(mod + 'flora_geology');
write(presetTags, normal);

const forests = ['forest', 'flower_forest', 'birch_forest', 'old_growth_birch_forest', 'cherry_grove'];
const shade = ['dark_forest', 'taiga', 'old_growth_pine_taiga', 'old_growth_spruce_taiga'];
const glades = ['plains', 'sunflower_plains', 'meadow'];
const slopes = ['windswept_hills', 'windswept_gravelly_hills', 'windswept_forest', 'stony_peaks', 'stony_shore', 'meadow'];
const surface = [...forests, ...shade, ...glades];
const groups = {
    glade: [glades, 'ground', 2, 12, 5, ['sunlace', 'amber_star', 'ivory_comet', 'scarlet_bell', 'amber_tuft']],
    forest_floor: [forests, 'ground', 2, 12, 5, ['rose_lantern', 'lilac_orchid', 'rose_thicket', 'copper_fern',
        'rose_litter', 'rose_litter', 'rose_cap', 'ivory_cap']],
    shadow_floor: [shade, 'ground', 2, 13, 5, ['azure_cap', 'azure_cap', 'ink_cap', 'violet_cap', 'ink_thicket',
        'violet_fern', 'violet_moss', 'violet_moss', 'cyan_cap']],
    highland_bloom: [slopes, 'ground', 2, 8, 4, ['azure_spire', 'ivory_comet', 'copper_fern', 'amber_tuft']],
    banks: [[...surface, 'river', 'swamp', 'mangrove_swamp'], 'bank', 2, 14, 6, ['tidal_reed', 'tidal_reed',
        'pearl_sedge', 'cyan_cap', 'azure_spire']],
    pools: [[...forests, ...shade, 'river', 'swamp', 'mangrove_swamp'], 'water', 3, 8, 5, ['mirror_blossom']],
    silk: [[...forests, ...shade, 'windswept_forest'], 'hanging', 2, 6, 4, ['silk_cascade']],
    woods_stone: [[...forests, ...shade], 'stone', 4, 5, 3, ['slate_pebbles', 'mossy_veilstone',
        'mossy_veilstone', 'exposed_roots']],
    talus: [slopes, 'stone', 2, 6, 4, ['slate_pebbles', 'veilstone', 'veilstone', 'mossy_veilstone']],
    mineral: [[...slopes, 'dark_forest'], 'stone', 13, 3, 2, ['azure_crystal', 'cyan_crystal', 'violet_crystal',
        'rose_crystal', 'pearl_crystal']],
    deadwood: [[...forests, ...shade], 'deadwood', 12, 3, 4, ['minecraft:dark_oak_log', 'minecraft:birch_log',
        'minecraft:spruce_log']]
};
for (const [group, [biomes, habitat, chance, tries, spread, names]] of Object.entries(groups)) {
    const name = 'w004_' + group;
    const states = [...new Set(names)].map(id => ({data: {Name: id.includes(':') ? id : mod + id},
        weight: names.filter(candidate => candidate === id).length}));
    write(worldgen + 'configured_feature/' + name + '.json', {type: mod + 'surface_decoration',
        config: {habitat, tries, spread, palette: {type: 'minecraft:weighted_state_provider', entries: states}}});
    write(worldgen + 'placed_feature/' + name + '.json', {feature: mod + name, placement: [
        {type: mod + 'flora_geology_preset'}, {type: 'minecraft:rarity_filter', chance},
        {type: 'minecraft:in_square'}, {type: 'minecraft:heightmap', heightmap: 'MOTION_BLOCKING_NO_LEAVES'},
        {type: 'minecraft:biome'}
    ]});
    write(data + '/tags/worldgen/biome/' + name + '.json', {replace: false,
        values: [...new Set(biomes)].map(biome => 'minecraft:' + biome)});
    write(data + '/forge/biome_modifier/' + name + '.json', {type: 'forge:add_features',
        biomes: '#' + mod + name, features: [mod + name], step: 'top_layer_modification'});
}
