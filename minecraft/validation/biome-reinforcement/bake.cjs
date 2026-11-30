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


const root = path.resolve(__dirname, '../../src/main/resources');
const mod = 'towerofentropy:';
const assets = 'assets/towerofentropy/';
const data = 'data/towerofentropy/';
function read(file) {
    return JSON.parse(fs.readFileSync(path.join(root, file), 'utf8'));
}
function write(file, value) {
    const output = path.join(root, file);
    fs.mkdirSync(path.dirname(output), {recursive: true});
    fs.writeFileSync(output, Buffer.isBuffer(value) ? value : JSON.stringify(value, null, 2) + '\n');
}
const rgb = s => s.match(/../g).map(c => parseInt(c, 16));
const blend = (a,b,t) => a.map((v,i)=>v+(b[i]-v)*t);
const noise = (x,y) => (((Math.imul(x+13,820109) ^ Math.imul(y+71,3255031)) >>> 4) % 101) / 100;

const flora = {
    moonbell: ['Moonbell','Campânula de luar','f9e4f8','89609b',0],
    gloam_bonnet: ['Gloam Bonnet','Cogumelo do crepúsculo','64bcec','352b75',1],
    rime_bloom: ['Rime Bloom','Flor de geada','d5f8ff','547cac',2],
    jade_spire: ['Jade Spire','Espiga de jade','72efca','285c68',3],
    suncrest: ['Suncrest','Crista solar','ffd35b','a75636',4],
    jade_curtain: ['Jade Curtain','Cortina de jade','6dbf9e','3c536e',5]
};
const geology = {
    moon_outcrop: ['Moonstone Outcrop','Afloramento de pedra lunar','d7cadc','706582','f5dfef'],
    gloam_outcrop: ['Gloam Outcrop','Afloramento crepuscular','615777','302b46','a386d8'],
    rime_outcrop: ['Rime Outcrop','Afloramento glacial','9dc7df','435e82','b7f0ff'],
    mire_outcrop: ['Mire Outcrop','Afloramento do brejo','647f72','293e43','7dd5ba'],
    cinder_outcrop: ['Cinder Outcrop','Afloramento de brasa','bc7852','674441','ffbe71']
};
const en=read(assets+'lang/en_us.json'), pt=read(assets+'lang/pt_br.json');
function labels(id, english, portuguese) {
    en['block.towerofentropy.'+id]=english;
    pt['block.towerofentropy.'+id]=portuguese;
}
function resources(id, model, item) {
    write(assets+'models/block/'+id+'.json',model);
    write(assets+'models/item/'+id+'.json',item);
    write(assets+'blockstates/'+id+'.json',{variants:{'':{model:mod+'block/'+id}}});
    write(data+'loot_tables/blocks/'+id+'.json',{type:'minecraft:block',pools:[{rolls:1,
        entries:[{type:'minecraft:item',name:mod+id}],conditions:[{condition:'minecraft:survives_explosion'}]}]});
}
for(const [id,[english,portuguese,local,shade,type]] of Object.entries(flora)){
    labels(id,english,portuguese);
    const asset=mod+'block/'+id, light=rgb(local), dark=rgb(shade), stalk=blend(dark,[119,138,109],0.42);
    write(assets+'textures/block/'+id+'.png',png(16,16,(x,y)=>{
        const lean=Math.sin((15-y)*0.11)*1.1;
        const dx=x-7.5-lean, n=noise(x,y);
        const paint=(c,a=0.21)=>[...blend(c,dark,a+n*0.24),255];
        if(type===5){
            const spine=x-7.5-Math.sin(y*0.53)*1.6;
            if(Math.abs(spine)<0.95 || (y<14&&y%4!==3&&Math.abs(spine-(y%8<4?1:-1)*2.2)<1.7)){
                return paint(y%4===1?rgb('b5edbb'):light);
            }
        } else if(type===1){
            const cap=(dx/6.2)**2+((y-6.5)/4.6)**2;
            if(cap<1&&y<=9) return paint(n>0.83?rgb('d9f6f9'):(y===9?dark:light),0.08);
            if(y>=8&&Math.abs(dx)<1.7+(y===15?0.9:0))return paint(rgb('afbbda'));
        } else {
            const dy=y-(type===2?4.5:5);
            const a=Math.atan2(dy,dx);
            const radius=type===3?2.5+Math.max(0,y-4)*0.22:4.5+Math.cos(a*(type===4?7:5))*1.4;
            const distance=Math.hypot(dx,dy*(type===3?0.64:1));
            if(distance<radius) return paint(distance<1.35?rgb('fff0a2'):light,0.03);
            if(y>6&&(Math.abs(dx)<0.9||(y>10&&y<15&&Math.abs(dx-(y-12)*2.4)<1.4))) return paint(stalk);
            if(type===3&&y>6&&y<12&&Math.abs(dx)<4.1-y*0.22&&y%3!==1)return paint(light);
        }
        return [0,0,0,0];
    }));
    resources(id,{parent:'minecraft:block/cross',render_type:'minecraft:cutout',textures:{cross:asset,particle:asset}},
        {parent:'minecraft:item/generated',textures:{layer0:asset}});
}
const faces=['north','east','south','west','up','down'];
function rock(from,to,texture,angle=0,axis='y'){
    const out={from,to,faces:Object.fromEntries(faces.map(side=>[side,{uv:[0,0,16,16],texture}]))};
    if(angle)out.rotation={origin:from.map((p,i)=>(p+to[i])/2),axis,angle};
    return out;
}
for(const [i,[id,[english,portuguese,local,shade,highlight]]] of Object.entries(geology).entries()){
    labels(id,english,portuguese);
    const asset=mod+'block/'+id, light=rgb(local), dark=rgb(shade), accent=rgb(highlight);
    write(assets+'textures/block/'+id+'.png',png(16,16,(x,y)=>{
        const fault=(x-y*0.7+i*3+32)%11<1.4;
        const vein=y===5+(x>>2) || y===11-(x>>2) && noise(x,y)>0.45;
        const stone=blend(dark,light,0.27+noise(x,y)*0.49+Math.sin(y*0.61+x*0.33)*0.12);
        return [...(fault?blend(stone,dark,0.52):vein?blend(stone,accent,0.73):stone),255];
    }));
    const elements=[
        rock([2,0,2.5],[13.5,4.2,13],'#stone',i%2?22.5:-22.5),
        rock([4,3.75,4],[11.8,9+i*0.6,11],'#stone',i%2?-22.5:22.5),
        rock([8,0,8.5],[14,6,14],'#stone',-22.5,'z'),
        rock([2.8,0,4],[6,5.4,8],'#stone',22.5,'z')
    ];
    resources(id,{textures:{stone:asset,particle:asset},elements},{parent:asset});
}
const emerald='emerald_leaves';
labels(emerald,'Emerald Leaves','Folhas de esmeralda');
const leaf=mod+'block/'+emerald;
write(assets+'textures/block/'+emerald+'.png',png(16,16,(x,y)=>{
    const clump=Math.sin(x*0.9+y*0.31)+Math.cos(y*0.8-x*0.29);
    const r=noise(x,y);
    const pigment=blend(rgb('174a4d'),rgb('57aa78'),0.33+0.26*r+0.14*clump);
    return [...pigment,clump<-1.0 && r<0.59?0:255];
}));
write(assets+'models/block/'+emerald+'.json',{parent:'minecraft:block/leaves',
    textures:{all:leaf}, render_type:'minecraft:cutout_mipped'});
