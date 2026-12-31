#ifndef TOE_REGION_UNIFORMS
#define TOE_REGION_UNIFORMS
// Oculus resolves biome IDs against the world's registry and smooths these weights on the CPU.
uniform float toeCold, toeForest, toeMarsh, toeMountain, toeDry;
uniform float toeOverworld, thunderStrength;
#endif
