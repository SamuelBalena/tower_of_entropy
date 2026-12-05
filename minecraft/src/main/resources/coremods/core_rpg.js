var ASMAPI = Java.type('net.minecraftforge.coremod.api.ASMAPI');
var Opcodes = Java.type('org.objectweb.asm.Opcodes');
var InsnList = Java.type('org.objectweb.asm.tree.InsnList');
var VarInsnNode = Java.type('org.objectweb.asm.tree.VarInsnNode');
var MethodInsnNode = Java.type('org.objectweb.asm.tree.MethodInsnNode');
var STACK = 'Lnet/minecraft/world/item/ItemStack;';
var PLAYER = 'Lnet/minecraft/world/entity/player/Player;';
var LIVING = 'Lnet/minecraft/world/entity/LivingEntity;';
var LEVEL = 'Lnet/minecraft/world/level/Level;';
var RPG = 'com/towerofentropy/rpg/';

function bow(method) {
    var count = 0;
    var nodes = method.instructions.toArray();
    for (var i = 0; i < nodes.length; i++) {
        var call = nodes[i];
        if (call.getOpcode() !== Opcodes.INVOKEVIRTUAL || call.name !== ASMAPI.mapMethod('m_6298_')
            || call.desc !== '(' + STACK + ')' + STACK) continue;
        method.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, RPG + 'RpgBow',
            'ammunition', '(' + PLAYER + STACK + ')' + STACK, false));
        count++;
    }
    if (count !== 1) throw new Error('Expected one bow ammunition lookup');
    return method;
}

function initializeCoreMod() {
    return {
        'rpg_bow_use': {
            'target': {'type':'METHOD','class':'net.minecraft.world.item.BowItem','methodName':'m_7203_',
                'methodDesc':'(' + LEVEL + PLAYER + 'Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResultHolder;'},
            'transformer': bow
        },
        'rpg_bow_release': {
            'target': {'type':'METHOD','class':'net.minecraft.world.item.BowItem','methodName':'m_5551_',
                'methodDesc':'(' + STACK + LEVEL + LIVING + 'I)V'},
            'transformer': bow
        },
        'rpg_wing_set_damage': {
            'target': {'type':'METHOD','class':'net.minecraft.world.item.ItemStack','methodName':'m_41721_','methodDesc':'(I)V'},
            'transformer': function(method) {
                var hook = new InsnList();
                hook.add(new VarInsnNode(Opcodes.ILOAD, 1));
                hook.add(new VarInsnNode(Opcodes.ALOAD, 0));
                hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, RPG + 'RpgEquipment','wingDamage','(I' + STACK + ')I',false));
                hook.add(new VarInsnNode(Opcodes.ISTORE, 1));
                method.instructions.insert(hook);
                return method;
            }
        },
        'rpg_wing_read_damage': {
            'target': {'type':'METHOD','class':'net.minecraft.world.item.ItemStack','methodName':'m_41773_','methodDesc':'()I'},
            'transformer': function(method) {
                var nodes = method.instructions.toArray();
                for (var i = 0; i < nodes.length; i++) {
                    if (nodes[i].getOpcode() !== Opcodes.IRETURN) continue;
                    var hook = new InsnList();
                    hook.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, RPG + 'RpgEquipment','wingDamage','(I' + STACK + ')I',false));
                    method.instructions.insertBefore(nodes[i], hook);
                }
                return method;
            }
        },
        'rpg_fractional_armor': {
            'target': {'type':'METHOD','class':'net.minecraft.world.entity.LivingEntity',
                'methodName':'m_21161_','methodDesc':'(Lnet/minecraft/world/damagesource/DamageSource;F)F'},
            'transformer': function(method) {
                var nodes = method.instructions.toArray();
                var count = 0;
                for (var i = 0; i < nodes.length - 1; i++) {
                    var call = nodes[i];
                    if (call.getOpcode() !== Opcodes.INVOKEVIRTUAL || call.name !== ASMAPI.mapMethod('m_21230_')
                        || call.desc !== '()I' || nodes[i + 1].getOpcode() !== Opcodes.I2F) continue;
                    method.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, RPG + 'RpgEquipment',
                        'effectiveArmor','(' + LIVING + ')F',false));
                    method.instructions.remove(nodes[i + 1]);
                    count++;
                }
                if (count !== 1) throw new Error('Expected one vanilla armor conversion');
                return method;
            }
        }
    };
}