write(assets+'models/item/'+emerald+'.json',{parent:leaf});
write(assets+'blockstates/'+emerald+'.json',{variants:{'':{model:leaf}}});
const leafLoot=read(data+'loot_tables/blocks/teal_leaves.json');
leafLoot.pools[0].entries[0].name=mod+emerald;
write(data+'loot_tables/blocks/'+emerald+'.json',leafLoot);
for(const type of ['blocks','items']){
    const file='data/minecraft/tags/'+type+'/leaves.json',tag=read(file);
    if(!tag.values.includes(mod+emerald))tag.values.push(mod+emerald);
    write(file,tag);
}
write(assets+'lang/en_us.json',en);
pt['generator.minecraft.normal'] = 'Tower of Entropy (Padrão)';
pt['generator.towerofentropy.biomes_reforged'] = 'QA / Legado W005';
pt['commands.towerofentropy.world_info'] =
    'Tower of Entropy %s | dimensão %s | instância %s | configuração %s | geografia W001.1 %s | árvores W003 %s | Color Lock %s | flora/geologia W004 %s | perfis W005 %s (%s registrados) | perfil local %s';
write(assets+'lang/pt_br.json',pt);

const themes = {
    light: {plants:['moonbell','moonbell','ivory_comet','rose_thicket','rose_litter','lilac_orchid'],
        mineral:['moon_outcrop','moon_outcrop','pearl_crystal','rose_crystal','slate_pebbles'], rockChance:4},
    shade: {plants:['gloam_bonnet','gloam_bonnet','azure_cap','cyan_cap','violet_fern','violet_moss'],
        mineral:['gloam_outcrop','gloam_outcrop','violet_crystal','azure_crystal','mossy_veilstone'], rockChance:4},
    frost: {plants:['rime_bloom','rime_bloom','azure_spire','violet_fern','ivory_cap'],
        mineral:['rime_outcrop','rime_outcrop','cyan_crystal','pearl_crystal','slate_pebbles'], rockChance:3},
    cool: {plants:['rime_bloom','gloam_bonnet','azure_spire','cyan_cap','violet_fern'],
        mineral:['rime_outcrop','gloam_outcrop','azure_crystal','slate_pebbles'], rockChance:5},
    wet: {plants:['jade_spire','jade_spire','cyan_cap','violet_cap','pearl_sedge','violet_fern'],
        mineral:['mire_outcrop','mire_outcrop','cyan_crystal','mossy_veilstone'], rockChance:4},
    hot: {plants:['suncrest','suncrest','amber_star','amber_tuft','copper_fern'],
        mineral:['cinder_outcrop','cinder_outcrop','rose_crystal','slate_pebbles'], rockChance:4}
};
// Ordered as dominant, principal secondary, complementary secondary, and rare accent.
const profiles = {
    forest:['light','rose pearl lilac'],
    flower_forest:['light','pearl rose lilac maple_gold'],
    birch_forest:['light','pearl rose lilac'],
    old_growth_birch_forest:['light','pearl lilac rose'],
    dark_forest:['shade','ink amethyst azure'],
    cherry_grove:['light','rose pearl lilac'],
    taiga:['cool','azure teal ink pearl'],
    old_growth_pine_taiga:['cool','azure ink teal pearl'],
    old_growth_spruce_taiga:['cool','teal azure emerald pearl'],
    snowy_taiga:['frost','pearl azure teal lilac'],
    grove:['frost','pearl teal azure'],
    snowy_plains:['frost','pearl azure teal'],
    ice_spikes:['frost','pearl teal azure'],
    plains:['light','pearl rose lilac maple_gold'],
    sunflower_plains:['hot','maple_gold ember pearl'],
    meadow:['light','pearl lilac rose'],
    swamp:['wet','teal emerald ink amethyst'],
    mangrove_swamp:['wet','emerald teal ink amethyst'],
    river:['wet','teal pearl rose'],
    frozen_river:['frost','pearl teal azure'],
    jungle:['wet','emerald teal ink amethyst'],
    sparse_jungle:['wet','teal emerald ink'],
    bamboo_jungle:['wet','emerald teal ink'],
    savanna:['hot','maple_gold ember maple_red pearl'],
    savanna_plateau:['hot','maple_gold ember maple_red'],
    windswept_savanna:['hot','ember maple_gold maple_red'],
    desert:['hot','maple_gold ember pearl'],
    badlands:['hot','maple_red ember maple_gold'],
    wooded_badlands:['hot','maple_red ember maple_gold ink'],
    eroded_badlands:['hot','maple_red ember maple_gold'],
    windswept_hills:['cool','azure pearl lilac'],
    windswept_gravelly_hills:['cool','azure teal pearl'],
    windswept_forest:['cool','azure ink pearl'],
    snowy_slopes:['frost','pearl teal azure'],
    frozen_peaks:['frost','pearl azure teal'],
    jagged_peaks:['frost','pearl azure lilac'],
    stony_peaks:['cool','pearl azure amethyst'],
    mushroom_fields:['shade','amethyst ink teal'],
    beach:['light','pearl rose maple_gold'],
    snowy_beach:['frost','pearl teal azure'],
    stony_shore:['cool','azure pearl teal']
};
const worldgen=data+'worldgen/';
function feature(name, habitat, tries, spread, names){
    write(worldgen+'configured_feature/w0052_'+name+'.json',{type:mod+'surface_decoration',config:{
        habitat,tries,spread,palette:{type:'minecraft:weighted_state_provider',entries:[...new Set(names)].map(id=>({
            data:{Name:id.includes(':')?id:mod+id},weight:names.filter(n=>n===id).length
        }))}
    }});
}
for(const [name,t] of Object.entries(themes)){
    feature(name+'_signature','signature',name==='light'?13:10,5,t.plants);
    feature(name+'_outcrops','outcrop',6,3,t.mineral);
}
feature('dry_signature','signature',5,4,['suncrest']);
feature('exposed_signature','signature',4,4,['rime_bloom']);
feature('hot_dry','outcrop',10,3,themes.hot.mineral);
feature('ice_exposed','outcrop',8,3,themes.frost.mineral);
feature('wet_curtain','hanging',9,4,['jade_curtain']);
feature('wet_bank','bank',17,6,['tidal_reed','tidal_reed','pearl_sedge','jade_spire']);
feature('wet_float','water',14,6,['mirror_blossom']);
feature('light_deadwood','deadwood',4,4,['minecraft:birch_log','minecraft:oak_log']);
feature('shade_deadwood','deadwood',4,4,['minecraft:dark_oak_log']);
feature('cool_deadwood','deadwood',4,4,['minecraft:spruce_log']);
feature('wet_deadwood','deadwood',4,4,['minecraft:mangrove_log','minecraft:jungle_log']);
feature('hot_deadwood','deadwood',3,4,['minecraft:acacia_log']);
const exposed = new Set(['desert','badlands','eroded_badlands','ice_spikes','snowy_slopes','stony_peaks',
    'frozen_peaks','jagged_peaks','windswept_gravelly_hills','stony_shore']);
