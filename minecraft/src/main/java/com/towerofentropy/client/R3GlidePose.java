package com.towerofentropy.client;

import dev.phe.polymesh.model.RuntimeModel;
import org.joml.Matrix4f;

/** R3 neutral joint translations with extended legs and a head pitch independent of body pitch. */
final class R3GlidePose {
    private final RuntimeModel model;
    private final Matrix4f[] local, world;
    private final boolean[] ready;

    R3GlidePose(RuntimeModel model) {
        this.model=model;
        local=new Matrix4f[model.getNodeCount()];
        world=new Matrix4f[local.length];
        ready=new boolean[local.length];
        for(int i=0;i<local.length;i++) {
            var node=model.getNodes().get(i);
            var matrix=new Matrix4f(node.getLocalTransform());
            switch(node.getName()) {
                case "0" -> matrix.rotateX((float)Math.toRadians(65));
                case "2" -> matrix.rotateZ((float)Math.toRadians(6));
                case "3" -> matrix.rotateZ((float)Math.toRadians(-6));
                default -> { }
            }
            local[i]=matrix;
            world[i]=new Matrix4f();
        }
    }

    Matrix4f[] transforms() {
        java.util.Arrays.fill(ready,false);
        for(int i=0;i<world.length;i++) global(i);
        return world;
    }

    private Matrix4f global(int index) {
        if(!ready[index]) {
            int parent=model.getNodes().get(index).getParentIndex();
            if(parent<0) world[index].set(local[index]);
            else world[index].set(global(parent)).mul(local[index]);
            ready[index]=true;
        }
        return world[index];
    }
}
