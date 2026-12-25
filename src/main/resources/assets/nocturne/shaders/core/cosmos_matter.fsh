#version 330
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:globals.glsl>

// The matter of a planet on a weapon, an armour or a body. The texture only gives the silhouette: size and shape
// never change. WORLD: 0 galaxy, 1 lava, 2 crystal, 3 obsidian, 4 hologram.
// state: red heat, green time since the last hit (1 = now), blue flags (1 item, 2 keep the grip, 4 sword, 8 body),
// alpha what is left. On a body, green is how much of it still looks like itself.

uniform sampler2D Sampler0;

in vec2 texCoord0;
in vec2 local;
in vec3 view;
in vec3 normal;
in vec4 state;
in vec3 lightMap;
in float sphericalVertexDistance;
in float cylindricalVertexDistance;

out vec4 fragColor;

float hash(vec3 p) {
    p = fract(p * 0.1031);
    p += dot(p, p.zyx + 31.32);
    return fract((p.x + p.y) * p.z);
}

vec3 hash3(vec3 p) {
    p = fract(p * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.xxy + p.yxx) * p.zyx);
}

float noise(vec3 p) {
    vec3 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(hash(i), hash(i + vec3(1, 0, 0)), f.x), mix(hash(i + vec3(0, 1, 0)), hash(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(hash(i + vec3(0, 0, 1)), hash(i + vec3(1, 0, 1)), f.x), mix(hash(i + vec3(0, 1, 1)), hash(i + vec3(1, 1, 1)), f.x), f.y), f.z);
}

float fbm(vec3 p) {
    float v = 0.0, a = 0.5;
    for (int i = 0; i < 4; i++) {
        v += a * noise(p);
        p = p.yzx * 2.03 + 11.7;
        a *= 0.5;
    }
    return v;
}

/** Distance to the edge of the cell in x, its random colour in yzw. */
vec4 cells(vec2 p) {
    vec2 base = floor(p), f = fract(p);
    vec3 id = vec3(0.0);
    float first = 9.0, second = 9.0;
    for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) {
        vec2 o = vec2(x, y);
        vec3 random = hash3(vec3(base + o, 7.0) + 40.0);
        float d = length(o + random.xy - f);
        if (d < first) {
            second = first;
            first = d;
            id = random;
        } else if (d < second) second = d;
    }
    return vec4(second - first, id);
}

/** Stars of one layer of the sky behind the window. */
vec3 stars(vec3 p, float rate, float time) {
    vec3 id = floor(p), r = hash3(id + 60.0);
    float d = length(fract(p) - 0.25 - 0.5 * r);
    float lit = step(1.0 - rate, hash(id + 9.0)) * (0.65 + 0.35 * sin(time * (1.0 + 3.0 * r.x) + r.y * 40.0));
    return mix(vec3(0.75, 0.85, 1.0), vec3(1.0, 0.85, 0.75), r.z) * lit * (smoothstep(0.17, 0.0, d) + 0.35 * smoothstep(0.42, 0.0, d));
}

vec3 fire(float t) {
    return vec3(1.0, 0.16, 0.03) * smoothstep(0.0, 0.45, t) + vec3(0.35, 0.36, 0.03) * smoothstep(0.45, 0.95, t) + vec3(0.1, 0.35, 0.35) * smoothstep(0.85, 1.25, t);
}

