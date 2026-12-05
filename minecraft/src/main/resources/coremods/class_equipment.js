var ASM = Java.type('net.minecraftforge.coremod.api.ASMAPI');
var Opcodes = Java.type('org.objectweb.asm.Opcodes');
var InsnList = Java.type('org.objectweb.asm.tree.InsnList');
var VarInsnNode = Java.type('org.objectweb.asm.tree.VarInsnNode');
var MethodInsnNode = Java.type('org.objectweb.asm.tree.MethodInsnNode');
var FieldInsnNode = Java.type('org.objectweb.asm.tree.FieldInsnNode');

var STACK = 'Lnet/minecraft/world/item/ItemStack;';
var PLAYER = 'Lnet/minecraft/world/entity/player/Player;';
var CONTAINER = 'Lnet/minecraft/world/Container;';
var COMPONENT = 'Lnet/minecraft/network/chat/Component;';
var ARMOR_SLOT = 'Lnet/minecraft/world/entity/EquipmentSlot;';
var HOOK = 'com/towerofentropy/rpg/ClassEquipment';

function target(owner, name, desc, transform) {
    return {target:{type:'METHOD', class:owner, methodName:name, methodDesc:desc}, transformer:transform};
}

function beforeReturn(method, opcode, hook, descriptor, loadArguments) {
    var nodes = method.instructions.toArray();
    for (var i = 0; i < nodes.length; i++) {
        if (nodes[i].getOpcode() !== opcode) continue;
        var instructions = new InsnList();
        loadArguments(instructions);
        instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK, hook, descriptor, false));
        method.instructions.insertBefore(nodes[i], instructions);
    }
    return method;
}

function personalize(method, context) {
    var assemble = ASM.mapMethod('m_5874_');
    var nodes = method.instructions.toArray();
    var count = 0;
    for (var i = 0; i < nodes.length; i++) {
        var call = nodes[i];
        if (call.getOpcode() !== Opcodes.INVOKEINTERFACE || call.name !== assemble
                || call.desc !== '(' + CONTAINER + 'Lnet/minecraft/core/RegistryAccess;)' + STACK) continue;
        var instructions = new InsnList();
        context(instructions);
        instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK, 'personalize',
            '(' + STACK + PLAYER + CONTAINER + ')' + STACK, false));
        method.instructions.insert(call, instructions);
        count++;
    }
    if (count !== 1) throw new Error('Expected exactly one equipment result assembly in ' + method.name);
    return method;
}

function initializeCoreMod() {
    return {
        class_crafting: target('net.minecraft.world.inventory.CraftingMenu', 'm_150546_',
            '(Lnet/minecraft/world/inventory/AbstractContainerMenu;Lnet/minecraft/world/level/Level;' + PLAYER
                + 'Lnet/minecraft/world/inventory/CraftingContainer;Lnet/minecraft/world/inventory/ResultContainer;)V',
            function(method) {
                return personalize(method, function(instructions) {
                    instructions.add(new VarInsnNode(Opcodes.ALOAD, 2));
                    instructions.add(new VarInsnNode(Opcodes.ALOAD, 3));
                });
            }),
        class_smithing: target('net.minecraft.world.inventory.SmithingMenu', 'm_6640_', '()V',
            function(method) {
                return personalize(method, function(instructions) {
                    var combiner = 'net/minecraft/world/inventory/ItemCombinerMenu';
                    instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    instructions.add(new FieldInsnNode(Opcodes.GETFIELD, combiner, ASM.mapField('f_39771_'), PLAYER));
                    instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    instructions.add(new FieldInsnNode(Opcodes.GETFIELD, combiner, ASM.mapField('f_39769_'), CONTAINER));
                });
            }),
        class_effective_slot: target('net.minecraft.world.entity.player.Player', 'm_6844_', '(' + ARMOR_SLOT + ')' + STACK,
            function(method) {
                return beforeReturn(method, Opcodes.ARETURN, 'usableInSlot', '(' + STACK + PLAYER + ARMOR_SLOT + ')' + STACK,
                    function(instructions) {
                        instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                        instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
                    });
            }),
        class_armor_slot: target('net.minecraft.world.inventory.InventoryMenu$1', 'm_5857_', '(' + STACK + ')Z',
            function(method) {
                return beforeReturn(method, Opcodes.IRETURN, 'mayPlace',
                    '(ZLnet/minecraft/world/inventory/Slot;' + STACK + ')Z', function(instructions) {
                        instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                        instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
                    });
            }),
        class_armor_name: target('net.minecraft.world.item.ItemStack', 'm_41786_', '()' + COMPONENT,
            function(method) {
                return beforeReturn(method, Opcodes.ARETURN, 'displayName',
                    '(' + COMPONENT + STACK + ')' + COMPONENT, function(instructions) {
                        instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    });
            })
    };
}
