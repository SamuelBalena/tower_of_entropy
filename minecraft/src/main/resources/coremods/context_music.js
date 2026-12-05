var Op = Java.type('org.objectweb.asm.Opcodes');
var InsnList = Java.type('org.objectweb.asm.tree.InsnList');
var Method = Java.type('org.objectweb.asm.tree.MethodInsnNode');
var Jump = Java.type('org.objectweb.asm.tree.JumpInsnNode');
var Label = Java.type('org.objectweb.asm.tree.LabelNode');
var Insn = Java.type('org.objectweb.asm.tree.InsnNode');

function initializeCoreMod() {
    return {
        tower_context_music: {
            target: {type: 'METHOD', class: 'net.minecraft.client.Minecraft',
                methodName: 'm_91107_', methodDesc: '()Lnet/minecraft/sounds/Music;'},
            transformer: function(method) {
                var original = new Label();
                var hook = new InsnList();
                hook.add(new Method(Op.INVOKESTATIC, 'com/towerofentropy/client/ui/ContextMusic', 'select',
                    '()Lnet/minecraft/sounds/Music;', false));
                hook.add(new Insn(Op.DUP));
                hook.add(new Jump(Op.IFNULL, original));
                hook.add(new Insn(Op.ARETURN));
                hook.add(original);
                hook.add(new Insn(Op.POP));
                method.instructions.insert(hook);
                return method;
            }
        }
    };
}