void main() {
    vec4 base = texture(Sampler0, texCoord0);
    if (base.a < 0.1) discard;
    int flags = int(state.b * 255.0 + 0.5);
    bool item = (flags & 1) == 1;
    bool body = (flags & 8) == 8;
    float heat = state.r, hit = body ? 0.0 : state.g, left = state.a;
    float time = GameTime * 1200.0;
    vec2 size = vec2(textureSize(Sampler0, 0));
    // Sixteen units to a block, whatever the resolution of the resource pack.
    vec2 p = item ? local : texCoord0 * vec2(64.0, 64.0 * size.y / size.x);
    vec3 d = normalize(view);
    float facing = abs(dot(normalize(normal), d));
    float grain = dot(base.rgb, vec3(0.30, 0.59, 0.11));

    float gone = 0.0;
    if (left < 0.995) {
        // Falls apart in grains, with a burning edge.
        float n = 0.72 * noise(vec3(p * 0.85, 3.0)) + 0.28 * noise(vec3(p * 2.6, 8.0));
        float cut = 1.0 - left;
        if (n < cut * 1.02) discard;
        gone = smoothstep(cut + 0.16, cut, n);
    }

    if ((flags & 2) == 2) {
        // The grip stays what it is: the colours of Minecraft's sticks, and the bottom of a sword.
        vec2 tone = base.gb / max(base.r, 0.01);
        bool stick = abs(tone.x - 0.747) < 0.022 && abs(tone.y - 0.283) < 0.022 && base.r < 0.56;
        bool grip = (flags & 4) == 4 && p.x + p.y < 8.6;
        if (stick || grip) {
            vec3 lit = base.rgb * lightMap * (0.72 + 0.28 * abs(normal.y));
            fragColor = apply_fog(vec4(lit, 1.0), sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
            return;
        }
    }

    // Distance to the outline, in texels: a thin line of light along it.
    vec2 texel = 1.0 / size, at = fract(texCoord0 * size);
    float edge = 9.0;
    if (item) {
        if (texture(Sampler0, texCoord0 - vec2(texel.x, 0.0)).a < 0.1) edge = min(edge, at.x);
        if (texture(Sampler0, texCoord0 + vec2(texel.x, 0.0)).a < 0.1) edge = min(edge, 1.0 - at.x);
        if (texture(Sampler0, texCoord0 - vec2(0.0, texel.y)).a < 0.1) edge = min(edge, at.y);
        if (texture(Sampler0, texCoord0 + vec2(0.0, texel.y)).a < 0.1) edge = min(edge, 1.0 - at.y);
    }
    float rim = item ? smoothstep(0.40, 0.0, edge) : pow(1.0 - facing, 3.0);

    vec3 color, line;
#if WORLD == 0
    // A window: what it shows depends only on where you look, so it slides behind the blade when you turn.
    vec3 far = d * 4.6 + vec3(0.0, time * 0.012, 0.0);
    float cloud = fbm(far + 0.9 * vec3(noise(far * 1.7), noise(far * 1.7 + 5.2), noise(far * 1.7 + 9.1)));
    float dust = fbm(far * 2.3 + 20.0);
    color = vec3(0.020, 0.012, 0.060);
    color += vec3(0.50, 0.12, 0.62) * smoothstep(0.38, 0.72, cloud) * 1.15;
    color += vec3(0.98, 0.38, 0.58) * smoothstep(0.52, 0.80, cloud) * (0.4 + dust) * 1.25;
    color += vec3(0.12, 0.38, 0.95) * smoothstep(0.46, 0.74, dust) * 0.75;
    color *= 0.62 + 0.75 * smoothstep(0.30, 0.62, dust);
    // The nearer layers also move with the blade itself.
    vec3 near = vec3(p * 0.020, 0.0);
    color += stars(d * 26.0 + near * 5.0, 0.30, time) * 1.3 + stars(d * 48.0 + near * 14.0 + 7.0, 0.30, time) * 0.8;
    color *= 1.0 + 0.7 * hit;
    line = vec3(1.0, 0.66, 0.92);
#elif WORLD == 1
    vec2 q = p * 0.34 + 0.55 * (vec2(noise(vec3(p * 0.45, 1.0)), noise(vec3(p * 0.45, 5.0))) - 0.5);
    vec4 plate = cells(q);
    float rough = noise(vec3(p * 2.2, 2.0));
    float flow = 0.75 + 0.25 * sin(time * 1.6 + plate.y * 20.0 + p.x * 0.4);
    float power = 0.34 + 0.66 * heat;
    float crack = smoothstep(0.07 + 0.22 * heat, 0.0, plate.x + (rough - 0.5) * 0.08);
    color = mix(vec3(0.045, 0.030, 0.034), vec3(0.19, 0.12, 0.11), rough * 0.6 + plate.z * 0.4) * (0.8 + 0.6 * grain);
    color += fire(crack * (power + 0.35 * hit) * flow * 1.25) * 1.5;
    // Hot from the inside: the plates themselves start to glow.
    color += vec3(0.95, 0.17, 0.03) * (exp(-plate.x * 7.0) * (0.22 + 0.75 * heat) + 0.45 * heat * heat * plate.w + 0.30 * hit * heat);
    line = mix(vec3(0.75, 0.16, 0.04), vec3(1.0, 0.72, 0.25), heat);
#elif WORLD == 2
    vec4 big = cells(p * 0.30), small = cells(p * 0.72 + 9.0);
    vec3 face = normalize(normal + (big.yzw - 0.5) * 1.5 + (small.yzw - 0.5) * 0.7);
    vec3 bounce = reflect(d, face);
    float sky = 0.5 + 0.5 * bounce.y;
    color = mix(vec3(0.15, 0.04, 0.36), vec3(0.62, 0.30, 0.95), sky * 0.65 + small.y * 0.35);
    color = mix(color, vec3(0.98, 0.62, 0.95), smoothstep(0.62, 0.95, small.w) * 0.6);
    color = mix(color, vec3(0.45, 0.75, 1.0), smoothstep(0.72, 0.98, big.z) * 0.55);
    color *= 0.62 + 0.38 * smoothstep(0.0, 0.10, small.x);
    // Glints move from facet to facet when you turn, and one runs along the blade after a hit.
    float glint = pow(max(dot(bounce, normalize(vec3(0.35, 0.80, 0.45))), 0.0), 22.0) + pow(max(dot(bounce, normalize(vec3(-0.6, 0.35, -0.7))), 0.0), 30.0);
    float along = (p.x + p.y) / 32.0;
    float sweep = hit > 0.0 ? smoothstep(0.16, 0.0, abs(along - (1.0 - hit) * 1.3)) : 0.0;
    color += vec3(1.0, 0.92, 1.0) * (glint * 0.95 + sweep * (0.5 + small.y));
    color += vec3(0.85, 0.40, 1.0) * smoothstep(0.045, 0.0, big.x) * 0.55;
    line = vec3(0.96, 0.78, 1.0);
#elif WORLD == 3
    float rough = noise(vec3(p * 1.5, 4.0));
    color = mix(vec3(0.022, 0.012, 0.050), vec3(0.13, 0.07, 0.24), rough * 0.75 + grain * 0.4);
    vec2 q = p * 0.42 + 0.8 * (vec2(noise(vec3(p * 0.5, 3.0)), noise(vec3(p * 0.5, 6.0))) - 0.5);
    float vein = abs(fbm(vec3(q, time * 0.06)) - 0.47);
    color += vec3(0.60, 0.15, 1.0) * (smoothstep(0.045, 0.0, vein) * 1.25 + exp(-vein * 22.0) * 0.30) * (0.8 + 1.2 * hit);
    vec2 stone = floor(p * 0.5), in_ = fract(p * 0.5) - 0.5;
    float lamp = step(0.86, hash(vec3(stone, 21.0))) * smoothstep(0.5, 0.36, max(abs(in_.x), abs(in_.y)));
    float beat = 0.55 + 0.45 * sin(time * 2.6 + hash(vec3(stone, 2.0)) * 6.0);
    vec3 glow = mix(vec3(0.95, 0.42, 0.10), vec3(1.0, 0.90, 0.52), noise(vec3(p * 1.9, 3.0)));
    color = mix(color, glow * (0.65 + 0.75 * beat + 0.8 * hit), lamp);
    line = mix(vec3(0.62, 0.28, 1.0), vec3(1.0, 0.70, 0.30), 0.5 + 0.5 * sin(time * 1.3 + p.y * 0.35));
#else
    // Rows slip sideways for a moment after a hit.
    float row = floor(p.y * 1.5), jump = hash(vec3(row, floor(time * 22.0), 3.0));
    vec2 q = p + vec2((jump - 0.5) * 4.0 * step(0.45, jump) * hit, 0.0);
    // A wire frame, with blocks of data that light up and move on. Both fade out before they get too small to draw.
    vec2 grid = abs(fract(q * 0.5) - 0.5), cell = floor(q * 3.0), in_ = fract(q * 3.0) - 0.5;
    float small = fwidth(p.x) + fwidth(p.y), wire = smoothstep(0.44 - small * 0.5, 0.49, max(grid.x, grid.y)) * smoothstep(0.7, 0.2, small);
    float pick = hash(vec3(cell, 5.0)), point = mix(smoothstep(0.42, 0.20, length(in_)), 0.35, smoothstep(0.10, 0.28, small));
    float block = smoothstep(0.42, 0.62, noise(vec3(q * 0.42, time * 0.35)));
    float beat = 0.55 + 0.45 * sin(time * (1.5 + 3.0 * pick) + pick * 40.0);
    float scan = smoothstep(0.75, 1.0, fract((p.x + p.y) * 0.035 - time * 0.45));
    color = vec3(0.010, 0.085, 0.190) + vec3(0.03, 0.20, 0.34) * grain + vec3(0.06, 0.48, 0.72) * wire;
    color += mix(vec3(0.10, 0.55, 1.0), vec3(0.65, 1.0, 1.0), pick) * point * (block * (0.35 + 0.75 * beat * pick) + 0.7 * scan + 0.9 * hit);
    color += vec3(0.05, 0.34, 0.58) * scan * 0.6 + vec3(0.9, 0.35, 0.95) * hit * step(0.80, jump) * 0.8;
    line = vec3(0.45, 0.95, 1.0);
#endif
    color += line * rim * (item ? 0.95 : 0.65) * (1.0 + 0.5 * hit);
    color *= 0.80 + 0.35 * smoothstep(0.02, 0.5, grain);
    // Its own light, a little dimmer in the dark so that it stays part of the scene.
    color *= 0.66 + 0.34 * max(lightMap.r, max(lightMap.g, lightMap.b));
    if (body) {
        color = mix(color, line * 1.5, 0.75 * heat * heat * heat);
        color = mix(color, base.rgb * lightMap * (0.72 + 0.28 * abs(normal.y)), state.g);
    }
    color = mix(color, line * 1.6, gone);
    fragColor = apply_fog(vec4(color, 1.0), sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor) * ColorModulator;
}
