var API = Java.type('net.minecraftforge.coremod.api.ASMAPI');
var Op = Java.type('org.objectweb.asm.Opcodes');
var List = Java.type('org.objectweb.asm.tree.InsnList');
var Var = Java.type('org.objectweb.asm.tree.VarInsnNode');
var Insn = Java.type('org.objectweb.asm.tree.InsnNode');
var Method = Java.type('org.objectweb.asm.tree.MethodInsnNode');
var Type = Java.type('org.objectweb.asm.tree.TypeInsnNode');
var Jump = Java.type('org.objectweb.asm.tree.JumpInsnNode');
var Label = Java.type('org.objectweb.asm.tree.LabelNode');
var IntInsn = Java.type('org.objectweb.asm.tree.IntInsnNode');
var Slot = 'net/minecraft/world/inventory/Slot';
var Menu = 'net/minecraft/world/inventory/InventoryMenu';
var Player = 'net/minecraft/world/entity/player/Player';
var Extra = 'com/towerofentropy/inventory/ExtraStorage';

function wings(className, name, desc, hook) {
    return {
        'target': {'type':'METHOD','class':className,'methodName':name,'methodDesc':desc},
        'transformer': function (method) {
            var matches=0;
            var code=method.instructions.toArray();
            for (var i=0;i<code.length;i++) {
                var call=code[i];
                if (call.getOpcode() !== Op.INVOKEVIRTUAL || call.name !== API.mapMethod('m_6844_')) continue;
                method.instructions.set(call,new Method(Op.INVOKESTATIC,'com/towerofentropy/movement/AerialExploration',
                    hook,'(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;',false));
                matches++;
            }
            if (matches !== 1) throw new Error('Expected one Elytra equipment lookup: '+className+' '+matches);
            return method;
        }
    };
}

