var ASMAPI = Java.type('net.minecraftforge.coremod.api.ASMAPI');
var Opcodes = Java.type('org.objectweb.asm.Opcodes');
var MethodInsnNode = Java.type('org.objectweb.asm.tree.MethodInsnNode');
var InsnList = Java.type('org.objectweb.asm.tree.InsnList');
var VarInsnNode = Java.type('org.objectweb.asm.tree.VarInsnNode');
var LabelNode = Java.type('org.objectweb.asm.tree.LabelNode');
var JumpInsnNode = Java.type('org.objectweb.asm.tree.JumpInsnNode');
var InsnNode = Java.type('org.objectweb.asm.tree.InsnNode');
var player = 'net/minecraft/client/player/AbstractClientPlayer';
var living = 'net/minecraft/world/entity/LivingEntity';
var arm = 'Lnet/minecraft/world/entity/HumanoidArm;';
var stack = 'Lnet/minecraft/world/item/ItemStack;';
var pose = 'Lcom/mojang/blaze3d/vertex/PoseStack;';
var buffer = 'Lnet/minecraft/client/renderer/MultiBufferSource;';
var hook = 'com/towerofentropy/client/BowVisual';

function replaceArm(owner, name, expected) {
    return function(method) {
        var count = 0;
        var nodes = method.instructions.toArray();
        for (var i = 0; i < nodes.length; i++) {
            var call = nodes[i];
            if (call.getOpcode() !== Opcodes.INVOKEVIRTUAL || call.owner !== owner
                    || call.name !== ASMAPI.mapMethod('m_5737_') || call.desc !== '()'+arm) continue;
            method.instructions.set(call,new MethodInsnNode(Opcodes.INVOKESTATIC,hook,name,'(L'+owner+';)'+arm,false));
            count++;
        }
        if (count !== expected) throw new Error('Unexpected visual arm lookup count: '+count);
        return method;
    };
}

function initializeCoreMod() {
    return {
        'first_person_bow_arm': {
            'target': {'type':'METHOD','class':'net.minecraft.client.renderer.ItemInHandRenderer','methodName':'m_109371_',
                'methodDesc':'(L'+player+';FFLnet/minecraft/world/InteractionHand;F'+stack+'F'+pose+buffer+'I)V'},
            'transformer': replaceArm(player,'firstPersonMainArm',2)
        },
        'vanilla_bow_pose': {
            'target': {'type':'METHOD','class':'net.minecraft.client.renderer.entity.player.PlayerRenderer',
                'methodName':'m_117818_','methodDesc':'(L'+player+';)V'},
            'transformer': replaceArm(player,'firstPersonMainArm',1)
        },
        'vanilla_bow_attachment': {
            'target': {'type':'METHOD','class':'net.minecraft.client.renderer.entity.layers.ItemInHandLayer',
                'methodName':'m_6494_','methodDesc':'('+pose+buffer+'IL'+living+';FFFFFF)V'},
            'transformer': replaceArm(living,'layerMainArm',1)
        },
        'vanilla_bow_clear_offhand': {
            'target': {'type':'METHOD','class':'net.minecraft.client.renderer.entity.layers.ItemInHandLayer',
                'methodName':'m_117184_','methodDesc':'(L'+living+';'+stack+'Lnet/minecraft/world/item/ItemDisplayContext;'+arm+pose+buffer+'I)V'},
            'transformer': function(method) {
                var code = new InsnList();
                var keep = new LabelNode();
                code.add(new VarInsnNode(Opcodes.ALOAD,1));
                code.add(new VarInsnNode(Opcodes.ALOAD,2));
                code.add(new VarInsnNode(Opcodes.ALOAD,4));
                code.add(new MethodInsnNode(Opcodes.INVOKESTATIC,hook,'hideLayer','(L'+living+';'+stack+arm+')Z',false));
                code.add(new JumpInsnNode(Opcodes.IFEQ,keep));
                code.add(new InsnNode(Opcodes.RETURN));
                code.add(keep);
                method.instructions.insert(code);
                return method;
            }
        }
    };
}
