var ASM = Java.type('net.minecraftforge.coremod.api.ASMAPI');
var Op = Java.type('org.objectweb.asm.Opcodes');
var Method = Java.type('org.objectweb.asm.tree.MethodInsnNode');
var Var = Java.type('org.objectweb.asm.tree.VarInsnNode');
var List = Java.type('org.objectweb.asm.tree.InsnList');
var Label = Java.type('org.objectweb.asm.tree.LabelNode');
var Jump = Java.type('org.objectweb.asm.tree.JumpInsnNode');
var Insn = Java.type('org.objectweb.asm.tree.InsnNode');
var Field = Java.type('org.objectweb.asm.tree.FieldInsnNode');
var hooks = 'com/towerofentropy/combat/CombatImpact';
var living = 'net/minecraft/world/entity/LivingEntity';
var mob = 'net/minecraft/world/entity/Mob';
var source = 'Lnet/minecraft/world/damagesource/DamageSource;';

function wrapKnockback(method, damageSource) {
    var calls = method.instructions.toArray();
    var knockback = ASM.mapMethod('m_147240_');
    for (var i = 0; i < calls.length; i++) {
        var call = calls[i];
        if (call.getOpcode() !== Op.INVOKEVIRTUAL || call.name !== knockback || call.desc !== '(DDD)V') continue;
        if (damageSource) method.instructions.insertBefore(call, new Var(Op.ALOAD, 1));
        method.instructions.set(call, new Method(Op.INVOKESTATIC, hooks,
            damageSource ? 'damageKnockback' : 'mobAttackKnockback',
            '(L' + living + ';DDD' + (damageSource ? source : '') + ')V', false));
    }
    return method;
}

function initializeCoreMod() {
    return {
        damage_knockback: {
            target: {type: 'METHOD', class: living.replace(/\//g, '.'), methodName: 'm_6469_', methodDesc: '(' + source + 'F)Z'},
            transformer: function(method) { return wrapKnockback(method, true); }
        },
        mob_attack_knockback: {
            target: {type: 'METHOD', class: mob.replace(/\//g, '.'), methodName: 'm_7327_', methodDesc: '(Lnet/minecraft/world/entity/Entity;)Z'},
            transformer: function(method) { return wrapKnockback(method, false); }
        },
        hitstun_ai: {
            target: {type: 'METHOD', class: mob.replace(/\//g, '.'), methodName: 'm_6140_', methodDesc: '()V'},
            transformer: function(method) {
                var resume = new Label();
                var guard = new List();
                guard.add(new Var(Op.ALOAD, 0));
                guard.add(new Method(Op.INVOKESTATIC, hooks, 'suspendAi', '(L' + mob + ';)Z', false));
                guard.add(new Jump(Op.IFEQ, resume));
                guard.add(new Insn(Op.RETURN));
                guard.add(resume);
                method.instructions.insert(guard);
                return method;
            }
        },
        validated_flight: {
            target: {type: 'METHOD', class: 'net.minecraft.server.network.ServerGamePacketListenerImpl',
                methodName: 'm_5681_', methodDesc: '(Lnet/minecraft/network/protocol/game/ServerboundPlayerCommandPacket;)V'},
            transformer: function(method) {
                var calls = method.instructions.toArray();
                var start = ASM.mapMethod('m_36319_');
                for (var i = 0; i < calls.length; i++) {
                    var call = calls[i];
                    if (call.getOpcode() === Op.INVOKEVIRTUAL && call.name === start && call.desc === '()Z') {
                        method.instructions.set(call, new Method(Op.INVOKESTATIC, 'com/towerofentropy/movement/WallSlide',
                            'vanillaFlightRequest', '(Lnet/minecraft/world/entity/player/Player;)Z', false));
                    }
                }
                return method;
            }
        },
        aerial_input_teleport: {
            target: {type: 'METHOD', class: 'net.minecraft.server.network.ServerGamePacketListenerImpl',
                methodName: 'm_9780_', methodDesc: '(DDDFFLjava/util/Set;)V'},
            transformer: function(method) {
                var reset = new List();
                var serverPlayer = 'Lnet/minecraft/server/level/ServerPlayer;';
                reset.add(new Var(Op.ALOAD, 0));
                reset.add(new Field(Op.GETFIELD, 'net/minecraft/server/network/ServerGamePacketListenerImpl',
                    ASM.mapField('f_9743_'), serverPlayer));
                reset.add(new Method(Op.INVOKESTATIC, 'com/towerofentropy/movement/WallSlide',
                    'cancelPending', '(' + serverPlayer + ')V', false));
                method.instructions.insert(reset);
                return method;
            }
        }
    };
}
