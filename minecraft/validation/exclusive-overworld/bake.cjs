const fs = require('node:fs');
const path = require('node:path');
const zlib = require('node:zlib');
const root = path.resolve(__dirname, '../../src/main/resources');
const data = 'data/towerofentropy/';
const assets = 'assets/towerofentropy/';
const worldgen = data + 'worldgen/';
const mod = 'towerofentropy:';
const mc = 'minecraft:';

function read(file) {
    return JSON.parse(fs.readFileSync(path.join(root, file), 'utf8'));
}
function write(file, contents) {
    const dest = path.join(root, file);
    fs.mkdirSync(path.dirname(dest), {recursive: true});
    fs.writeFileSync(dest, Buffer.isBuffer(contents) ? contents : JSON.stringify(contents, null, 2) + '\n');
}
function texture(pixel) {
    function chunk(type, contents) {
        const bytes = Buffer.concat([Buffer.from(type), contents]);
        let crc = -1;
        for (const byte of bytes) {
            crc ^= byte;
            for (let bit = 0; bit < 8; bit++) crc = (crc >>> 1) ^ (crc & 1 ? 0xedb88320 : 0);
        }
        const block = Buffer.alloc(bytes.length + 8);
        block.writeUInt32BE(contents.length);
        bytes.copy(block, 4);
        block.writeUInt32BE((~crc) >>> 0, bytes.length + 4);
        return block;
    }
    const header = Buffer.from([0,0,0,16,0,0,0,16,8,6,0,0,0]);
    const raw = Buffer.alloc(16 * 65);
    for (let y = 0; y < 16; y++) {
        for (let x = 0; x < 16; x++) Buffer.from(pixel(x, y)).copy(raw, y * 65 + 1 + x * 4);
    }
    return Buffer.concat([Buffer.from([137,80,78,71,13,10,26,10]),
        chunk('IHDR', header), chunk('IDAT', zlib.deflateSync(raw)), chunk('IEND', Buffer.alloc(0))]);
}
const rgb = hex => hex.match(/../g).map(value => parseInt(value, 16));
const mix = (a,b,t) => a.map((value, i) => Math.round(value + (b[i]-value)*t));
const grain = (x,y) => ((Math.imul(x+9,71381)^Math.imul(y+37,6287)) >>> 5) % 64 / 63;

