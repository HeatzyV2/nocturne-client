#version 330

// A turning planet. fract(U), fract(V): position in the square; floor(U): its seed; floor(V): kind + 16 * mode +
// 64 * villages + 128 * clouds (0-3). Red and green of the colour: rotation.
// Kinds 0-5 are world types (default, flat, large biomes, amplified, single biome, debug), 6-10 the worlds of the
// Nocturne menu (forge, gas giant, crystal, anchor, hologram). Modes: 1 hardcore, 2 creative.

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

const float PI = 3.14159265;

int kind, mode;
float turn;
vec3 seed;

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

float fbm(vec3 p, int octaves) {
    float v = 0.0, a = 0.5;
    for (int i = 0; i < octaves; i++) {
        v += a * noise(p);
        p = p.yzx * 2.03 + 11.7;
        a *= 0.5;
    }
    return v;
}

vec3 warp(vec3 p, float amount) {
    return p + amount * (vec3(noise(p * 1.7), noise(p * 1.7 + 5.2), noise(p * 1.7 + 9.1)) - 0.5);
}

/** Distance to the edge of the cell in x, its random colour in yzw. */
vec4 cells(vec3 p) {
    vec3 base = floor(p), f = fract(p), id = vec3(0.0);
    float first = 9.0, second = 9.0;
    for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
        vec3 o = vec3(x, y, z);
        vec3 random = hash3(base + o + 40.0);
        float d = length(o + random - f);
        if (d < first) {
            second = first;
            first = d;
            id = random;
        } else if (d < second) second = d;
    }
    return vec4(second - first, id);
}

/** The sphere cut into six square faces: position on the face, face number. */
vec3 faces(vec3 q) {
    vec3 a = abs(q);
    vec3 uv = a.x > a.y && a.x > a.z ? vec3(q.yz / a.x, q.x > 0.0 ? 0.0 : 1.0)
            : a.y > a.z ? vec3(q.xz / a.y, q.y > 0.0 ? 2.0 : 3.0) : vec3(q.xy / a.z, q.z > 0.0 ? 4.0 : 5.0);
    return vec3(atan(uv.xy) * 4.0 / PI, uv.z);
}

/** From the screen to the ground: tilted axis, then the rotation of the day. */
vec3 ground(vec3 n) {
    const float tilt = 0.38;
    vec3 q = vec3(n.x * cos(tilt) + n.y * sin(tilt), -n.x * sin(tilt) + n.y * cos(tilt), n.z);
    return vec3(q.x * cos(turn) + q.z * sin(turn), q.y, -q.x * sin(turn) + q.z * cos(turn));
}

/** Height of the ground; the sea is at 0.5. */
float terrain(vec3 q) {
    if (kind == 6) return fbm(q * 7.0 + seed, 5) * 0.8;
    if (kind == 9) return fbm(q * 16.0 + seed, 3) * 0.12;
    if (kind == 1 || kind == 5 || kind == 7 || kind == 8) return 0.6;
    float scale = kind == 2 ? 1.05 : kind == 3 ? 2.5 : 1.75;
    vec3 p = warp(q * scale + seed, 0.38);
    float h = fbm(p, 6);
    h = 0.5 + (h - 0.485) * (kind == 3 ? 1.7 : 1.45);
    if (kind == 4) h = 0.53 + abs(h - 0.5) * 0.6;
    float ridge = 1.0 - abs(2.0 * noise(p * 4.3 + 3.0) - 1.0);
    ridge = ridge * ridge * (0.55 + 0.45 * noise(p * 11.0));
    return h + ridge * smoothstep(0.52, 0.66, h) * (kind == 3 ? 0.30 : 0.18);
}

float clouds(vec3 q, float amount) {
    vec3 p = warp(q * vec3(1.9, 3.1, 1.9) + seed * 0.7 + turn * 0.25, 0.6);
    float v = fbm(p, 6);
    return smoothstep(0.56 - 0.03 * amount, 0.76 - 0.03 * amount, v + 0.07 * noise(q * 26.0));
}

