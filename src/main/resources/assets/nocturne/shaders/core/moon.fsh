#version 330

// A small lit globe with real phases. fract(U), fract(V): position in the bounding square; floor(U): which moon
// (even: lit from the right, odd: from the left); floor(V): lit part in thousandths (1000 = full moon).

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};

uniform sampler2D Sampler0;

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

float hash(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

float noise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y);
}

float craters(vec2 p) {
    vec2 id = floor(p);
    float v = 0.0;
    for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) {
        vec2 c = id + vec2(x, y);
        vec2 at = c + 0.25 + 0.5 * vec2(hash(c + 1.3), hash(c + 7.1));
        float r = 0.10 + 0.26 * hash(c + 4.4);
        float d = length(p - at) / r;
        v += (smoothstep(1.25, 1.0, d) * smoothstep(0.75, 1.0, d) - 0.55 * smoothstep(0.95, 0.4, d)) * step(0.35, hash(c + 9.9));
    }
    return v;
}

void main() {
    vec2 cell = floor(texCoord0);
    vec2 p = (texCoord0 - cell) * 2.0 - 1.0;
    float d = length(p);
    float aa = max(length(vec2(dFdx(texCoord0.x), dFdy(texCoord0.y))) * 1.5, 1e-5);
    float coverage = clamp((1.0 - d) / aa + 0.5, 0.0, 1.0);
    if (coverage <= 0.0) discard;

    float z = sqrt(max(0.0, 1.0 - d * d));
    float lit = clamp(cell.y / 1000.0, 0.0, 1.0);
    float side = mod(cell.x, 2.0) < 0.5 ? 1.0 : -1.0;
    float angle = (1.0 - lit) * 2.75;
    vec3 light = vec3(sin(angle) * side, -0.12 * sin(angle), cos(angle));
    float day = smoothstep(-0.06, 0.32, dot(vec3(p, z), light));

    vec2 q = p / (0.55 + 0.45 * z) + cell.x * 5.3;
    float maria = smoothstep(0.42, 0.68, noise(q * 1.5) * 0.65 + noise(q * 3.4 + 5.0) * 0.35);
    float ground = 0.94 - 0.24 * maria + 0.06 * (noise(q * 9.0) - 0.5) + 0.07 * craters(q * 2.3) + 0.045 * craters(q * 5.0 + 3.0);
    vec3 bright = mix(vec3(0.96, 0.95, 1.0), vertexColor.rgb, 0.16) * ground * (0.80 + 0.20 * z);
    vec3 dark = vertexColor.rgb * 0.13 * (0.6 + 0.4 * ground) + vec3(0.02, 0.02, 0.05);
    // A thin rim of light keeps the dark side readable against the sky.
    dark += vertexColor.rgb * pow(1.0 - z, 3.0) * 0.30;

    vec4 color = vec4(mix(dark, bright, day), mix(0.90, 1.0, day) * coverage * vertexColor.a) * texture(Sampler0, vec2(0.5));
    fragColor = color * ColorModulator;
}
