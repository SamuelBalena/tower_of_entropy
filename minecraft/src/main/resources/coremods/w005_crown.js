var ASMAPI = Java.type('net.minecraftforge.coremod.api.ASMAPI');
var Opcodes = Java.type('org.objectweb.asm.Opcodes');
var InsnList = Java.type('org.objectweb.asm.tree.InsnList');
var VarInsnNode = Java.type('org.objectweb.asm.tree.VarInsnNode');
var MethodInsnNode = Java.type('org.objectweb.asm.tree.MethodInsnNode');

function initializeCoreMod() {
    return {
        w005Crown: {
            target: {type: 'CLASS', name: 'net.minecraft.world.level.levelgen.feature.TreeFeature'},
            transformer: function (node) {
                var context = 'Lnet/minecraft/world/level/levelgen/feature/FeaturePlaceContext;';
                var mapped = ASMAPI.mapMethod('m_142674_');
                for (var i = 0; i < node.methods.size(); i++) {
                    var method = node.methods.get(i);
                    if ((method.name !== mapped && method.name !== 'place') || method.desc !== '(' + context + ')Z') continue;
                    var code = new InsnList();
                    code.add(new VarInsnNode(Opcodes.ALOAD, 1));
                    code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, 'com/towerofentropy/world/ReforgedBiomes',
                        'colorTree', '(' + context + ')' + context, false));
                    code.add(new VarInsnNode(Opcodes.ASTORE, 1));
                    method.instructions.insert(code);
                    return node;
                }
                throw new Error('W005 could not find TreeFeature.place');
            }
        }
    };
}