/** Rings of the gas giant and of the hologram; x: light, y: opacity. */
vec2 ring(float r, float angle) {
    if (kind == 7) {
        float band = smoothstep(1.26, 1.32, r) * smoothstep(1.74, 1.62, r);
        float groove = 0.35 + 0.65 * noise(vec3(r * 34.0, 3.0, 7.0)) * (0.6 + 0.4 * noise(vec3(r * 120.0, 1.0, 2.0)));
        return vec2(0.75 + 0.5 * noise(vec3(r * 50.0, 9.0, 4.0)), band * groove * (1.0 - 0.9 * smoothstep(0.03, 0.01, abs(r - 1.53))));
    }
    if (kind == 10) {
        float thin = smoothstep(0.012, 0.004, abs(r - 1.34)) + 0.5 * smoothstep(0.008, 0.003, abs(r - 1.56));
        float ticks = smoothstep(0.030, 0.024, abs(r - 1.45)) * step(0.62, fract(angle * 72.0 / PI)) * step(0.35, hash(vec3(floor(angle * 9.0 / PI), 5.0, 2.0)));
        return vec2(1.2, clamp(thin * 0.8 + ticks * 0.55, 0.0, 1.0));
    }
    return vec2(0.0);
}

vec3 heat(float t) {
    return vec3(1.0, 0.16, 0.03) * smoothstep(0.0, 0.45, t) + vec3(0.35, 0.34, 0.03) * smoothstep(0.50, 0.95, t) + vec3(0.1, 0.30, 0.25) * smoothstep(0.85, 1.0, t);
}

