var ASM = Java.type('net.minecraftforge.coremod.api.ASMAPI');
var Opcodes = Java.type('org.objectweb.asm.Opcodes');
var InsnList = Java.type('org.objectweb.asm.tree.InsnList');
var VarInsnNode = Java.type('org.objectweb.asm.tree.VarInsnNode');
var MethodInsnNode = Java.type('org.objectweb.asm.tree.MethodInsnNode');

function initializeCoreMod() {
    var living = 'Lnet/minecraft/world/entity/LivingEntity;';
    var location = 'Lnet/minecraft/resources/ResourceLocation;';
    return {
        regional_mob_textures: {
            target: {type:'METHOD', class:'net.minecraft.client.renderer.entity.LivingEntityRenderer',
                methodName:'m_7225_', methodDesc:'(' + living + 'ZZZ)Lnet/minecraft/client/renderer/RenderType;'},
            transformer: function(method) {
                var calls = method.instructions.toArray();
                for (var i = 0; i < calls.length; i++) {
                    var call = calls[i];
                    if (call.getOpcode() !== Opcodes.INVOKEVIRTUAL || call.name !== ASM.mapMethod('m_5478_')
                            || call.desc !== '(Lnet/minecraft/world/entity/Entity;)' + location) continue;
                    var hook = new InsnList();
                    hook.add(new VarInsnNode(Opcodes.ALOAD, 1));
                    hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, 'com/towerofentropy/client/RegionalMobTextures',
                        'texture', '(' + location + living + ')' + location, false));
                    method.instructions.insert(call, hook);
                    return method;
                }
                throw new Error('Expected base texture lookup in LivingEntityRenderer');
            }
        }
    };
}
