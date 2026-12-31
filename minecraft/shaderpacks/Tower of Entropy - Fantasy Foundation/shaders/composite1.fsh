#version 330 compatibility
uniform sampler2D colortex8;
varying vec2 uv;

vec3 sanitizeCopy(vec3 c) {
    vec3 safe = vec3(
        (isnan(c.r) || isinf(c.r)) ? 0.0 : c.r,
        (isnan(c.g) || isinf(c.g)) ? 0.0 : c.g,
        (isnan(c.b) || isinf(c.b)) ? 0.0 : c.b
    );
    return clamp(safe, vec3(0.0), vec3(8.0));
}

/* DRAWBUFFERS:70 */
void main() {
    // Zero-feedback copy: reads ONLY colortex8, writes stabilized HDR frame to colortex7 (history) and colortex0 (SMAA/final)
    vec3 stabilized = sanitizeCopy(texture2D(colortex8, uv).rgb);
    gl_FragData[0] = vec4(stabilized, 1.0);
    gl_FragData[1] = vec4(stabilized, 1.0);
}