var Op = Java.type('org.objectweb.asm.Opcodes');
var InsnList = Java.type('org.objectweb.asm.tree.InsnList');
var VarInsnNode = Java.type('org.objectweb.asm.tree.VarInsnNode');
var MethodInsnNode = Java.type('org.objectweb.asm.tree.MethodInsnNode');
var ASM = Java.type('net.minecraftforge.coremod.api.ASMAPI');

function initializeCoreMod() {
    return {
        temporary_dimension_seed: {
            target: {type: 'CLASS', name: 'net.minecraft.server.level.ServerLevel'},
            transformer: function(level) {
                var descriptor = '(Lnet/minecraft/server/MinecraftServer;Ljava/util/concurrent/Executor;'
                    + 'Lnet/minecraft/world/level/storage/LevelStorageSource$LevelStorageAccess;'
                    + 'Lnet/minecraft/world/level/storage/ServerLevelData;Lnet/minecraft/resources/ResourceKey;'
                    + 'Lnet/minecraft/world/level/dimension/LevelStem;'
                    + 'Lnet/minecraft/server/level/progress/ChunkProgressListener;ZJLjava/util/List;Z'
                    + 'Lnet/minecraft/world/RandomSequences;)V';
                var methods = level.methods.toArray();
                var constructorPatched = false;
                var getterPatched = false;
                for (var i = 0; i < methods.length; i++) {
                    var method = methods[i];
                    if (method.name === ASM.mapMethod('m_7328_') && method.desc === '()J') {
                        var instructions = method.instructions.toArray();
                        for (var j = 0; j < instructions.length; j++) {
                            if (instructions[j].getOpcode() !== Op.LRETURN) continue;
                            var call = new InsnList();
                            call.add(new VarInsnNode(Op.ALOAD, 0));
                            call.add(new MethodInsnNode(Op.INVOKESTATIC, 'com/towerofentropy/dimensions/InfiniverseBackend',
                                'worldSeed', '(JLnet/minecraft/server/level/ServerLevel;)J', false));
                            method.instructions.insertBefore(instructions[j], call);
                            getterPatched = true;
                        }
                    }
                    if (method.name !== '<init>' || method.desc !== descriptor) continue;
                    var hook = new InsnList();
                    hook.add(new VarInsnNode(Op.LLOAD, 9));
                    hook.add(new VarInsnNode(Op.ALOAD, 5));
                    hook.add(new MethodInsnNode(Op.INVOKESTATIC, 'com/towerofentropy/dimensions/InfiniverseBackend',
                        'biomeSeed', '(JLnet/minecraft/resources/ResourceKey;)J', false));
                    hook.add(new VarInsnNode(Op.LSTORE, 9));
                    method.instructions.insert(hook);
                    constructorPatched = true;
                }
                if (!constructorPatched || !getterPatched) throw new Error('Expected the Forge 1.20.1 ServerLevel seed paths');
                return level;
            }
        }
    };
}