function initializeCoreMod() {
    return {
        'dry_rocket_boost': {
            'target': {'type':'METHOD','class':'net.minecraft.world.entity.projectile.FireworkRocketEntity',
                'methodName':'m_8119_','methodDesc':'()V'},
            'transformer': function(method) {
                var matches=0, check=API.mapMethod('m_21255_'), code=method.instructions.toArray();
                for(var i=0;i<code.length;i++) {
                    var call=code[i];
                    if(call.getOpcode()!==Op.INVOKEVIRTUAL || call.name!==check || call.desc!=='()Z') continue;
                    method.instructions.set(call,new Method(Op.INVOKESTATIC,'com/towerofentropy/movement/AerialExploration',
                        'canBoost','(Lnet/minecraft/world/entity/LivingEntity;)Z',false));
                    matches++;
                }
                if(matches!==1) throw new Error('Expected one firework flight check');
                return method;
            }
        },
        'arcane_native_slot_positions': {
            'target': {'type':'CLASS', 'name':'net.minecraft.world.inventory.Slot'},
            'transformer': function (node) {
                var x = API.mapField('f_40220_'), y = API.mapField('f_40221_');
                var matched = 0;
                for (var i=0; i<node.fields.size(); i++) {
                    var f=node.fields.get(i);
                    if (f.name === x || f.name === y) { f.access &= ~Op.ACC_FINAL; matched++; }
                }
                if (matched !== 2) throw new Error('Expected two slot coordinates, found '+matched);
                return node;
            }
        },
        'arcane_storage_slots': {
            'target': {'type':'CLASS', 'name':'net.minecraft.world.inventory.InventoryMenu'},
            'transformer': function (node) {
                var matched=0;
                for (var i=0; i<node.methods.size(); i++) {
                    var method=node.methods.get(i);
                    if (method.name !== '<init>' || method.desc !== '(Lnet/minecraft/world/entity/player/Inventory;ZL'+Player+';)V') continue;
                    var code=method.instructions.toArray();
                    for (var j=0; j<code.length; j++) {
                        if (code[j].getOpcode() !== Op.RETURN) continue;
                        var patch=new List();
                        patch.add(new Type(Op.NEW,Extra));
                        patch.add(new Insn(Op.DUP));
                        patch.add(new Var(Op.ALOAD,3));
                        patch.add(new Method(Op.INVOKESPECIAL,Extra,'<init>','(L'+Player+';)V',false));
                        var local=method.maxLocals++;
                        patch.add(new Var(Op.ASTORE,local));
                        for (var n=0; n<4; n++) {
                            patch.add(new Var(Op.ALOAD,0));
                            patch.add(new Var(Op.ALOAD,local));
                            patch.add(new Insn(Op.ICONST_0+n));
                            patch.add(new Method(Op.INVOKEVIRTUAL,Extra,'slot','(I)L'+Slot+';',false));
                            patch.add(new Method(Op.INVOKEVIRTUAL,Menu,API.mapMethod('m_38897_'),'(L'+Slot+';)L'+Slot+';',false));
                            patch.add(new Insn(Op.POP));
                        }
                        method.instructions.insertBefore(code[j],patch);
                        matched++;
                    }
                }
                if (matched !== 1) throw new Error('Expected one player inventory constructor');
                return node;
            }
        },
        'glide_jump_edges': {
            'target': {'type':'METHOD','class':'net.minecraft.client.player.LocalPlayer','methodName':'m_8107_','methodDesc':'()V'},
            'transformer': function(method) {
                var instructions=method.instructions.toArray(), matches=0;
                for (var i=0;i<instructions.length;i++) {
                    var call=instructions[i];
                    if (call.getOpcode()!==Op.INVOKEVIRTUAL || call.name!==API.mapMethod('m_36319_') || call.desc!=='()Z') continue;
                    method.instructions.set(call,new Method(Op.INVOKESTATIC,'com/towerofentropy/client/GlideInput',
                        'skipVanillaStart','(Lnet/minecraft/client/player/LocalPlayer;)Z',false));
                    matches++;
                }
                if (matches!==1) throw new Error('Expected one native local Elytra input call');
                return method;
            }
        },
        'wings_start': wings('net.minecraft.world.entity.player.Player','m_36319_','()Z','flightEquipment'),
        'wings_tick': wings('net.minecraft.world.entity.LivingEntity','m_21323_','()V','flightEquipment'),
        'wings_render': wings('net.minecraft.client.renderer.entity.layers.ElytraLayer','m_6494_',
            '(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V','visibleEquipment'),
        'equipment_quick_move': {
            'target': {'type':'METHOD','class':'net.minecraft.world.inventory.InventoryMenu','methodName':'m_7648_',
                'methodDesc':'(Lnet/minecraft/world/entity/player/Player;I)Lnet/minecraft/world/item/ItemStack;'},
            'transformer': function (method) {
                var code=new List(), vanilla=new Label();
                code.add(new Var(Op.ALOAD,0));
                code.add(new Var(Op.ALOAD,1));
                code.add(new Var(Op.ILOAD,2));
                code.add(new Method(Op.INVOKESTATIC,'com/towerofentropy/inventory/EquipmentSlots','quickMove',
                    '(L'+Menu+';L'+Player+';I)Lnet/minecraft/world/item/ItemStack;',false));
                code.add(new Insn(Op.DUP));
                code.add(new Jump(Op.IFNULL,vanilla));
                code.add(new Insn(Op.ARETURN));
                code.add(vanilla);
                code.add(new Insn(Op.POP));
                method.instructions.insert(code);
                return method;
            }
        },
        'arcane_item_scale': {
            'target': {'type':'METHOD','class':'net.minecraft.client.gui.screens.inventory.AbstractContainerScreen',
                'methodName':'m_280092_','methodDesc':'(Lnet/minecraft/client/gui/GuiGraphics;L'+Slot+';)V'},
            'transformer': function (method) {
                var wrapper='com/towerofentropy/client/ui/SlotItemScale';
                var base='(Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;Lnet/minecraft/client/gui/GuiGraphics;';
                var start=new List();
                start.add(new Var(Op.ALOAD,0));
                start.add(new Var(Op.ALOAD,1));
                start.add(new Var(Op.ALOAD,2));
                start.add(new Method(Op.INVOKESTATIC,wrapper,'begin',base+'L'+Slot+';)V',false));
                var code=method.instructions.toArray();
                method.instructions.insert(start);
                for (var i=0;i<code.length;i++) {
                    if (code[i].getOpcode() !== Op.RETURN) continue;
                    var end=new List();
                    end.add(new Var(Op.ALOAD,0));
                    end.add(new Var(Op.ALOAD,1));
                    end.add(new Method(Op.INVOKESTATIC,wrapper,'end',base+')V',false));
                    method.instructions.insertBefore(code[i],end);
                }
                return method;
            }
        },
        'arcane_creative_inventory': {
            'target': {'type':'METHOD', 'class':'net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen',
                'methodName':'m_98560_', 'methodDesc':'(Lnet/minecraft/world/item/CreativeModeTab;)V'},
            'transformer': function (method) {
                var matched=0;
                var code=method.instructions.toArray();
                for (var i=1; i<code.length; i++) {
                    var call=code[i], field=call.getPrevious();
                    if (call.getOpcode() !== Op.INVOKEVIRTUAL || call.owner !== 'net/minecraft/core/NonNullList'
                        || call.name !== 'size' || field.getOpcode() !== Op.GETFIELD
                        || field.owner !== 'net/minecraft/world/inventory/AbstractContainerMenu') continue;
                    var limit=new List();
                    limit.add(new IntInsn(Op.BIPUSH,46));
                    limit.add(new Method(Op.INVOKESTATIC,'java/lang/Math','min','(II)I',false));
                    method.instructions.insert(call,limit);
                    matched++;
                }
                if (matched !== 1) throw new Error('Expected the native creative inventory slot loop');
                return method;
            }
        }
    };
}
