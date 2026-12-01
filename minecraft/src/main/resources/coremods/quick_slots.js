var ASM = Java.type('net.minecraftforge.coremod.api.ASMAPI');
var Op = Java.type('org.objectweb.asm.Opcodes');
var IntInsn = Java.type('org.objectweb.asm.tree.IntInsnNode');
var MethodInsn = Java.type('org.objectweb.asm.tree.MethodInsnNode');
var VarInsn = Java.type('org.objectweb.asm.tree.VarInsnNode');
var Inventory = 'net/minecraft/world/entity/player/Inventory';
var Hook = 'com/towerofentropy/inventory/QuickSlots';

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
                return node;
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
