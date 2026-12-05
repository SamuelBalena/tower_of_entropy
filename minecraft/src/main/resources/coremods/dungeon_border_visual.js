var Op = Java.type('org.objectweb.asm.Opcodes');
var InsnList = Java.type('org.objectweb.asm.tree.InsnList');
var Method = Java.type('org.objectweb.asm.tree.MethodInsnNode');
var Jump = Java.type('org.objectweb.asm.tree.JumpInsnNode');
var Label = Java.type('org.objectweb.asm.tree.LabelNode');
var Insn = Java.type('org.objectweb.asm.tree.InsnNode');

function initializeCoreMod() {
    return {
        dungeon_border_visual: {
            target: {type: 'METHOD', class: 'net.minecraft.client.renderer.LevelRenderer',
                methodName: 'm_173012_', methodDesc: '(Lnet/minecraft/client/Camera;)V'},
            transformer: function(method) {
                var original = new Label();
                var hook = new InsnList();
                hook.add(new Method(Op.INVOKESTATIC, 'com/towerofentropy/client/DungeonBorderVisual', 'hidden', '()Z', false));
                hook.add(new Jump(Op.IFEQ, original));
                hook.add(new Insn(Op.RETURN));
                hook.add(original);
                method.instructions.insert(hook);
                return method;
            }
        }
    };
}
