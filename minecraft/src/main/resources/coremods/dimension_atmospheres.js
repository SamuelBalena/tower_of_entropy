var Op = Java.type('org.objectweb.asm.Opcodes');
var InsnList = Java.type('org.objectweb.asm.tree.InsnList');
var VarInsnNode = Java.type('org.objectweb.asm.tree.VarInsnNode');
var MethodInsnNode = Java.type('org.objectweb.asm.tree.MethodInsnNode');

function initializeCoreMod() {
    return {
        'oculus_dimension_atmosphere': {
            target: {type: 'CLASS', name: 'net.irisshaders.iris.uniforms.CommonUniforms'},
            transformer: function(clazz) {
                var prefix = 'net/irisshaders/iris/';
                var desc = '(L' + prefix + 'gl/uniform/UniformHolder;L' + prefix +
                    'uniforms/FrameUpdateNotifier;L' + prefix + 'shaderpack/properties/PackDirectives;)V';
                var methods = clazz.methods.toArray();
                for (var i = 0; i < methods.length; i++) {
                    var method = methods[i];
                    if (method.name !== 'generalCommonUniforms' || method.desc !== desc) continue;
                    var hook = new InsnList();
                    hook.add(new VarInsnNode(Op.ALOAD, 0));
                    hook.add(new MethodInsnNode(Op.INVOKESTATIC, 'com/towerofentropy/client/DimensionAtmospheres',
                        'registerUniform', '(Ljava/lang/Object;)V', false));
                    method.instructions.insert(hook);
                    return clazz;
                }
                throw new Error('Oculus 1.8.0 common uniform registration not found');
            }
        }
    };
}
