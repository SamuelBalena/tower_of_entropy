var ASMAPI = Java.type('net.minecraftforge.coremod.api.ASMAPI');
var O = Java.type('org.objectweb.asm.Opcodes');
var Call = Java.type('org.objectweb.asm.tree.MethodInsnNode');
var hook = 'com/towerofentropy/world/OverworldPassiveSpawns';
var spawner = 'net/minecraft/world/level/NaturalSpawner';
var category = 'net/minecraft/world/entity/MobCategory';
var spawnDesc = '(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/chunk/LevelChunk;Lnet/minecraft/world/level/NaturalSpawner$SpawnState;ZZZ)V';

function replace(owner, name, desc, replacement, replacementDesc) {
    return function(method) {
        var count = 0;
        var nodes = method.instructions.toArray();
        for (var i = 0; i < nodes.length; i++) {
            var node = nodes[i];
            if (node.owner !== owner || node.name !== ASMAPI.mapMethod(name) || node.desc !== desc) continue;
            method.instructions.set(node, new Call(O.INVOKESTATIC,hook,replacement,replacementDesc,false));
            count++;
        }
        if (count !== 1) throw new Error('Expected one natural-spawn lookup for ' + name);
        return method;
    };
}

function initializeCoreMod() {
    var cap = replace(category,'m_21608_','()I','cap','(L'+category+';)I');
    return {
        overworldSpawnPass: {
            target: {type:'METHOD',class:'net.minecraft.server.level.ServerChunkCache',methodName:'m_8490_',methodDesc:'()V'},
            transformer: replace(spawner,'m_47029_',spawnDesc,'spawnForChunk',spawnDesc)
        },
        globalPassiveCap: {
            target: {type:'METHOD',class:'net.minecraft.world.level.NaturalSpawner$SpawnState',methodName:'m_186548_',
                methodDesc:'(Lnet/minecraft/world/entity/MobCategory;Lnet/minecraft/world/level/ChunkPos;)Z'},
            transformer: cap
        },
        localPassiveCap: {
            target: {type:'METHOD',class:'net.minecraft.world.level.LocalMobCapCalculator$MobCounts',methodName:'m_186522_',
                methodDesc:'(Lnet/minecraft/world/entity/MobCategory;)Z'},
            transformer: cap
        }
    };
}
