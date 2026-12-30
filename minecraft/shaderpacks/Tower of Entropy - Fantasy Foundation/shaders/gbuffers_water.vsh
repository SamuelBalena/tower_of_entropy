#version 120
attribute vec4 mc_Entity;
varying float waterMaterial;
varying float translucentMaterial;
#define main terrainVertex
#include "/lib/world.vsh"
#undef main
void main() {
    terrainVertex();
    translucentMaterial = mc_Entity.x;
    float isWater = float(abs(mc_Entity.x - 11001.0) < 0.5);
    float isIceOrGlass = float(abs(mc_Entity.x - 11112.0) < 0.5 || abs(mc_Entity.x - 11109.0) < 0.5);
    waterMaterial = max(isWater, isIceOrGlass * 0.55);
}
