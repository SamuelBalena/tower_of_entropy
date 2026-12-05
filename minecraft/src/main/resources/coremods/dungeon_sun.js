var O = Java.type('org.objectweb.asm.Opcodes');
var List = Java.type('org.objectweb.asm.tree.InsnList');
var Var = Java.type('org.objectweb.asm.tree.VarInsnNode');
var Call = Java.type('org.objectweb.asm.tree.MethodInsnNode');
var Jump = Java.type('org.objectweb.asm.tree.JumpInsnNode');
var Label = Java.type('org.objectweb.asm.tree.LabelNode');
var Insn = Java.type('org.objectweb.asm.tree.InsnNode');
function initializeCoreMod() {
    return {dungeonSun: {
        target: {type:'METHOD', class:'net.minecraft.world.entity.Mob',methodName:'m_21527_',methodDesc:'()Z'},
        transformer: function(method) {
            var hook = new List();
            var ordinarySun = new Label();
            hook.add(new Var(O.ALOAD,0));
            hook.add(new Call(O.INVOKESTATIC,'com/towerofentropy/dimensions/TemporaryDimensions','suppressSunBurn',
                '(Lnet/minecraft/world/entity/Mob;)Z',false));
            hook.add(new Jump(O.IFEQ,ordinarySun));
            hook.add(new Insn(O.ICONST_0));
            hook.add(new Insn(O.IRETURN));
            hook.add(ordinarySun);
            method.instructions.insert(hook);
            return method;
        }
    }};
}