void main() {
    vec2 cell = floor(texCoord0);
    int code = int(cell.y + 0.5);
    kind = code & 15;
    mode = (code >> 4) & 3;
    bool villages = ((code >> 6) & 1) == 1;
    float weather = float((code >> 7) & 3);
    turn = (floor(vertexColor.r * 255.0 + 0.5) * 256.0 + floor(vertexColor.g * 255.0 + 0.5)) / 65536.0 * 2.0 * PI;
    seed = vec3(mod(cell.x, 61.0), mod(cell.x, 53.0) * 1.3, mod(cell.x, 47.0) * 1.7);

    // The square leaves room for the air, or for rings; Render2D.planet has the same numbers.
    bool ringed = kind == 7 || kind == 10;
    float extent = ringed ? 2.0 : 1.25;
    vec2 p = ((texCoord0 - cell) * 2.0 - 1.0) * extent;
    float d = length(p);
    float aa = max(length(vec2(dFdx(texCoord0.x), dFdy(texCoord0.y))) * 1.42 * extent, 1e-5);
    float coverage = clamp((1.0 - d) / aa + 0.5, 0.0, 1.0);

    vec3 air = mode == 1 ? vec3(1.0, 0.30, 0.22) : mode == 2 ? vec3(1.0, 0.82, 0.45) : vec3(0.36, 0.66, 1.0);
    if (kind == 6) air = vec3(1.0, 0.25, 0.13);
    if (kind == 7) air = vec3(1.0, 0.66, 0.78);
    if (kind == 8) air = vec3(0.80, 0.45, 1.0);
    if (kind == 9) air = vec3(1.0, 0.64, 0.24);
    if (kind == 10) air = vec3(0.25, 0.80, 1.0);

    // The menu shows the right half of its worlds: they are lit from that side.
    vec3 light = normalize(kind >= 6 ? vec3(0.34, -0.62, 0.62) : vec3(-0.52, -0.52, 0.68));
    if (kind == 0 && !villages) light = normalize(vec3(0.34, -0.62, 0.62));
    float z = sqrt(max(0.0, 1.0 - d * d));
    vec3 n = vec3(p, z);
    float facing = clamp(dot(normalize(vec3(p, 0.35)), light) * 0.7 + 0.45, 0.0, 1.0);
    float halo = (exp(-max(d - 1.0, 0.0) * 34.0) * 0.55 + exp(-max(d - 1.0, 0.0) * 11.0) * 0.42) * smoothstep(1.24, 1.05, d) * (0.12 + 0.88 * facing);

    vec4 belt = vec4(0.0);
    float beltZ = 0.0;
    vec3 axis = normalize(kind == 7 ? vec3(0.30, -0.90, 0.30) : vec3(-0.34, -0.86, 0.36));
    if (ringed) {
        beltZ = -dot(p, axis.xy) / axis.z;
        vec3 at = vec3(p, beltZ);
        vec3 side = normalize(cross(axis, vec3(0.0, 0.0, 1.0)));
        vec2 r = ring(length(at), atan(dot(at, side), dot(at, cross(axis, side))) + (kind == 10 ? turn : 0.0));
        float along = dot(at, light);
        float shade = along < 0.0 ? smoothstep(0.94, 1.04, length(at - along * light)) : 1.0;
        belt = kind == 7 ? vec4(mix(vec3(0.95, 0.72, 0.62), vec3(0.80, 0.88, 1.0), smoothstep(1.35, 1.7, length(at))) * r.x * (0.08 + 0.92 * shade), r.y * 0.85) : vec4(air * r.x, r.y);
    }
    if (coverage <= 0.0 && halo < 0.004 && belt.a < 0.004) discard;

    vec3 color = vec3(0.0);
    if (coverage > 0.0) {
        vec3 q = ground(n);
        float detail = fbm(q * 9.0 + seed, 4);
        float height = terrain(q);
        // Relief: the slope of the ground along the two directions of the screen.
        vec3 tx = normalize(cross(vec3(0.0, 1.0, 0.0), n)), ty = cross(n, tx);
        const float STEP = 0.007;
        vec3 slope = kind == 1 || kind == 5 || kind == 7 || kind == 8 || kind == 10 ? vec3(0.0) : (tx * (terrain(ground(normalize(n + tx * STEP))) - height) + ty * (terrain(ground(normalize(n + ty * STEP))) - height)) / STEP;

        vec3 surface, glow = vec3(0.0), normal = n;
        float gloss = 0.0, bump = 0.0, cover = 0.0;

        if (kind <= 5) {
            float land = smoothstep(0.5, 0.504, height);
            if (kind == 1 || kind == 4) land = 1.0;
            float cold = abs(q.y) + (detail - 0.5) * 0.35;
            float dry = land <= 0.0 ? 0.0 : fbm(q * 2.1 + seed + 40.0, 4) + 0.10 - abs(abs(q.y) - 0.28) * 0.35;
            float depth = clamp((0.5 - height) * 7.0, 0.0, 1.0);
            vec3 water = mix(vec3(0.05, 0.42, 0.52), vec3(0.012, 0.075, 0.24), sqrt(depth));
            vec3 soil = mix(vec3(0.10, 0.27, 0.07), vec3(0.24, 0.38, 0.12), smoothstep(0.35, 0.65, detail));
            soil = mix(soil, mix(vec3(0.62, 0.45, 0.24), vec3(0.80, 0.64, 0.38), detail), smoothstep(0.50, 0.60, dry));
            soil = mix(soil, vec3(0.05, 0.17, 0.08), smoothstep(0.47, 0.36, dry) * smoothstep(0.40, 0.55, detail));
            soil = mix(vec3(0.76, 0.68, 0.46), soil, smoothstep(0.502, 0.512, height));
            soil = mix(soil, mix(vec3(0.30, 0.25, 0.21), vec3(0.45, 0.41, 0.38), detail), smoothstep(0.70, 0.78, height + detail * 0.08));
            soil = mix(soil, vec3(0.92, 0.95, 1.0), smoothstep(0.84, 0.90, height + cold * 0.10 + detail * 0.05));
            bump = kind == 3 ? 0.30 : 0.22;
            if (kind == 1) {
                // Superflat: one meadow, ruled into chunks and blocks.
                vec2 grid = vec2(atan(q.x, q.z) * 12.0 / PI, asin(clamp(q.y, -1.0, 1.0)) * 12.0 / (PI * 0.5));
                vec2 edge = 0.5 - abs(fract(grid) - 0.5), fine = floor(grid * 8.0);
                float tile = hash(vec3(floor(grid) + 40.0, 3.0));
                soil = mix(vec3(0.17, 0.42, 0.11), vec3(0.30, 0.56, 0.18), tile * 0.6 + 0.4 * hash(vec3(fine, 9.0)));
                soil = mix(soil, vec3(0.62, 0.58, 0.22), step(0.90, tile) * 0.6);
                soil = mix(vec3(0.42, 0.33, 0.19), soil, smoothstep(0.02, 0.045, min(edge.x, edge.y)));
            } else if (kind == 4) {
                soil = mix(vec3(0.05, 0.17, 0.06), vec3(0.32, 0.47, 0.17), smoothstep(0.35, 0.68, detail) * 0.6 + noise(q * 34.0) * 0.4);
            } else if (kind == 5) {
                vec3 f = faces(q);
                vec2 at = (f.xy * 0.5 + 0.5) * 14.0, edge = 0.5 - abs(fract(at) - 0.5);
                soil = 0.45 + 0.4 * cos(2.0 * PI * (vec3(0.0, 0.33, 0.67) + hash(vec3(floor(at), f.z * 7.0) + 50.0)));
                soil *= 0.35 + 0.65 * smoothstep(0.04, 0.10, min(edge.x, edge.y));
                land = 1.0;
            }
            surface = mix(water, soil, land);
            float ice = kind == 1 || kind == 5 ? 0.0 : smoothstep(0.84, 0.88, cold);
            surface = mix(surface, mix(vec3(0.70, 0.84, 0.95), vec3(0.95, 0.97, 1.0), detail), ice);
            bump *= land;
            gloss = (1.0 - land) * (1.0 - ice);
            if (mode == 1) {
                surface = mix(surface, mix(vec3(0.16, 0.05, 0.05), vec3(0.42, 0.17, 0.13), height * detail * 2.2) * (0.35 + 0.65 * land), 0.94);
                float crack = abs(fbm(warp(q * 3.4 + seed + 20.0, 0.8), 5) - 0.5);
                glow = heat(smoothstep(0.045, 0.0, crack)) * 0.9 + vec3(0.5, 0.05, 0.01) * smoothstep(0.14, 0.0, crack) * 0.5;
            }
            if (mode == 2) surface *= vec3(1.14, 1.08, 0.94);
            cover = clouds(q, weather);
        } else if (kind == 6) {
            // Forge: basalt plates adrift on lava.
            vec4 plate = cells(warp(q * 2.9 + seed, 0.8) + 0.10 * (detail - 0.5));
            float edge = plate.x + (detail - 0.5) * 0.10;
            float pool = smoothstep(0.37, 0.30, fbm(q * 2.3 + seed + 12.0, 4));
            float molten = max(smoothstep(0.065, 0.0, edge), pool * (0.20 + 0.65 * noise(warp(q * 15.0, 1.5))));
            surface = mix(vec3(0.065, 0.045, 0.05), vec3(0.30, 0.19, 0.16), height * (0.55 + 0.6 * plate.y));
            surface = mix(surface, vec3(0.42, 0.13, 0.07), smoothstep(0.6, 0.9, detail + plate.z * 0.3) * 0.5);
            surface *= 1.0 - 0.7 * molten;
            glow = heat(molten) * 1.25 + vec3(0.75, 0.10, 0.02) * exp(-max(edge, 0.0) * 13.0) * 0.55;
            bump = 0.11 * (1.0 - molten);
        } else if (kind == 7) {
            // Gas giant: bands stirred by the wind, and one great storm.
            vec3 eye = normalize(vec3(sin(1.2), 0.30, cos(1.2)));
            float reach = length((q - eye) * vec3(1.0, 1.7, 1.0));
            float swirl = exp(-reach * reach * 16.0);
            float spin = swirl * 5.0;
            vec3 off = q - eye;
            vec3 s = eye + off * cos(spin) + cross(eye, off) * sin(spin);
            float lat = s.y + 0.10 * (fbm(warp(s * vec3(2.4, 5.0, 2.4) + seed, 2.2), 5) - 0.5) + swirl * 0.05;
            float band = fbm(vec3(lat * 6.5, 2.0, 5.0) + seed, 3);
            float thread = fbm(vec3(s.x * 2.2, lat * 30.0, s.z * 2.2) + seed, 4);
            surface = mix(vec3(0.93, 0.80, 0.70), vec3(0.86, 0.38, 0.50), smoothstep(0.34, 0.50, band));
            surface = mix(surface, vec3(0.36, 0.27, 0.62), smoothstep(0.50, 0.64, band));
            surface = mix(surface, vec3(0.30, 0.70, 0.78), smoothstep(0.42, 0.40, band) * smoothstep(0.35, 0.39, band) * 0.8);
            surface *= 0.62 + 0.75 * thread;
            surface = mix(surface, vec3(1.0, 0.90, 0.80), smoothstep(0.35, 0.95, swirl) * 0.65);
            surface = mix(surface, vec3(0.32, 0.55, 0.78), smoothstep(0.62, 0.98, abs(q.y)) * 0.8);
        } else if (kind == 8) {
            // Crystal: shards of two sizes, each with its own face to the light.
            vec4 big = cells(q * 3.6 + seed), small = cells(q * 9.0 + seed);
            vec3 tiltBig = big.yzw - 0.5, tiltSmall = small.yzw - 0.5;
            normal = normalize(n + tiltBig * 1.15 + tiltSmall * 0.65);
            float tone = big.y * 0.6 + small.z * 0.4;
            surface = mix(vec3(0.16, 0.05, 0.36), vec3(0.62, 0.32, 0.95), tone);
            surface = mix(surface, vec3(0.98, 0.62, 0.92), smoothstep(0.70, 0.95, small.w) * 0.75);
            surface = mix(surface, vec3(0.42, 0.70, 1.0), smoothstep(0.80, 0.98, big.z) * 0.6);
            surface *= 0.55 + 0.45 * smoothstep(0.0, 0.10, small.x);
            float seam = smoothstep(0.045, 0.0, big.x);
            glow = vec3(0.95, 0.42, 1.0) * (seam * 0.95 + exp(-big.x * 15.0) * 0.30) + vec3(0.62, 0.22, 0.95) * smoothstep(0.88, 1.0, small.y) * 0.7;
            gloss = 1.6;
        } else if (kind == 9) {
            // Anchor: crying obsidian in cut blocks, charged with glowstone.
            vec3 f = faces(q);
            vec2 at = (f.xy * 0.5 + 0.5) * 7.0, id = floor(at), in_ = fract(at) - 0.5;
            float pick = hash(vec3(id, f.z * 7.0) + seed), charge = step(0.80, pick);
            float edge = 0.5 - max(abs(in_.x), abs(in_.y));
            surface = mix(vec3(0.035, 0.022, 0.075), vec3(0.17, 0.10, 0.30), detail * 0.8 + 0.25 * hash(vec3(id, 20.0 + f.z)));
            surface *= 0.75 + 0.5 * smoothstep(0.42, 0.62, noise(q * 26.0));
            float tears = smoothstep(0.055, 0.0, abs(fbm(warp(q * 5.0 + seed, 1.2), 4) - 0.5)) * smoothstep(0.45, 0.6, noise(q * 3.0 + 7.0));
            float lamp = charge * smoothstep(0.07, 0.13, edge);
            vec3 stone = mix(vec3(0.95, 0.42, 0.10), vec3(1.0, 0.92, 0.55), smoothstep(0.35, 0.7, noise(q * 30.0 + 3.0)));
            surface = mix(surface, stone * 0.6, lamp);
            glow = stone * lamp * 0.75 + vec3(0.58, 0.16, 1.0) * tears * (1.0 - lamp) * 1.1;
            glow += vec3(1.0, 0.55, 0.14) * smoothstep(0.022, 0.008, edge) * (0.35 + 0.65 * step(0.45, hash(vec3(id, 31.0 + f.z))));
            float bevel = smoothstep(0.10, 0.03, edge);
            vec2 dir = abs(in_.x) > abs(in_.y) ? vec2(sign(in_.x), 0.0) : vec2(0.0, sign(in_.y));
            vec3 lean = f.z < 1.5 ? vec3(0.0, dir) : f.z < 3.5 ? vec3(dir.x, 0.0, dir.y) : vec3(dir, 0.0);
            // Back from the ground to the screen: the transpose of ground().
            lean = vec3(lean.x * cos(turn) - lean.z * sin(turn), lean.y, lean.x * sin(turn) + lean.z * cos(turn));
            lean = vec3(lean.x * cos(0.38) - lean.y * sin(0.38), lean.x * sin(0.38) + lean.y * cos(0.38), lean.z);
            normal = normalize(n + lean * bevel * 0.9);
            bump = 0.10;
            gloss = 0.8 * (1.0 - lamp);
        } else {
            // Hologram: continents written in points of light over dark glass.
            float land = smoothstep(0.5, 0.505, height);
            vec3 f = faces(q);
            vec2 at = (f.xy * 0.5 + 0.5) * 46.0, id = floor(at);
            float pick = hash(vec3(id, f.z * 7.0) + 60.0);
            float point = smoothstep(0.40, 0.26, length(fract(at) - 0.5));
            surface = mix(vec3(0.012, 0.045, 0.12), vec3(0.03, 0.14, 0.27), land);
            float beat = 0.75 + 0.25 * sin(turn * 60.0 + pick * 40.0);
            glow = mix(vec3(0.10, 0.55, 0.95), vec3(0.55, 0.98, 1.0), pick) * point * land * (0.35 + 0.75 * pick) * beat;
            glow += vec3(1.0, 0.72, 0.30) * point * land * step(0.965, pick) * 1.2;
            glow += vec3(0.30, 0.90, 1.0) * smoothstep(0.012, 0.0, abs(height - 0.5)) * 0.75;
            vec2 globe = vec2(atan(q.x, q.z) * 9.0 / PI, asin(clamp(q.y, -1.0, 1.0)) * 9.0 / PI);
            vec2 line = abs(fract(globe) - 0.5) / max(fwidth(globe), vec2(1e-4));
            line.x = abs(q.y) > 0.97 || fwidth(globe.x) > 1.0 ? 9.0 : line.x;
            glow += vec3(0.10, 0.42, 0.75) * smoothstep(1.6, 0.4, min(line.x, line.y)) * 0.5;
            // A radar sweep crosses the globe.
            float sweep = fract(atan(q.x, q.z) / (2.0 * PI) - turn * 3.0);
            glow += vec3(0.12, 0.60, 0.90) * pow(sweep, 9.0) * (0.25 + 0.5 * land);
            gloss = 0.7;
        }

        normal = normalize(normal - (slope - n * dot(slope, n)) * bump);
        float sun = dot(n, light), lit = max(dot(normal, light), 0.0);
        float day = smoothstep(-0.12, 0.28, sun), night = 1.0 - smoothstep(-0.16, 0.10, sun);
        // Low sun is warm; the night side keeps a little sky light.
        vec3 sunlight = mix(vec3(1.0, 0.50, 0.28), vec3(1.0, 0.97, 0.92), smoothstep(0.0, 0.40, sun)) * day;
        float shade = 1.0;
        if (kind <= 5 && sun > -0.12) shade -= 0.55 * clouds(ground(normalize(n + (light - n * sun) * 0.022)), weather);
        if (kind == 7) {
            float reach = -dot(n, axis) / dot(light, axis);
            if (reach > 0.0) shade -= 0.6 * ring(length(n + reach * light), 0.0).y;
        }
        color = surface * (sunlight * (0.10 + 1.45 * lit) * shade + (air * 0.5 + 0.5) * (0.045 + 0.05 * z));
        vec3 halfway = normalize(light + vec3(0.0, 0.0, 1.0));
        float mirror = max(dot(normal, halfway), 0.0);
        color += sunlight * gloss * (pow(mirror, 90.0) * 0.75 + pow(mirror, 14.0) * 0.10) * shade;
        color += glow * (kind <= 5 ? 0.30 + 0.9 * night : 0.70 + 0.45 * night);
        if (villages && kind <= 5 && night > 0.0) {
            float land = kind == 1 || height > 0.505 ? 1.0 : 0.0;
            float town = smoothstep(0.55, 0.66, fbm(q * 5.0 + seed + 70.0, 3)) * smoothstep(0.55, 0.80, noise(q * 75.0));
            color += vec3(1.0, 0.70, 0.32) * (town * 1.5 + step(0.985, hash(floor(q * 60.0) + seed)) * 0.5) * land * night;
        }
        vec3 white = mode == 1 ? vec3(0.45, 0.30, 0.30) : vec3(0.95, 0.97, 1.0);
        color = mix(color, white * (sunlight * (0.35 + 0.80 * max(sun, 0.0)) + 0.03), cover * 0.88);
        // Air, thicker towards the edge.
        float rim = 1.0 - z;
        color += air * (pow(rim, 2.2) * 0.55 + pow(rim, 6.0) * 0.55) * (0.10 + 0.90 * day);
        color = 1.0 - exp(-color * 1.45);
    }

    float a = coverage + halo * (1.0 - coverage);
    vec3 rgb = color * coverage + mix(air, vec3(1.0), 0.15) * halo * (1.0 - coverage);
    // The rings pass in front of the globe or behind it.
    float front = d > 1.0 || beltZ > z ? 1.0 : 1.0 - coverage;
    // Beyond the globe the rings are a backdrop: names are written over them.
    belt.a *= front * (d > 1.0 ? 0.42 : 1.0);
    rgb = belt.rgb * belt.a + rgb * (1.0 - belt.a);
    a = belt.a + a * (1.0 - belt.a);
    fragColor = vec4(rgb / max(a, 1e-4), a * vertexColor.a) * texture(Sampler0, vec2(0.5)) * ColorModulator;
}
