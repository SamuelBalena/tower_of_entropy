var Op = Java.type('org.objectweb.asm.Opcodes');

function initializeCoreMod() {
    return {
        curios_default_key: {
            target: {type: 'CLASS', name: 'top.theillusivec4.curios.client.KeyRegistry'},
            transformer: function(registry) {
                for (var i = 0; i < registry.methods.size(); i++) {
                    var method = registry.methods.get(i);
                    if (method.name !== '<clinit>') continue;
                    var nodes = method.instructions.toArray();
                    for (var j = 0; j < nodes.length; j++) {
                        var label = nodes[j];
                        if (label.getOpcode() !== Op.LDC || String(label.cst) !== 'key.curios.open.desc') continue;
                        var key = label.getNext();
                        if (key !== null && key.getOpcode() === Op.BIPUSH && key.operand === 71) {
                            key.operand = 89; // Y avoids the CPM gesture menu on G.
                        }
                    }
                }
                return registry;
            }
        }
    };
}
