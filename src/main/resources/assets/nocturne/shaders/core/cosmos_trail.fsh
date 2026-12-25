#version 330
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:globals.glsl>

// The trail of a swing. u: 0 at its end, 1 at the blade; fract(v): 0 near the hand, 1 at the tip; floor(v): the world.
in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

float hash(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

void main() {
    float world = floor(texCoord0.y), v = fract(texCoord0.y), u = texCoord0.x;
    float fade = u * u * smoothstep(1.0, 0.94, u);
    float sheet = pow(v, 3.0) * 0.38, tip = smoothstep(0.84, 0.97, v) * smoothstep(1.0, 0.985, v);
    // Grains of the material: stars, embers, shards, points of light.
    vec2 grid = vec2(u * 34.0, v * 9.0), id = floor(grid);
    float pick = hash(id + world * 13.0);
    float grain = smoothstep(0.42, 0.05, length(fract(grid) - 0.5)) * step(world == 4.0 ? 0.30 : 0.74, pick) * smoothstep(0.25, 0.75, v);
    if (world == 4.0) sheet *= 0.35 + 0.65 * step(0.5, fract(v * 14.0));
    vec3 color = vertexColor.rgb * (sheet + tip) + mix(vertexColor.rgb, vec3(1.0), 0.45) * grain * 0.9 + vec3(1.0) * tip * 0.18;
    // Premultiplied: it covers a little of what is behind, so that its colour also reads on a bright sky.
    float cover = clamp(sheet * 0.9 + tip * 0.85 + grain * 0.8, 0.0, 0.92);
    fragColor = vec4(color, cover) * fade * vertexColor.a * ColorModulator.a;
}