const regions = {
    silver_forest: {
        en:'Silver Forest', pt:'Floresta de Prata', trees:['natural_oak_1','scots_pine_1'], attempts:5,
        colors:['pearl','azure','lilac'], plant:['silver_bell','Silver Bell','Sino de prata','edf7ff','496c91'],
        ore:['silverstone','Silverstone','Pedra de prata','c4eaff','526d85'], companion:['ivory_comet','rime_bloom'],
        mineral:['pearl_crystal','moon_outcrop'], climate:[0.28,0.78], tint:['bed9ee','b2d1bb','92c5c8','4895b4']
    },
    crystal_valley: {
        en:'Crystal Valley', pt:'Vale Cristalino', trees:['scots_pine_1','amethyst_1'], attempts:4,
        colors:['azure','teal','pearl'], plant:['crystal_bloom','Crystal Bloom','Flor cristalina','84ffef','376c9d'],
        ore:['crystal_needle','Crystal Needle','Agulha cristalina','65e8f4','204b7f'], companion:['azure_spire','rime_bloom'],
        mineral:['cyan_crystal','rime_outcrop'], climate:[0.32,0.64], tint:['a7cbe1','8dbeae','8bcdcf','377fbc']
    },
    primordial_forest: {
        en:'Primordial Forest', pt:'Floresta Primordial', trees:['ancient_0','ancient_1','willow_1'], attempts:5,
        colors:['emerald','teal','ink'], plant:['elder_fern','Elder Fern','Samambaia ancestral','6cdeac','22504d'],
        ore:['elderstone','Elderstone','Pedra ancestral','527a73','293851'], companion:['violet_fern','jade_spire'],
        mineral:['exposed_roots','mossy_veilstone'], climate:[0.71,0.95], tint:['8faea6','619c72','537841','386764']
    },
    amethyst_grove: {
        en:'Amethyst Grove', pt:'Bosque de Ametista', trees:['amethyst_0','amethyst_1'], attempts:5,
        colors:['amethyst','lilac','azure'], plant:['amethyst_lantern','Amethyst Lantern','Lanterna de ametista','ed9bff','623d90'],
        ore:['amethyst_cluster','Amethyst Cluster','Grupo de ametista','c88df1','452062'], companion:['lilac_orchid','rose_cap'],
        mineral:['violet_crystal','gloam_outcrop'], climate:[0.65,0.75], tint:['c1a8de','9394af','9ea2bd','634aa4']
    },
    enchanted_lakes: {
        en:'Enchanted Lakes', pt:'Lagos Encantados', trees:['willow_0','willow_1'], attempts:5,
        colors:['teal','pearl','emerald'], plant:['lake_sedge','Lake Sedge','Junco lacustre','a0f7dd','266f7c'],
        ore:['lakeglass','Lakeglass','Vidro lacustre','70f7de','326a79'], companion:['pearl_sedge','jade_spire'],
        mineral:['mire_outcrop','cyan_crystal'], climate:[0.78,0.92], tint:['9cceca','66b08f','54a37c','238d99']
    },
    amber_forest: {
        en:'Amber Forest', pt:'Floresta de Âmbar', trees:['maple_0','maple_1'], attempts:5,
        colors:['maple_gold','ember','maple_red'], plant:['amber_orchid','Amber Orchid','Orquídea de âmbar','ffce62','9b472b'],
        ore:['amberstone','Amberstone','Pedra de âmbar','e9a55a','6d342a'], companion:['suncrest','amber_tuft'],
        mineral:['cinder_outcrop','rose_crystal'], climate:[0.89,0.47], tint:['dec0a5','bfab65','b9aa68','538685']
    },
    giant_fungal_valley: {
        en:'Giant Fungal Valley', pt:'Vale dos Fungos Gigantes', trees:['amethyst_1','willow_0'], attempts:3,
        colors:['ink','amethyst','teal'], plant:['lumen_cap','Lumen Cap','Chapéu-lúmen','7df8ef','463487'],
        ore:['sporestone','Sporestone','Pedra de esporos','9294d0','342247'], companion:['gloam_bonnet','azure_cap'],
        mineral:['gloam_outcrop','azure_crystal'], climate:[0.67,0.96], tint:['a4a0d2','75909b','7b79a0','404e9c']
    }
};

