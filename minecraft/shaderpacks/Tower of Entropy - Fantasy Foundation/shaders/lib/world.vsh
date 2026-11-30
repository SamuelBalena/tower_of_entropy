#include "/lib/options.glsl"
#if defined(SOLID_MATERIALS) && VEGETATION_WIND > 0
#include "/lib/vegetation.glsl"
#endif
#ifdef WEATHER
#include "/lib/atmosphere.glsl"
uniform sampler2D gtexture;
uniform mat4 gbufferModelViewInverse;
uniform vec3 cameraPosition;
varying vec3 weatherPosition;
varying vec3 rainData;
#if PRECIPITATION_QUALITY < 3
varying float precipitationOpacity;
#include "/lib/precipitation_lod.glsl"
#endif
#if FOG_MODE > 0
#include "/lib/region.glsl"
uniform int worldDay, moonPhase;
uniform vec3 moonPosition;
#define TOE_WEATHER_VERTEX
#include "/lib/cinematic_fog.glsl"
#elif WINTER_WEATHER > 0
uniform float toeCold, thunderStrength;
#endif
#if WINTER_WEATHER > 0
uniform float frameTimeCounter;
#include "/lib/snow_precipitation.glsl"
#endif
#endif
varying vec2 uv, lightUV;
#if defined(SOLID_MATERIALS) && MATERIAL_QUALITY > 0
varying float solidMaterial;
#if MATERIAL_LABPBR == 1 && defined(MC_TEXTURE_FORMAT_LAB_PBR_1_3) && MATERIAL_QUALITY >= 2
attribute vec4 at_tangent;
varying vec4 materialTangent;
#endif
#endif
varying vec4 tint;
varying vec3 viewPos, normalView;
#ifdef WORLD_LIGHTING
uniform mat4 gbufferModelViewInverse, shadowModelView;
varying vec3 shadowViewPos, shadowViewNormal;
#endif
#ifdef LAVA
#if VEGETATION_WIND == 0
attribute vec4 mc_Entity;
#endif
varying float lavaMaterial;
#endif
void main() {
#ifdef LAVA
    lavaMaterial = abs(mc_Entity.x - 11002.0) < 0.5 ? 1.0
                 : float(abs(mc_Entity.x - 11003.0) < 0.5) * 2.0;
#endif
    gl_Position = ftransform();
    uv = (gl_TextureMatrix[0] * gl_MultiTexCoord0).st;
    lightUV = (gl_TextureMatrix[1] * gl_MultiTexCoord1).st;
    tint = gl_Color;
    vec4 view = gl_ModelViewMatrix * gl_Vertex;
#if defined(SOLID_MATERIALS) && VEGETATION_WIND > 0
    vec3 player = (gbufferModelViewInverse * view).xyz;
    vec3 shift = vegetationOffset(player);
    view.xyz += vec3(dot(gbufferModelViewInverse[0].xyz, shift),
        dot(gbufferModelViewInverse[1].xyz, shift), dot(gbufferModelViewInverse[2].xyz, shift));
    gl_Position = gl_ProjectionMatrix * view;
#endif
#ifdef WEATHER
    // Rain and snow share this program but bind separate Minecraft textures.
    // The blue texel at (3, 1) identifies vanilla rain. Unknown textures retain their art.
    vec4 marker = texture2DLod(gtexture, vec2(3.5 / 64.0, 1.5 / 256.0), 0.0);
    vec4 rainMarker = vec4(70.0, 103.0, 195.0, 255.0) / 255.0;
    vec4 difference = marker - rainMarker;
    float rain = 1.0 - step(0.000144, dot(difference, difference));
#if PRECIPITATION_QUALITY < 3
    precipitationOpacity = 1.0;
    float lodOpacity = precipitationColumnOpacity(gl_Vertex.xz);
    if (lodOpacity < 1.0 && (rain > 0.5 || vanillaSnowTexture(marker))) {
        precipitationOpacity = lodOpacity;
        if (precipitationOpacity <= 0.0) {
            gl_Position = vec4(2.0, 2.0, 2.0, 1.0);
            return;
        }
    }
#endif
    rainData = vec3(gl_MultiTexCoord0.x, rain, 0.0);
    weatherPosition = vec3(0.0);
#if FOG_MODE > 0
    weatherFog = vec4(0.0);
    weatherFogProfile = vec3(0.0);
#endif
    if (rain > 0.5) {
        weatherPosition = (gbufferModelViewInverse * view).xyz + cameraPosition;
        rainData.z = daylight();
    } else {
#if FOG_MODE > 0
        prepareWeatherFog();
#endif
#if WINTER_WEATHER > 0
        view.xyz += snowDrift(view.xyz);
#endif
#if FOG_MODE > 0
        // Also pass the linear part of the fog calculation after the snow displacement.
        weatherPosition = mat3(gbufferModelViewInverse) * view.xyz;
#endif
    }
#if WINTER_WEATHER > 0
    gl_Position = gl_ProjectionMatrix * view;
#endif
#endif
    viewPos = view.xyz;
    normalView = normalize(gl_NormalMatrix * gl_Normal);
#if defined(SOLID_MATERIALS) && MATERIAL_QUALITY > 0
    solidMaterial = mc_Entity.x;
#if MATERIAL_LABPBR == 1 && defined(MC_TEXTURE_FORMAT_LAB_PBR_1_3) && MATERIAL_QUALITY >= 2
    materialTangent = vec4(gl_NormalMatrix * at_tangent.xyz, at_tangent.w);
#endif
#endif
#ifdef WORLD_LIGHTING
    mat4 viewToShadow = shadowModelView * gbufferModelViewInverse;
    shadowViewPos = (viewToShadow * view).xyz;
    shadowViewNormal = mat3(viewToShadow) * normalView;
#endif
}
