const fs = require('node:fs');
const path = require('node:path');
const root = path.resolve(__dirname, '../../src/main/resources');
const toe = 'towerofentropy:';
const mc = 'minecraft:';
const data = 'data/towerofentropy/';
const write = (file, value) => {
    const target = path.join(root, file);
    fs.mkdirSync(path.dirname(target), {recursive: true});
    fs.writeFileSync(target, Buffer.isBuffer(value) ? value : JSON.stringify(value, null, 2) + '\n');
};
const read = file => JSON.parse(fs.readFileSync(path.join(root, file), 'utf8').replace(/^\uFEFF/, ''));
const feature = name => name.includes(':') ? name : toe + name;
const ground = (names, tries = 12, spread = 5) => ['ground', tries, spread, names];
const stone = (names, tries = 4, spread = 3) => ['mineral', tries, spread, names];
const wood = (...trees) => ['deadwood', 3, 4, trees.map(tree => mc + tree + '_log')];
const cap = 'sapphire_lantern_cap';
const groups = {
    rose_floor: ground('rose_lantern rose_lantern lilac_orchid ivory_comet copper_fern violet_cap rose_thicket rose_litter azure_cap'),
    flower_rose: ground('rose_lantern rose_lantern rose_lantern rose_litter rose_thicket', 22, 6),
    flower_ivory: ground('ivory_comet ivory_comet ivory_comet ivory_cap sunlace', 19, 6),
    flower_lilac: ground('lilac_orchid lilac_orchid lilac_orchid azure_spire violet_fern', 18, 6),
    birch_floor: ground('ivory_comet ivory_comet ivory_cap sunlace amber_tuft lilac_orchid'),
    old_birch_floor: ground('ivory_cap ivory_cap rose_cap violet_fern amber_tuft violet_moss'),
    shade_floor: ground('azure_cap azure_cap cyan_cap cyan_cap violet_cap ink_cap ink_thicket violet_fern violet_moss', 18),
    shade_lantern: ground(cap, 2, 1),
    cherry_floor: ground('rose_litter rose_litter rose_litter rose_lantern rose_thicket rose_cap ivory_comet lilac_orchid', 17),
    sapphire_floor: ground('violet_fern violet_fern cyan_cap azure_cap azure_spire violet_moss'),
    giant_floor: ground('azure_cap azure_cap violet_cap ivory_cap ink_thicket violet_moss'),
    glacier_floor: ground('azure_spire ivory_comet ivory_cap violet_fern cyan_cap'),
    meadow: ground('sunlace amber_star ivory_comet azure_spire ivory_cap copper_fern', 15),
    golden: ground('sunlace sunlace sunlace amber_star amber_star ivory_comet amber_tuft', 18, 6),
    prairie: ground('scarlet_bell ivory_comet sunlace amber_tuft rose_lantern', 13),
    wet_floor: ground('cyan_cap cyan_cap violet_cap violet_fern ink_thicket rose_cap'),
    mangrove_floor: ground('cyan_cap ink_cap rose_cap violet_moss ink_thicket'),
    jungle_floor: ground('violet_fern violet_fern copper_fern rose_cap scarlet_bell rose_thicket violet_cap'),
    bamboo_floor: ground('ivory_cap copper_fern violet_fern sunlace violet_moss'),
    savanna_floor: ground('amber_tuft amber_tuft copper_fern amber_star scarlet_bell sunlace', 13),
    mesa_floor: ground('copper_fern amber_tuft scarlet_bell', 7),
    fungus_floor: ground('azure_cap cyan_cap violet_cap rose_cap ivory_cap ink_cap violet_moss', 20, 6),
    shore_floor: ground('pearl_sedge pearl_sedge tidal_reed ivory_comet amber_tuft', 7),
    violet_stone: stone('mossy_veilstone slate_pebbles violet_crystal'),
    clear_stone: stone('slate_pebbles veilstone pearl_crystal'),
    dark_stone: stone('mossy_veilstone veilstone violet_crystal azure_crystal'),
    cold_stone: ['frost', 4, 3, 'slate_pebbles azure_crystal cyan_crystal pearl_crystal'],
    high_stone: ['frost', 6, 4, 'slate_pebbles veilstone pearl_crystal'],
    hot_stone: stone('slate_pebbles veilstone rose_crystal pearl_crystal', 5, 3),
    mesa_stone: stone('veilstone veilstone slate_pebbles rose_crystal', 7, 4),
    coast_stone: stone('slate_pebbles slate_pebbles veilstone pearl_crystal', 6),
    roots: stone('exposed_roots exposed_roots mossy_veilstone', 5),
    forest_log: wood('dark_oak', 'oak'),
    birch_log: wood('birch'),
    pine_log: wood('spruce'),
    swamp_log: wood('mangrove', 'oak'),
    jungle_log: wood('jungle'),
    acacia_log: wood('acacia')
};
const edges = {
    silk: 'w004_silk', bank: 'w004_banks', mirror: 'w004_pools'
};
const profiles = {
    forest: ['Encantada', 'rose rose rose lilac lilac amethyst pearl pearl azure magenta', 'natural_oak_0 natural_oak_1 amethyst_0 ancient_0', 3, 'rose_floor violet_stone:4 forest_log:9 roots:5 silk:3 bank:3', 'rosa, violeta e luz filtrada'],
    flower_forest: ['Floral mágica', 'rose rose pearl pearl lilac lilac rose maple_gold magenta azure', 'natural_oak_0 natural_oak_1 amethyst_0 minecraft:birch_bees_005', 2, 'flower_rose:2 flower_ivory:2 flower_lilac:2 clear_stone:8 forest_log:14', 'clara, rosa e lavanda'],
    birch_forest: ['Bosque de marfim', 'pearl pearl pearl pearl maple_gold maple_gold pearl rose lilac azure', 'minecraft:birch minecraft:birch_bees_0002', 3, 'birch_floor clear_stone:5 birch_log:5 bank:5', 'marfim e dourado claro'],
    old_growth_birch_forest: ['Bosque ancestral', 'pearl pearl pearl maple_gold maple_gold maple_gold lilac rose pearl amethyst', 'minecraft:super_birch_bees_0002 minecraft:super_birch_bees_0002 ancient_0', 2, 'old_birch_floor clear_stone:6 roots:2 birch_log:3 silk:5', 'marfim e rosa envelhecido'],
    dark_forest: ['Floresta sombria', 'ink ink ink ink ink amethyst amethyst azure azure teal', 'amethyst_0 amethyst_1 amethyst_0 amethyst_1 amethyst_0 ancient_0', 1, 'shade_floor shade_lantern:8 dark_stone:4 forest_log:5 roots:3 silk:2', 'grafite com reflexos ciano'],
    cherry_grove: ['Bosque rosado celestial', 'rose rose rose rose pearl pearl lilac lilac magenta rose', 'minecraft:cherry minecraft:cherry minecraft:cherry_bees_005', 2, 'cherry_floor clear_stone:7 forest_log:14', 'rosa e branco difuso'],
    taiga: ['Floresta de safira', 'azure azure azure teal azure amethyst lilac pearl azure ink', 'scots_pine_0 scots_pine_1 minecraft:spruce', 3, 'sapphire_floor cold_stone:5 pine_log:6 roots:5', 'safira e violeta frio'],
    old_growth_pine_taiga: ['Gigantes azuis', 'azure azure azure azure teal amethyst amethyst lilac pearl ink', 'minecraft:mega_pine minecraft:mega_pine scots_pine_1', 1, 'giant_floor cold_stone:4 roots:2 pine_log:4', 'azul profundo'],
    old_growth_spruce_taiga: ['Antiga de cristal', 'lilac pearl azure azure teal lilac amethyst pearl pearl azure', 'minecraft:mega_spruce minecraft:mega_spruce scots_pine_1', 1, 'glacier_floor giant_floor:2 cold_stone:3 roots:4 pine_log:6', 'lilas frio e prata'],
    snowy_taiga: ['Floresta glacial', 'pearl pearl pearl azure azure pearl lilac lilac teal azure', 'scots_pine_0 scots_pine_1 minecraft:spruce', 2, 'glacier_floor cold_stone:3 pine_log:9', 'gelo e branco'],
    grove: ['Bosque alpino', 'pearl pearl pearl pearl azure lilac lilac azure teal pearl', 'scots_pine_0 minecraft:spruce', 1, 'glacier_floor:2 high_stone:3', 'branco e prata'],
    snowy_plains: ['Estepes de gelo', 'pearl pearl pearl azure lilac teal', '', 0, 'glacier_floor:3 cold_stone:3', 'marfim e gelo'],
    ice_spikes: ['Agulhas glaciais', 'pearl pearl azure teal', '', 0, 'high_stone:4 cold_stone:6', 'gelo e ciano'],
    plains: ['Campos encantados', 'maple_gold pearl pearl rose rose ember', 'natural_oak_0', 1, 'prairie meadow:4 clear_stone:9', 'clara, dourado e rosa'],
    sunflower_plains: ['Campos dourados', 'maple_gold maple_gold maple_gold ember pearl rose', '', 0, 'golden prairie:4 clear_stone:10', 'ouro e ambar'],
    meadow: ['Campos alpinos', 'pearl pearl lilac azure rose maple_gold', '', 0, 'meadow flower_ivory:3 flower_lilac:3 high_stone:4', 'marfim e violeta alpino'],
    swamp: ['Pântano místico', 'amethyst ink ink teal azure magenta lilac', 'minecraft:swamp_oak willow_0', 2, 'wet_floor bank:2 mirror:2 silk:4 shade_lantern:12 swamp_log:8', 'violeta sombrio e turquesa'],
    mangrove_swamp: ['Mangue arcano', 'magenta magenta maple_red ink amethyst magenta teal ember', 'minecraft:mangrove minecraft:tall_mangrove', 1, 'mangrove_floor bank:2 mirror:2 silk:3 roots:4 swamp_log:9', 'vinho e agua fria'],
    river: ['Corredor de marfim', 'rose pearl azure lilac', '', 0, 'bank mirror:2 coast_stone:9', 'marfim e ciano'],
    frozen_river: ['Corredor de gelo', 'pearl azure teal', '', 0, 'cold_stone:5 glacier_floor:6', 'azul e prata'],
    jungle: ['Selva arcana', 'magenta maple_red amethyst magenta ember azure rose teal', 'minecraft:jungle_tree minecraft:mega_jungle_tree minecraft:jungle_tree', 2, 'jungle_floor silk:2 roots:4 jungle_log:7 dark_stone:7 bank:4', 'magenta tropical e cobre'],
    sparse_jungle: ['Selva aberta', 'ember maple_gold maple_red rose magenta amethyst', 'minecraft:jungle_tree minecraft:jungle_bush', 1, 'savanna_floor jungle_floor:2 coast_stone:7 jungle_log:12', 'cobre tropical'],
    bamboo_jungle: ['Selva de bambu', 'maple_gold pearl teal azure magenta pearl', 'minecraft:jungle_tree', 1, 'bamboo_floor jungle_floor:3 silk:4 roots:3', 'marfim e safira'],
    savanna: ['Savana dourada', 'maple_gold maple_gold maple_gold ember ember maple_red pearl', 'minecraft:acacia', 1, 'savanna_floor hot_stone:5 acacia_log:12', 'ambar e ouro'],
    savanna_plateau: ['Planalto de cobre', 'ember ember maple_gold maple_red maple_gold pearl', 'minecraft:acacia', 1, 'savanna_floor mesa_floor:3 hot_stone:3', 'cobre e marfim'],
    windswept_savanna: ['Savana dos ventos', 'maple_red ember maple_gold pearl', '', 0, 'savanna_floor:2 mesa_stone:4', 'cobre seco'],
    desert: ['Deserto de âmbar', 'maple_gold ember pearl', '', 0, 'hot_stone:2 clear_stone:7', 'ambar mineral'],
    badlands: ['Terras de rubi', 'maple_red ember maple_gold pearl', '', 0, 'mesa_stone:2 hot_stone:5', 'rubi e terracota'],
    wooded_badlands: ['Bosque de cobre', 'ember ember maple_gold maple_red rose pearl', 'maple_0 minecraft:oak', 1, 'mesa_stone:3 mesa_floor:2 roots:6', 'cobre sobre terracota'],
    eroded_badlands: ['Torres de rubi', 'maple_red ember pearl', '', 0, 'mesa_stone:2', 'rubi mineral'],
    windswept_hills: ['Colinas de prata', 'pearl azure lilac', '', 0, 'high_stone:2 meadow:4', 'lilas e prata'],
    windswept_gravelly_hills: ['Colinas de ardósia', 'azure lilac pearl', '', 0, 'coast_stone:2 cold_stone:7', 'ardosia e ciano'],
    windswept_forest: ['Bosque dos ventos', 'azure azure lilac pearl amethyst teal', 'scots_pine_0 natural_oak_0', 1, 'glacier_floor:2 high_stone:3 pine_log:9', 'safira e marfim'],
    snowy_slopes: ['Encosta glacial', 'pearl azure lilac', '', 0, 'high_stone:3 cold_stone:5', 'branco e prata'],
    frozen_peaks: ['Picos de safira', 'pearl azure teal', '', 0, 'cold_stone:4', 'safira glacial'],
    jagged_peaks: ['Picos de marfim', 'pearl pearl azure', '', 0, 'high_stone:3', 'marfim mineral'],
    stony_peaks: ['Picos de ametista', 'amethyst lilac pearl', '', 0, 'coast_stone:2 violet_stone:4', 'violeta mineral'],
    mushroom_fields: ['Reino dos fungos', 'amethyst rose azure teal', '', 0, 'fungus_floor shade_lantern:5 violet_stone:5', 'violeta, rosa e ciano'],
    beach: ['Costa de marfim', 'pearl maple_gold rose', '', 0, 'coast_stone:4 shore_floor:5 mirror:5', 'areia e marfim'],
    snowy_beach: ['Costa de prata', 'pearl azure lilac', '', 0, 'cold_stone:4 coast_stone:6', 'prata e gelo'],
    stony_shore: ['Costa de ardósia', 'azure pearl lilac', '', 0, 'coast_stone:2 high_stone:3', 'ardosia e branco']
};