const languages = Object.fromEntries(['en_us','pt_br'].map(locale => [locale,read(assets+'lang/'+locale+'.json')]));
function translate(key, en, pt) {
    languages.en_us[key] = en;
    languages.pt_br[key] = pt;
}
function asset(id, model, item = {parent:mod+'block/'+id}) {
    write(assets+'models/block/'+id+'.json', model);
    write(assets+'models/item/'+id+'.json', item);
    write(assets+'blockstates/'+id+'.json', {variants:{'':{model:mod+'block/'+id}}});
    write(data+'loot_tables/blocks/'+id+'.json', {type:'minecraft:block',pools:[{rolls:1,entries:[
        {type:'minecraft:item',name:mod+id}],conditions:[{condition:'minecraft:survives_explosion'}]}]});
}
function plant(description, kind) {
    const [id,en,pt,bright,shade] = description;
    translate('block.'+mod.replace(':','.')+id,en,pt);
    const a = rgb(bright), b = rgb(shade);
    write(assets+'textures/block/'+id+'.png', texture((x,y) => {
        const dx = x - 7.5, d = Math.abs(dx), speckle = grain(x,y);
        const stem = y > 6 && d < 1.3;
        const blades = y > 7 && Math.abs(d - (14-y)*0.9) < 1.0;
        const cap = (dx/6.4)**2 + ((y-6)/3.8)**2 < 1 && y < 9;
        const shape = kind === 6 ? cap || stem : kind === 2 || kind === 4 ? blades || stem ||
            (y > 2 && y < 13 && Math.abs(d - (y-3)*0.45) < 0.8) :
            stem || blades || (dx/4.7)**2 + ((y-5.3)/4.0)**2 < 1.0 + 0.24*Math.cos(dx*2.7);
        return shape ? [...mix(b,a, cap || y < 8 ? 0.64+0.36*speckle : 0.14+0.4*speckle),255] : [0,0,0,0];
    }));
    const image = mod+'block/'+id;
    asset(id,{parent:mc+'block/cross',render_type:mc+'cutout',textures:{cross:image,particle:image}},
        {parent:mc+'item/generated',textures:{layer0:image}});
}
const sides = ['north','east','south','west','up','down'];
function fragment(from,to,angle) {
    const element={from,to,faces:Object.fromEntries(sides.map(side=>[side,{texture:'#mineral'}]))};
    if(angle) element.rotation = {axis:'z',origin:from.map((n,i)=>(n+to[i])/2),angle};
    return element;
}
function stone(description,kind) {
    const [id,en,pt,bright,shade] = description;
    translate('block.towerofentropy.'+id,en,pt);
    const a=rgb(bright), b=rgb(shade);
    write(assets+'textures/block/'+id+'.png', texture((x,y) => {
        const seam=(x*2+y+kind*4)%11<=1;
        return [...mix(b,a,seam?0.88:0.23+0.50*grain(x,y)),255];
    }));
    const needle = [1,3,4].includes(kind);
    const elements=[fragment([1,0,2],[15,4.2,14],0),
        fragment([5,3,5],[10,needle?15:11,11],needle?0:-22.5),
        fragment([9,2.5,7],[13,needle?12:8,12],-22.5),
        fragment([2.5,2.5,4],[6,needle?10:7.5,9],22.5)];
    asset(id,{textures:{mineral:mod+'block/'+id,particle:mod+'block/'+id},elements});
}
function state(name) {return {type:mc+'simple_state_provider',state:{Name:name.includes(':')?name:mod+name}};}
function writeFeature(name, habitat, tries, spread, palette) {
    write(worldgen+'configured_feature/'+name+'.json',{type:mod+'surface_decoration',config:{habitat,tries,spread,
        palette:{type:mc+'weighted_state_provider',entries:[...new Set(palette)].map(id=>({
            data:state(id).state,weight:palette.filter(value=>value===id).length}))}}});
}
const ores=['ore_dirt','ore_gravel','ore_granite_upper','ore_diorite_upper','ore_andesite_upper','ore_coal_upper',
    'ore_coal_lower','ore_iron_upper','ore_iron_middle','ore_iron_small','ore_gold','ore_gold_lower','ore_redstone',
    'ore_redstone_lower','ore_diamond','ore_diamond_large','ore_diamond_buried','ore_lapis','ore_lapis_buried','ore_copper'];
const generation = [
    [], ['lake_lava_underground','lake_lava_surface'], [], ['monster_room','monster_room_deep'], [], [],
    ores, ['glow_lichen'], ['spring_water','spring_lava'], [], ['freeze_top_layer']
];
const spawners={
    creature:[{type:mc+'rabbit',weight:8,minCount:2,maxCount:3},{type:mc+'sheep',weight:10,minCount:2,maxCount:4}],
    ambient:[{type:mc+'bat',weight:10,minCount:2,maxCount:4}],
    monster:['zombie','skeleton','spider','creeper','enderman'].map((name,i)=>({
        type:mc+name,weight:i===4?10:95,minCount:1,maxCount:i===4?2:4}))
};
const color = hex => parseInt(hex,16);
for(const [i,[id,r]] of Object.entries(regions).entries()) {
    translate('biome.towerofentropy.'+id,r.en,r.pt);
    translate('profile.towerofentropy.'+id,r.en,r.pt);
    plant(r.plant,i);
    stone(r.ore,i);
    const plants='w006_'+id+'_floor', rocks='w006_'+id+'_geology';
    writeFeature(plants,'signature',r.attempts===3?13:11,5,[r.plant[0],r.plant[0],...r.companion]);
    writeFeature(rocks,'outcrop',i===1?11:7,4,[r.ore[0],r.ore[0],...r.mineral]);
    const details=[{feature:mod+plants,chance:1},{feature:mod+rocks,chance:i===1?1:3}];
    if (id==='enchanted_lakes') {
        for(const [suffix,chance] of [['wet_bank',1],['wet_float',1],['wet_curtain',2]]) {
            details.push({feature:mod+'w0052_'+suffix,chance});
        }
        writeFeature('w006_lake_sedge','bank',22,6,[r.plant[0],r.plant[0],'tidal_reed']);
        details.push({feature:mod+'w006_lake_sedge',chance:1});
    }
    if(id==='giant_fungal_valley') details.unshift({feature:mod+'w006_giant_fungus',chance:2});
    if(id==='primordial_forest') details.push({feature:mod+'w0052_wet_deadwood',chance:4});
    const trees=r.trees.map((source,n)=>{
        const feature=read(worldgen+'configured_feature/'+source+'.json');
        const config=feature.config;
        config.trunk_placer.base_height += id==='primordial_forest'?3:id==='enchanted_lakes'?1:(n===0?2:1);
        config.foliage_provider=state(r.colors[0]+'_leaves');
        if(id==='silver_forest' && n===0) config.foliage_placer.radius=3;
        if(id==='amber_forest' && n===0) config.foliage_placer.radius=4;
        const key='w006_'+id+'_tree_'+n;
        write(worldgen+'configured_feature/'+key+'.json',feature);
        return mod+key;
    });
    write(data+'towerofentropy/environment_profile/'+id+'.json',{
        identity:id,tree_attempts:r.attempts,trees,atmosphere:id,
        colors:r.colors.flatMap((name,n)=>Array([13,5,2][n]).fill(name)),details
    });
    const [fog,grass,foliage,water]=r.tint.map(color);
    const features=generation.map(step=>step.map(key=>mc+key));
    if(id==='enchanted_lakes') features[9].push(mc+'patch_waterlily',mc+'patch_sugar_cane_swamp');
    write(worldgen+'biome/'+id+'.json',{
        has_precipitation:true,temperature:r.climate[0],downfall:r.climate[1],
        effects:{fog_color:fog,water_color:water,water_fog_color:water,sky_color:color('78a7ff'),
            grass_color:grass,foliage_color:foliage,ambient_mood_sound:{sound:mc+'ambient.cave',
                tick_delay:6000,block_search_extent:8,offset:2}},
        carvers:{air:['cave','cave_extra_underground','canyon'].map(name=>mc+name)},
        features,spawners,spawn_costs:{}
    });
}

