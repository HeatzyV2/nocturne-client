#version 330
#moj_import <minecraft:dynamictransforms.glsl>

// A star of the player's constellation (U and V from -1 to 1), or a link between two of them (U from 2 to 3 along it,
// V from -1 to 1 across). Added to the sky.

in vec2 texCoord0;
in vec3 direction;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
    float light, core = 0.0;
    if (texCoord0.x > 1.5) {
        float along = texCoord0.x - 2.0, across = 1.0 - abs(texCoord0.y);
        // The links stop short of the stars.
        light = across * across * smoothstep(0.03, 0.16, along) * smoothstep(0.97, 0.84, along);
    } else {
        vec2 p = abs(texCoord0);
        float d = length(p), rim = max(0.0, 1.0 - d);
        core = smoothstep(0.15, 0.05, d);
        // Four rays, as through a lens.
        vec2 ray = max(vec2(0.0), 1.0 - p.yx * 22.0) * pow(max(vec2(0.0), 1.0 - p), vec2(2.5));
        light = core + 0.55 * rim * rim * rim * rim + 0.75 * max(ray.x, ray.y);
    }
    float height = normalize(direction).y;
    float strength = light * vertexColor.a * ColorModulator.a * smoothstep(0.0, 0.14, height);
    if (strength < 0.003) discard;
    fragColor = vec4(mix(vertexColor.rgb, vec3(1.0), core), min(1.0, strength));
}
