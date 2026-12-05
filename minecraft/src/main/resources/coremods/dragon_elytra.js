var ASM = Java.type('net.minecraftforge.coremod.api.ASMAPI');
var Op = Java.type('org.objectweb.asm.Opcodes');
var Method = Java.type('org.objectweb.asm.tree.MethodInsnNode');

function initializeCoreMod() {
    return {
        dragon_elytra_texture: {
            target: {type: 'CLASS', name: 'net.minecraft.client.renderer.entity.layers.ElytraLayer'},
            transformer: function(layer) {
                var player = 'net/minecraft/client/player/AbstractClientPlayer';
                var hooks = 'com/towerofentropy/client/DragonElytraPack';
                var elytra = ASM.mapMethod('m_108562_');
                var cape = ASM.mapMethod('m_108555_');
                for (var i = 0; i < layer.methods.size(); i++) {
                    var method = layer.methods.get(i);
                    var insns = method.instructions.toArray();
                    for (var j = 0; j < insns.length; j++) {
                        var node = insns[j];
                        if (node.getOpcode() !== Op.INVOKEVIRTUAL || node.owner !== player || node.desc !== '()Z') continue;
                        if (node.name === elytra || node.name === cape) {
                            method.instructions.set(node,new Method(Op.INVOKESTATIC,hooks,
                                node.name === elytra ? 'usePlayerElytra' : 'usePlayerCape','(L' + player + ';)Z',false));
                        }
                    }
                }
                return layer;
            }
        }
    };
}
