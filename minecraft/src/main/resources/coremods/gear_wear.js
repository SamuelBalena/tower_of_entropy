var O = Java.type('org.objectweb.asm.Opcodes');
var List = Java.type('org.objectweb.asm.tree.InsnList');
var Var = Java.type('org.objectweb.asm.tree.VarInsnNode');
var Call = Java.type('org.objectweb.asm.tree.MethodInsnNode');
function initializeCoreMod() {
    return {gearWear: {
        target: {type:'METHOD', class:'net.minecraft.world.item.ItemStack',methodName:'m_220157_',
            methodDesc:'(ILnet/minecraft/util/RandomSource;Lnet/minecraft/server/level/ServerPlayer;)Z'},
        transformer: function(method) {
            var hook=new List();
            hook.add(new Var(O.ALOAD,0));
            hook.add(new Var(O.ILOAD,1));
            hook.add(new Var(O.ALOAD,2));
            hook.add(new Call(O.INVOKESTATIC,'com/towerofentropy/rpg/GearRolls','wear',
                '(Lnet/minecraft/world/item/ItemStack;ILnet/minecraft/util/RandomSource;)I',false));
            hook.add(new Var(O.ISTORE,1));
            method.instructions.insert(hook);
            return method;
        }
    }};
}
