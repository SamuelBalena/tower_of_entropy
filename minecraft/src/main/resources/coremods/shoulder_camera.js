var ASMAPI = Java.type('net.minecraftforge.coremod.api.ASMAPI');
var Opcodes = Java.type('org.objectweb.asm.Opcodes');
var InsnList = Java.type('org.objectweb.asm.tree.InsnList');
var InsnNode = Java.type('org.objectweb.asm.tree.InsnNode');
var VarInsnNode = Java.type('org.objectweb.asm.tree.VarInsnNode');
var MethodInsnNode = Java.type('org.objectweb.asm.tree.MethodInsnNode');
var JumpInsnNode = Java.type('org.objectweb.asm.tree.JumpInsnNode');
var LabelNode = Java.type('org.objectweb.asm.tree.LabelNode');
var FrameNode = Java.type('org.objectweb.asm.tree.FrameNode');
var MethodNode = Java.type('org.objectweb.asm.tree.MethodNode');

var CAMERA = 'net/minecraft/client/Camera';
var CLIENT = 'com/towerofentropy/client/camera/';

function initializeCoreMod() {
    return {
        'bow_release_intent': {
            'target': {'type':'METHOD','class':'net.minecraft.client.multiplayer.MultiPlayerGameMode',
                'methodName':'m_105277_','methodDesc':'(Lnet/minecraft/world/entity/player/Player;)V'},
            'transformer': function(method) {
                var hook=new InsnList();
                hook.add(new VarInsnNode(Opcodes.ALOAD,1));
                hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC,CLIENT+'CameraAim','releaseBow',
                    '(Lnet/minecraft/world/entity/player/Player;)V',false));
                method.instructions.insert(hook);
                return method;
            }
        },
        'bow_aim_server': {
            'target': {'type':'METHOD','class':'net.minecraft.world.item.BowItem',
                'methodName':'m_5551_','methodDesc':'(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;I)V'},
            'transformer': function(method) {
                var shoot=ASMAPI.mapMethod('m_37251_'), matches=0;
                var instructions=method.instructions.toArray();
                for(var i=0;i<instructions.length;i++) {
                    var node=instructions[i];
                    if(node.getOpcode()!==Opcodes.INVOKEVIRTUAL || node.name!==shoot ||
                       node.desc!=='(Lnet/minecraft/world/entity/Entity;FFFFF)V') continue;
                    method.instructions.set(node,new MethodInsnNode(Opcodes.INVOKESTATIC,'com/towerofentropy/combat/BowAim','shoot',
                        '(Lnet/minecraft/world/entity/projectile/Projectile;Lnet/minecraft/world/entity/Entity;FFFFF)V',false));
                    matches++;
                }
                if(matches!==1) throw new Error('Expected one native bow launch');
                return method;
            }
        },
        'hostile_damage_overlay': {
            'target': {'type':'METHOD','class':'net.minecraft.client.renderer.entity.LivingEntityRenderer',
                'methodName':'m_115338_','methodDesc':'(Lnet/minecraft/world/entity/LivingEntity;F)I'},
            'transformer': function(method) {
                var instructions=method.instructions.toArray();
                for(var i=0;i<instructions.length;i++) {
                    var node=instructions[i];
                    if(node.getOpcode()!==Opcodes.IRETURN) continue;
                    var hook=new InsnList();
                    hook.add(new VarInsnNode(Opcodes.ALOAD,0));
                    hook.add(new VarInsnNode(Opcodes.FLOAD,1));
                    hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC,'com/towerofentropy/client/HostileDamageOverlay','apply',
                        '(ILnet/minecraft/world/entity/LivingEntity;F)I',false));
                    method.instructions.insertBefore(node,hook);
                }
                return method;
            }
        },
        'camera_target': {
            'target': {'type':'METHOD','class':'net.minecraft.client.renderer.GameRenderer',
                'methodName':'m_109089_','methodDesc':'(FJLcom/mojang/blaze3d/vertex/PoseStack;)V'},
            'transformer': function(method) {
                var setup=ASMAPI.mapMethod('m_90575_'), matches=0;
                var instructions=method.instructions.toArray();
                for(var i=0;i<instructions.length;i++) {
                    var node=instructions[i];
                    if(node.getOpcode()!==Opcodes.INVOKEVIRTUAL || node.owner!==CAMERA || node.name!==setup) continue;
                    var hook=new InsnList();
                    hook.add(new VarInsnNode(Opcodes.ALOAD,0));
                    hook.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL,'net/minecraft/client/renderer/GameRenderer',
                        ASMAPI.mapMethod('m_109153_'),'()L'+CAMERA+';',false));
                    hook.add(new VarInsnNode(Opcodes.FLOAD,1));
                    hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC,CLIENT+'CameraAim','update','(L'+CAMERA+';F)V',false));
                    method.instructions.insert(node,hook);
                    matches++;
                }
                if(matches!==1) throw new Error('Expected one camera setup during world rendering');
                return method;
            }
        },
        'camera_interaction_target': {
            'target': {'type':'METHOD','class':'net.minecraft.client.renderer.GameRenderer',
                'methodName':'m_109087_','methodDesc':'(F)V'},
            'transformer': function(method) {
                var code=method.instructions.toArray();
                for(var i=0;i<code.length;i++) {
                    if(code[i].getOpcode()!==Opcodes.RETURN) continue;
                    var hook=new InsnList();
                    hook.add(new VarInsnNode(Opcodes.ALOAD,0));
                    hook.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL,'net/minecraft/client/renderer/GameRenderer',
                        ASMAPI.mapMethod('m_109153_'),'()L'+CAMERA+';',false));
                    hook.add(new VarInsnNode(Opcodes.FLOAD,1));
                    hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC,CLIENT+'CameraAim','update','(L'+CAMERA+';F)V',false));
                    method.instructions.insertBefore(code[i],hook);
                }
                return method;
            }
        },
        'mantle_camera_motion': {
            'target': {'type':'CLASS','name':'net.minecraft.client.renderer.GameRenderer'},
            'transformer': function(renderer) {
                var bob=ASMAPI.mapMethod('m_109138_'), hurt=ASMAPI.mapMethod('m_109117_'), matches=0;
                for(var i=0;i<renderer.methods.size();i++) {
                    var method=renderer.methods.get(i);
                    if((method.name!==bob && method.name!==hurt)
                        || method.desc!=='(Lcom/mojang/blaze3d/vertex/PoseStack;F)V') continue;
                    var proceed=new LabelNode(), guard=new InsnList();
                    guard.add(new MethodInsnNode(Opcodes.INVOKESTATIC,'com/towerofentropy/client/ClientWallVisual',
                        'mantling','()Z',false));
                    guard.add(new JumpInsnNode(Opcodes.IFEQ,proceed));
                    guard.add(new InsnNode(Opcodes.RETURN));
                    guard.add(proceed);
                    method.instructions.insert(guard);
                    matches++;
                }
                if(matches!==2) throw new Error('Expected two native camera shake methods');
                return renderer;
            }
        },
        'shoulder_camera': {
            'target': { 'type': 'CLASS', 'name': 'net.minecraft.client.Camera' },
            'transformer': function (camera) {
                var setup = ASMAPI.mapMethod('m_90575_');
                var maxZoom = ASMAPI.mapMethod('m_90566_');
                var matches = 0;
                for (var i = 0; i < camera.methods.size(); i++) {
                    var method = camera.methods.get(i);
                    if (method.name !== setup ||
                        method.desc !== '(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/entity/Entity;ZZF)V') continue;
                    var instructions = method.instructions.toArray();
                    for (var j = 3; j < instructions.length; j++) {
                        var call = instructions[j];
                        if (call.getOpcode() !== Opcodes.INVOKEVIRTUAL || call.owner !== CAMERA
                            || call.name !== maxZoom || call.desc !== '(D)D') continue;
                        // Vanilla third-person dolly: ALOAD camera, ALOAD camera, LDC 4, getMaxZoom.
                        var anchor = instructions[j - 3];
                        if (anchor.getOpcode() !== Opcodes.ALOAD || instructions[j - 2].getOpcode() !== Opcodes.ALOAD
                            || instructions[j - 1].getOpcode() !== Opcodes.LDC)
                            throw new Error('Unexpected Camera.setup third-person dolly');
                        var vanilla = new LabelNode();
                        var hook = new InsnList();
                        hook.add(new VarInsnNode(Opcodes.ALOAD, 0));
                        hook.add(new VarInsnNode(Opcodes.FLOAD, 5));
                        hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, CLIENT + 'ShoulderCamera',
                            'apply', '(L' + CAMERA + ';F)Z', false));
                        hook.add(new JumpInsnNode(Opcodes.IFEQ, vanilla));
                        hook.add(new InsnNode(Opcodes.RETURN));
                        hook.add(vanilla);
                        hook.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
                        method.instructions.insertBefore(anchor, hook);
                        matches++;
                    }
                }
                if (matches !== 1) throw new Error('Expected one Camera.setup third-person dolly');
                camera.interfaces.add(CLIENT + 'CameraPoseAccess');
                var bridge = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_SYNTHETIC, 'toeSetPose',
                    '(Lnet/minecraft/world/phys/Vec3;FF)V', null, null);
                bridge.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                bridge.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
                bridge.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, CAMERA,
                    ASMAPI.mapMethod('m_90581_'), '(Lnet/minecraft/world/phys/Vec3;)V', false));
                bridge.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                bridge.instructions.add(new VarInsnNode(Opcodes.FLOAD, 2));
                bridge.instructions.add(new VarInsnNode(Opcodes.FLOAD, 3));
                bridge.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, CAMERA,
                    ASMAPI.mapMethod('m_90572_'), '(FF)V', false));
                bridge.instructions.add(new InsnNode(Opcodes.RETURN));
                bridge.maxStack = 3;
                bridge.maxLocals = 4;
                camera.methods.add(bridge);
                ASMAPI.log('INFO', 'Tower of Entropy shoulder camera hook installed');
                return camera;
            }
        }
    };
}