for (const [name,[habitat, tries, spread, names]] of Object.entries(groups)) {
    const entries = Array.isArray(names) ? names : names.split(' ');
    const palette = [...new Set(entries)].map(name => ({
        data: {Name: feature(name)}, weight: entries.filter(entry => entry === name).length
    }));
    write(data + 'worldgen/configured_feature/w005_' + name + '.json', {type: toe + 'surface_decoration',
        config: {habitat, tries, spread, palette: {type: mc + 'weighted_state_provider', entries: palette}}});
}
const english = read('assets/towerofentropy/lang/en_us.json');
const portuguese = read('assets/towerofentropy/lang/pt_br.json');
for (const [name,[identity, colors, trees, attempts, details, atmosphere]] of Object.entries(profiles)) {
    write('data/minecraft/towerofentropy/environment_profile/' + name + '.json', {
        identity: name, colors: colors.split(' '),
        trees: trees ? trees.split(' ').map(feature) : [], tree_attempts: attempts,
        details: details.split(' ').map(spec => {
            const [group, chance] = spec.split(':');
            if (!Object.hasOwn(groups, group) && !Object.hasOwn(edges, group)) throw Error(group);
            return {feature: toe + (edges[group] || 'w005_' + group), chance: Number(chance || 1)};
        }),
        atmosphere
    });
    portuguese['profile.towerofentropy.' + name] = identity;
    english['profile.towerofentropy.' + name] = name.split('_').map(word => word[0].toUpperCase() + word.slice(1)).join(' ');
}
const translations = {
    'generator.towerofentropy.biomes_reforged': ['Tower of Entropy — Biomes Reforged (W005)', 'Tower of Entropy — Biomas Reformulados (W005)'],
    'commands.towerofentropy.biome_gallery.list': ['Environmental profiles: %s', 'Perfis ambientais: %s'],
    'commands.towerofentropy.biome_gallery.missing': ['Biome %s was not found within the search radius.', 'Bioma %s fora do raio de busca.'],
    'commands.towerofentropy.biome_gallery.visit': ['%s (%s). Visit with %s', '%s (%s). Visite com %s'],
    'commands.towerofentropy.biome_gallery.sample': ['%s: %s groups at %s %s %s.', '%s: %s grupos em %s %s %s.'],
    'block.towerofentropy.sapphire_lantern_cap': ['Sapphire Lantern Cap', 'Cogumelo-lanterna de safira']
};
for (const [key,[en,pt]] of Object.entries(translations)) {
    english[key] = en;
    portuguese[key] = pt;
}
write('assets/towerofentropy/lang/en_us.json', english);
write('assets/towerofentropy/lang/pt_br.json', portuguese);
write('assets/towerofentropy/blockstates/' + cap + '.json', {variants: {'': {model: toe + 'block/azure_cap'}}});
write('assets/towerofentropy/models/item/' + cap + '.json', {parent: toe + 'item/azure_cap'});
write(data + 'loot_tables/blocks/' + cap + '.json', {type: mc + 'block', pools: [{rolls: 1,
    entries: [{type: mc + 'item', name: toe + cap}], conditions: [{condition: mc + 'survives_explosion'}]}]});
const base = data + 'worldgen/';
const preset = read(base + 'world_preset/flora_geology.json');
preset.dimensions[mc + 'overworld'].generator.settings = toe + 'biomes_reforged';
write(base + 'world_preset/biomes_reforged.json', preset);
write(base + 'noise_settings/biomes_reforged.json', fs.readFileSync(path.join(root, base + 'noise_settings/flora_geology.json')));
const tag = 'data/minecraft/tags/worldgen/world_preset/normal.json';
const normal = read(tag);
if (!normal.values.includes(toe + 'biomes_reforged')) normal.values.push(toe + 'biomes_reforged');
write(tag, normal);
write(data + 'tags/worldgen/biome/environment_profiles.json', {replace: false, values: Object.keys(profiles).map(id => mc + id)});
write(base + 'configured_feature/environment_composition.json', {type: toe + 'environment_composition', config: {}});
write(base + 'placed_feature/environment_composition.json', {feature: toe + 'environment_composition', placement: []});
write(data + 'forge/biome_modifier/environment_composition.json', {type: 'forge:add_features',
    biomes: '#' + toe + 'environment_profiles', features: toe + 'environment_composition', step: 'top_layer_modification'});
console.log('W005 profiles:', Object.keys(profiles).length);
