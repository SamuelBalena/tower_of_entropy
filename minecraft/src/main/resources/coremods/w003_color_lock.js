var ASMAPI = Java.type('net.minecraftforge.coremod.api.ASMAPI');
var Opcodes = Java.type('org.objectweb.asm.Opcodes');
var InsnList = Java.type('org.objectweb.asm.tree.InsnList');
var MethodInsnNode = Java.type('org.objectweb.asm.tree.MethodInsnNode');
var VarInsnNode = Java.type('org.objectweb.asm.tree.VarInsnNode');

function initializeCoreMod() {
    return {
        w003ColorLock: {
            target: { type: 'CLASS', name: 'net.minecraft.server.level.WorldGenRegion' },
            transformer: function (node) {
                var setBlock = ASMAPI.mapMethod('m_6933_');
                var args = 'Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;';
                for (var i = 0; i < node.methods.size(); i++) {
                    var method = node.methods.get(i);
                    if ((method.name !== setBlock && method.name !== 'setBlock') || method.desc !== '(' + args + 'II)Z') continue;
                    var instructions = method.instructions.toArray();
                    // The destination chunk is available after ensureCanWrite and getChunk.
                    var destination = null;
                    for (var j = 0; j < instructions.length; j++) {
                        if (instructions[j].getOpcode() === Opcodes.ASTORE && instructions[j].var === 5) {
                            destination = instructions[j];
                            break;
                        }
                    }
                    if (destination === null) throw new Error('W003 Color Lock could not find the destination chunk');
                    var code = new InsnList();
                    code.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    code.add(new VarInsnNode(Opcodes.ALOAD, 1));
                    code.add(new VarInsnNode(Opcodes.ALOAD, 2));
                    code.add(new VarInsnNode(Opcodes.ALOAD, 5));
                    code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, 'com/towerofentropy/world/ForestPalette', 'lockLeaves',
                        '(Lnet/minecraft/server/level/WorldGenRegion;' + args
                        + 'Lnet/minecraft/world/level/chunk/ChunkAccess;)Lnet/minecraft/world/level/block/state/BlockState;', false));
                    code.add(new VarInsnNode(Opcodes.ASTORE, 2));
                    method.instructions.insert(destination, code);
                    return node;
                }
                throw new Error('W003 Color Lock could not find WorldGenRegion.setBlock');
            }
        }
    };
}
