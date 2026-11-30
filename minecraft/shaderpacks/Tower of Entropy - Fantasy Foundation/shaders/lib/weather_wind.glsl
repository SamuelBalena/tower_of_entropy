float weatherGust(vec2 world, float time) {
    return sin(dot(world, vec2(0.088, -0.056)) - time * 0.93);
}
