var ASM = Java.type('net.minecraftforge.coremod.api.ASMAPI');
var Op = Java.type('org.objectweb.asm.Opcodes');
var Insn = Java.type('org.objectweb.asm.tree.InsnNode');
var IntInsn = Java.type('org.objectweb.asm.tree.IntInsnNode');
var MethodInsn = Java.type('org.objectweb.asm.tree.MethodInsnNode');
var VarInsn = Java.type('org.objectweb.asm.tree.VarInsnNode');
var InsnList = Java.type('org.objectweb.asm.tree.InsnList');
var Inventory = 'net/minecraft/world/entity/player/Inventory';
var Hook = 'com/towerofentropy/inventory/QuickSlots';
var Backpack = 'com/towerofentropy/inventory/BackpackSlot';

function scopedLimits(methods, limits) {
    for (var srg in limits) {
        var target = ASM.mapMethod(srg);
        var matches = 0;
        for (var i = 0; i < methods.size(); i++) {
            var method = methods.get(i);
            if (method.name !== target) continue;
            var instructions = method.instructions.toArray();
            for (var j = 0; j < instructions.length; j++) {
                var node = instructions[j];
                if (node.getOpcode() === Op.BIPUSH && node.operand === 9) {
                    method.instructions.set(node, new IntInsn(Op.BIPUSH, 5));
                    matches++;
                }
            }
        }
        if (matches !== limits[srg]) throw new Error('Unexpected quick slot limit in ' + target + ': ' + matches);
    }
}

function initializeCoreMod() {
    return {
        'quick_inventory': {
            'target': { 'type': 'CLASS', 'name': 'net.minecraft.world.entity.player.Inventory' },
            'transformer': function (node) {
                scopedLimits(node.methods, { m_36059_: 1, m_36045_: 1, m_36065_: 4, m_35988_: 3 });
                var free = ASM.mapMethod('m_36062_');
                var merge = ASM.mapMethod('m_36050_');
                var returns = 0;
                for (var i = 0; i < node.methods.size(); i++) {
                    var method = node.methods.get(i);
                    if (method.name === free) {
                        method.instructions.clear();
                        method.tryCatchBlocks.clear();
                        if (method.localVariables !== null) method.localVariables.clear();
                        method.instructions.add(new VarInsn(Op.ALOAD,0));
                        method.instructions.add(new MethodInsn(Op.INVOKESTATIC,Backpack,'freeOrdinarySlot',
                            '(L'+Inventory+';)I',false));
                        method.instructions.add(new Insn(Op.IRETURN));
                        continue;
                    }
                    if (method.name !== merge) continue;
                    var instructions = method.instructions.toArray();
                    for (var j = 0; j < instructions.length; j++) {
                        var statement = instructions[j];
                        if (statement.getOpcode() !== Op.IRETURN) continue;
                        method.instructions.insertBefore(statement,
                            new MethodInsn(Op.INVOKESTATIC, Backpack, 'ordinary', '(I)I', false));
                        returns++;
                    }
                }
                if (returns !== 4) throw new Error('Expected four inventory merge returns, got ' + returns);
                return node;
            }
        },
        'backpack_slot_filter': {
            'target': { 'type': 'METHOD', 'class': 'net.minecraft.world.inventory.Slot',
                        'methodName': 'm_5857_', 'methodDesc': '(Lnet/minecraft/world/item/ItemStack;)Z' },
            'transformer': function (method) {
                var code = method.instructions.toArray();
                for (var i = 0; i < code.length; i++) {
                    var statement = code[i];
                    if (statement.getOpcode() !== Op.ICONST_1) continue;
                    var call = new InsnList();
                    call.add(new VarInsn(Op.ALOAD, 0));
                    call.add(new VarInsn(Op.ALOAD, 1));
                    call.add(new MethodInsn(Op.INVOKESTATIC, Backpack, 'mayPlace',
                        '(Lnet/minecraft/world/inventory/Slot;Lnet/minecraft/world/item/ItemStack;)Z', false));
                    method.instructions.insertBefore(statement, call);
                    method.instructions.remove(statement);
                    return method;
                }
                throw new Error('Expected default Slot.mayPlace result');
            }
        },
        'quick_keys': {
            'target': { 'type': 'METHOD', 'class': 'net.minecraft.client.Minecraft',
                        'methodName': 'm_91279_', 'methodDesc': '()V' },
            'transformer': function (method) {
                var selected = ASM.mapField('f_35977_');
                var matches = 0;
                var instructions = method.instructions.toArray();
                for (var i = 0; i < instructions.length; i++) {
                    var node = instructions[i];
                    if (node.getOpcode() === Op.PUTFIELD && node.owner === Inventory && node.name === selected) {
                        method.instructions.set(node, new MethodInsn(Op.INVOKESTATIC, Hook, 'select', '(L' + Inventory + ';I)V', false));
                        matches++;
                    }
                }
                if (matches !== 1) throw new Error('Expected one native hotbar selection');
                return method;
            }
        },
        'quick_container_keys': {
            'target': { 'type': 'CLASS', 'name': 'net.minecraft.client.gui.screens.inventory.AbstractContainerScreen' },
            'transformer': function (node) {
                scopedLimits(node.methods, { m_97762_: 1, m_97805_: 1 });
                return node;
            }
        },
        'arcane_recipe_book_width': {
            'target': { 'type': 'METHOD', 'class': 'net.minecraft.client.gui.screens.inventory.InventoryScreen',
                        'methodName': 'm_7856_', 'methodDesc': '()V' },
            'transformer': function (method) {
                var matches = 0;
                var instructions = method.instructions.toArray();
                for (var i = 0; i < instructions.length; i++) {
                    var node = instructions[i];
                    if (node.getOpcode() === Op.SIPUSH && node.operand === 379) {
                        method.instructions.insertBefore(node, new VarInsn(Op.ALOAD, 0));
                        method.instructions.set(node, new MethodInsn(Op.INVOKESTATIC,
                            'com/towerofentropy/client/ui/ArcaneInventory', 'recipeThreshold',
                            '(Lnet/minecraft/client/gui/screens/inventory/InventoryScreen;)I', false));
                        matches++;
                    }
                }
                if (matches !== 1) throw new Error('Expected one inventory recipe book width threshold');
                return method;
            }
        }
    };
}