const wooded = new Set(['forest','flower_forest','birch_forest','old_growth_birch_forest','dark_forest','cherry_grove',
    'taiga','old_growth_pine_taiga','old_growth_spruce_taiga','snowy_taiga','swamp','mangrove_swamp',
    'jungle','bamboo_jungle','sparse_jungle','wooded_badlands','savanna','windswept_forest']);
const coast = new Set(['river','swamp','mangrove_swamp','beach','jungle']);
for (const [biome,[theme,raw]] of Object.entries(profiles)){
    const profile=read('data/minecraft/towerofentropy/environment_profile/'+biome+'.json');
    const colors=raw.split(' '), weights=colors.length===4?[12,5,2,1]:[13,5,2];
    profile.colors=colors.flatMap((color,i)=>Array(weights[i]).fill(color));
    const details=profile.details.filter(d=>!/(?:_log|_banks|_pools|_silk|_stone|_talus)$/.test(d.feature));
    const add=(name,chance)=>details.push({feature:mod+'w0052_'+name,chance});
    if(exposed.has(biome)) add(theme==='hot'?'dry_signature':'exposed_signature', theme==='hot'?4:5);
    else add(theme+'_signature', biome==='river'?3:1);
    if(theme==='hot'&&exposed.has(biome))add('hot_dry',2);
    else if(theme==='frost'&&exposed.has(biome))add('ice_exposed',3);
    else add(theme+'_outcrops',themes[theme].rockChance);
    if(theme==='wet')add('wet_curtain',3);
    if(coast.has(biome)){add('wet_bank',2);add('wet_float',2);}
    if(wooded.has(biome))add((theme==='frost'?'cool':theme)+'_deadwood',theme==='shade'||theme==='cool'?6:8);
    profile.details=details;
    write(data+'towerofentropy/environment_profile/reinforced/'+biome+'.json',profile);
}
const noiseDir=worldgen+'noise_settings/';
write(noiseDir+'biomes_reinforced.json',fs.readFileSync(path.join(root,noiseDir+'biomes_reforged.json')));
const normal=read(worldgen+'world_preset/biomes_reforged.json');
normal.dimensions['minecraft:overworld'].generator.settings=mod+'biomes_reinforced';
write(worldgen+'world_preset/biomes_reinforced.json',normal);
console.log('Reinforced profiles:',Object.keys(profiles).length);