translate('block.towerofentropy.lumen_canopy','Lumen Mushroom Cap','Copa do cogumelo-lúmen');
const canopy=mod+'block/lumen_canopy';
write(assets+'textures/block/lumen_canopy.png',texture((x,y) => {
    const spot=(x-5)**2+(y-4)**2<7 || (x-12)**2+(y-11)**2<9 || (x-2)**2+(y-14)**2<3;
    return [...mix(rgb('352171'),rgb(spot?'96ffee':'598ab2'),spot?0.85:0.25+grain(x,y)*0.42),255];
}));
asset('lumen_canopy',{parent:mc+'block/cube_all',textures:{all:canopy}});
write(worldgen+'configured_feature/w006_giant_fungus.json',{type:mc+'huge_red_mushroom',config:{
    cap_provider:state('lumen_canopy'),stem_provider:state(mc+'mushroom_stem'),foliage_radius:3}});

const biomeTags=data+'tags/worldgen/biome/environment_profiles.json';
const tag=read(biomeTags);
tag.values=tag.values.filter(id=>!id.startsWith(mod)).concat(Object.keys(regions).map(id=>mod+id));
write(biomeTags,tag);
write('data/minecraft/tags/worldgen/biome/is_overworld.json',{replace:false,
    values:Object.keys(regions).map(id=>mod+id)});

const legacy=read(worldgen+'world_preset/biomes_reforged.json');
legacy.dimensions[mc+'overworld'].generator.settings=mod+'biomes_reinforced';
write(worldgen+'world_preset/biomes_reinforced.json',legacy);
const tags='data/minecraft/tags/worldgen/world_preset/normal.json';
const presets=read(tags);
if(!presets.values.includes(mod+'biomes_reinforced')) presets.values.push(mod+'biomes_reinforced');
write(tags,presets);

const noise=worldgen+'noise_settings/';
write(noise+'exclusive_overworld.json',fs.readFileSync(path.join(root,noise+'biomes_reinforced.json')));
const generator=legacy.dimensions[mc+'overworld'].generator;
generator.settings=mod+'exclusive_overworld';
generator.biome_source={type:mod+'exclusive_overworld',base:generator.biome_source,
    regions:Object.fromEntries(Object.keys(regions).map(id=>[id,mod+id]))};
write(data+'worldgen/world_preset/exclusive_overworld.json',legacy);
translate('generator.towerofentropy.biomes_reinforced','QA / Legacy W005.2','QA / Legado W005.2');
for(const [locale,entries] of Object.entries(languages)) write(assets+'lang/'+locale+'.json',entries);
console.log('Exclusive Overworld regions:',Object.keys(regions).length);
