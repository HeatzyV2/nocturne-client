#version 330
#moj_import <minecraft:dynamictransforms.glsl>

// A planet in the sky, from its texture (premultiplied). Two pictures of it, a moment apart, are blended so that it
// turns smoothly although each one is drawn slowly. ColorModulator: x blend, y daylight, w opacity.

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;

in vec2 texCoord0;
in vec3 direction;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
    vec4 color = mix(texture(Sampler0, texCoord0), texture(Sampler1, texCoord0), ColorModulator.x);
    // Haze: the planet comes out of the horizon instead of being cut by it.
    float height = normalize(direction).y;
    float fade = ColorModulator.a * smoothstep(-0.03, 0.20, height);
    if (color.a * fade < 0.002) discard;
    // By day the sky is in front of it, as with the moon: its dark side is blue, not black.
    float day = ColorModulator.y;
    fragColor = vec4(color.rgb * mix(1.0, 0.74, day), color.a * mix(1.0, 0.64, day)) * fade * vertexColor;
}
