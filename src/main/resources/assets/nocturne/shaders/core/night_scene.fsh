#version 330

// Nocturne's night landscape, in one full-screen pass: sky, milky way, stars, aurora, two mountain ranges, a lake
// that reflects them and a pine forest in front. The landscape is a closed loop: every noise repeats after one turn
// of the camera (pan 0..1), so the camera can keep turning for ever. Heights go from 0 (top) to 1 (bottom).

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};

in vec2 screen;
flat in float time;
flat in vec3 lightA;
flat in vec3 lightB;
flat in float strength;
flat in float radius;
flat in vec2 moon;
flat in float pan;
flat in float zoom;

out vec4 fragColor;

const float WATER = 0.775;

// pow() of a negative number is undefined.
float sq(float v) {
    return v * v;
}

float hash(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

float noise1(float x, float period, float seed) {
    float i = floor(x), f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    return mix(hash(vec2(mod(i, period), seed)), hash(vec2(mod(i + 1.0, period), seed)), f);
}

float noise2(vec2 p, float period) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float x0 = mod(i.x, period), x1 = mod(i.x + 1.0, period);
    return mix(mix(hash(vec2(x0, i.y)), hash(vec2(x1, i.y)), f.x),
               mix(hash(vec2(x0, i.y + 1.0)), hash(vec2(x1, i.y + 1.0)), f.x), f.y);
}

float fbm(vec2 p, float period) {
    float v = 0.0, a = 0.5;
    for (int i = 0; i < 4; i++) {
        v += a * noise2(p, period);
        p = vec2(p.x * 2.0, p.y * 2.0 + 17.3);
        period *= 2.0;
        a *= 0.5;
    }
    return v;
}

// Crest heights, x in screen heights from the centre.
float farRidge(float x) {
    float s = x * 2.2 + pan * 4.0;
    float v = 0.0, a = 0.55, period = 4.0;
    for (int i = 0; i < 5; i++) {
        v += a * (1.0 - abs(noise1(s, period, 11.0 + float(i)) * 2.0 - 1.0));
        s *= 2.0;
        period *= 2.0;
        a *= 0.47;
    }
    return 0.80 - v * 0.27;
}

float midRidge(float x) {
    float s = x * 1.9 + pan * 6.0;
    float v = noise1(s, 6.0, 31.0) * 0.6 + noise1(s * 2.0, 12.0, 32.0) * 0.25
            + noise1(s * 5.0, 30.0, 33.0) * 0.09 + noise1(s * 14.0, 84.0, 34.0) * 0.035;
    return 0.785 - v * 0.105;
}

// A row of pines on a gentle hill: how much of the pixel is covered. turns: cells per camera turn.
float forest(vec2 p, float lift, float ground, float density, float turns, float size, float seed, float px) {
    float s = p.x * density + pan * turns;
    float hill = ground - lift - 0.05 * noise1(s * 0.125, turns * 0.125, seed);
    float cover = smoothstep(-px, px, p.y - hill);
    float cell = floor(s);
    for (float k = -1.0; k <= 1.0; k++) {
        float id = mod(cell + k, turns);
        float r1 = hash(vec2(id, seed + 1.0)), r2 = hash(vec2(id, seed + 2.0));
        float height = size * (0.35 + 0.65 * r1);
        float dx = abs(s - (cell + k + 0.5 + (r2 - 0.5) * 0.7)) / density;
        float down = p.y - (hill - height);
        if (down < 0.0 || r1 < 0.12) continue;
        // Branches: a saw-toothed cone.
        float t = down / height;
        float tooth = fract(t * (6.0 + 3.0 * r2));
        float half_ = height * (0.02 + 0.20 * t) * (0.62 + 0.38 * tooth);
        cover = max(cover, 1.0 - smoothstep(-px, px, dx - half_));
    }
    return cover;
}

float stars(vec2 p, float cells, float turns, float threshold, float size) {
    vec2 q = vec2(p.x * cells + pan * turns, p.y * cells);
    vec2 id = floor(q);
    id.x = mod(id.x, turns);
    float h = hash(id + 3.7);
    if (h < threshold) return 0.0;
    vec2 at = 0.2 + 0.6 * vec2(hash(id + 11.1), hash(id + 27.9));
    float d = length(fract(q) - at) / cells;
    float b = (h - threshold) / (1.0 - threshold);
    float twinkle = 0.65 + 0.35 * sin(time * (0.8 + 2.4 * hash(id + 5.5)) + h * 90.0);
    float r = size * (0.5 + b);
    return twinkle * (0.35 + 0.65 * b) * (exp(-d * d / (r * r)) + 0.10 * b * exp(-d / (r * 4.0)) * smoothstep(0.2, 0.05, d * cells));
}

vec3 sky(vec2 p, float px, bool full) {
    vec3 zenith = lightA * 0.115 + vec3(0.008, 0.010, 0.034);
    vec3 horizon = mix(lightA, lightB, 0.35) * 0.36 + vec3(0.012, 0.012, 0.040);
    float t = clamp(p.y / 0.74, 0.0, 1.0);
    vec3 c = mix(zenith, horizon, t * t * (0.55 + 0.45 * t));
    c += lightB * 0.16 * exp(-abs(p.y - 0.72) * 9.0) * (0.4 + 0.6 * min(strength, 1.0));

    float dim = 1.0 - smoothstep(0.35, 0.72, p.y);
    float starry = 0.0;
    if (full) {
        // Milky way: a bright, dusty band that undulates once around the landscape.
        float s = p.x * 1.1 + pan * 3.0;
        float centre = 0.26 + 0.13 * sin(s * 2.0943951);
        float band = exp(-sq((p.y - centre) / (0.17 * sqrt(max(radius, 0.2)))));
        float dust = fbm(vec2(s * 3.0, p.y * 3.3 + 4.0), 9.0);
        float fine = fbm(vec2(s * 9.0, p.y * 9.0 + 9.0), 27.0);
        float milk = band * smoothstep(0.28, 0.85, dust * 0.65 + fine * 0.5);
        vec3 tone = mix(lightA, lightB, smoothstep(0.35, 0.65, dust));
        c += tone * milk * 0.42 * strength;
        c += mix(tone, vec3(1.0), 0.6) * pow(milk, 3.0) * 0.55 * strength;
        c *= 1.0 - 0.45 * band * smoothstep(0.52, 0.75, fine);
        starry = milk;

        // Aurora: curtains lit from their lower edge, with vertical rays.
        for (int i = 0; i < 2; i++) {
            float fi = float(i);
            float q = p.x * 1.3 + pan * 5.0;
            float edge = 0.47 + 0.05 * fi - 0.13 * noise1(q + time * 0.035 * (1.0 - fi * 0.4), 5.0, 50.0 + fi)
                       + 0.022 * sin(q * 3.7699112 + time * 0.25 + fi * 2.0);
            float up = edge - p.y;
            float rays = noise1(q * 11.0 + time * 0.22 + fi * 40.0, 55.0, 60.0) * 0.6 + noise1(q * 31.0 - time * 0.3, 155.0, 61.0) * 0.4;
            float patchy = smoothstep(0.25, 0.8, noise1(q * 0.8 - time * 0.03 + fi * 9.0, 4.0, 62.0 + fi));
            float glow = smoothstep(-0.012, 0.02, up) * exp(-max(up, 0.0) * (5.5 + 5.0 * rays) / max(radius, 0.2));
            vec3 hue = mix(mix(lightB, vec3(0.55, 1.0, 0.85), 0.25), lightA, clamp(up * 5.0, 0.0, 1.0));
            c += hue * glow * patchy * (0.35 + 0.9 * rays) * (0.50 - 0.18 * fi) * strength;
        }
    }

    float st = stars(p, 34.0, 136.0, 0.72, max(0.0011, px * 0.75))
             + stars(p, 15.0, 90.0, 0.86, max(0.0019, px)) * 1.3;
    if (full) st += stars(p, 80.0, 240.0, 0.80 - 0.35 * starry, max(0.0007, px * 0.6)) * 0.45;
    c += mix(vec3(1.0), lightB, 0.22) * st * dim;

    // The light of the moon in the air.
    float md = length((p - moon) * vec2(1.0, 1.1));
    c += mix(lightA, vec3(1.0), 0.45) * (0.17 * exp(-md * 7.0) + 0.05 * exp(-md * 2.4));
    return c;
}

// Sky and both mountain ranges: what the lake reflects.
vec3 distance_(vec2 p, float px, bool full) {
    vec2 back = moon + (p - moon) / (1.0 + zoom * 0.35);
    vec3 haze = mix(lightA, lightB, 0.4) * 0.26 + vec3(0.02, 0.02, 0.05);
    float lit = exp(-sq(back.x - moon.x) * 2.2);

    vec2 q = vec2(0.0, 0.7) + (p - vec2(0.0, 0.7)) / (1.0 + zoom * 0.6);
    float h2 = midRidge(q.x);
    float in2 = smoothstep(-px, px, q.y - h2);
    vec3 c = vec3(0.0);
    if (in2 < 1.0) {
        float h1 = farRidge(back.x);
        float in1 = smoothstep(-px, px, back.y - h1);
        if (in1 < 1.0) c = sky(back, px, full);
        float below = back.y - h1;
        // Moonlit snow on the slopes facing the light, melting into the haze of the valley.
        float slope = (farRidge(back.x + 0.006) - farRidge(back.x - 0.006)) / 0.012;
        float crag = noise2(vec2((back.x * 2.2 + pan * 4.0) * 14.0 + below * 30.0, back.y * 26.0), 56.0)
                   + 0.5 * noise2(vec2((back.x * 2.2 + pan * 4.0) * 36.0 - below * 60.0, back.y * 60.0), 144.0) - 0.75;
        float face = clamp(0.5 + slope * 0.40 * clamp((back.x - moon.x) * 5.0, -1.0, 1.0) + crag * 0.9, 0.0, 1.0);
        vec3 rock = lightA * 0.075 + vec3(0.012, 0.013, 0.032);
        rock += mix(lightA, vec3(1.0), 0.55) * face * exp(-max(below, 0.0) * 26.0) * (0.06 + 0.16 * lit);
        rock = mix(rock, haze, smoothstep(0.0, 0.17, below) * 0.85);
        c = mix(c, rock, in1);
    }
    float under = q.y - h2;
    vec3 hill = lightA * 0.060 + vec3(0.008, 0.009, 0.026);
    hill += mix(lightA, vec3(1.0), 0.4) * exp(-max(under, 0.0) * 220.0) * 0.16 * lit;
    hill = mix(hill, haze * 0.8, smoothstep(0.0, 0.09, under) * 0.55);
    return mix(c, hill, in2);
}

void main() {
    float px = max(abs(dFdy(screen.y)), 1e-5);
    float aspect = px / max(abs(dFdx(screen.x)), 1e-6);
    vec2 p = vec2((screen.x - 0.5) * aspect, screen.y);
    bool full = radius > 0.0;

    vec2 f = vec2(0.0, 0.62) + (p - vec2(0.0, 0.62)) / (1.0 + zoom * 1.5);
    // The bank rises at the right edge: the main menu's character stands there.
    float bank = 0.085 * smoothstep(0.62, 0.26, aspect * 0.5 - p.x);
    float trees = forest(f, bank, 1.0, 11.0, 88.0, 0.15, 70.0, px);
    vec3 c = vec3(0.0);
    if (trees < 1.0) {
        vec2 m = vec2(0.0, 0.70) + (p - vec2(0.0, 0.70)) / (1.0 + zoom * 0.9);
        if (m.y < WATER) {
            c = distance_(p, px, full);
        } else {
            // The lake: the landscape upside down, stretched by ripples that grow towards the viewer.
            float d = m.y - WATER;
            float persp = 1.0 / (d + 0.02);
            float w1 = noise2(vec2(m.x * persp * 0.9 + time * 0.25, persp * 2.6 + time * 0.9), 1e5) - 0.5;
            float w2 = noise2(vec2(m.x * persp * 2.3 - time * 0.4, persp * 6.0 + time * 1.7), 1e5) - 0.5;
            vec2 r = vec2(m.x + (w1 * 0.030 + w2 * 0.012) * (0.4 + d * 7.0), WATER - d * 1.55 + (w1 + w2 * 0.5) * (0.010 + d * 0.22));
            c = distance_(r, px * 2.0, full) * (0.92 - d * 0.9);
            c += lightA * 0.030 + vec3(0.002, 0.003, 0.012);
            // Moonlight glittering in a column below the moon.
            float column = exp(-sq((m.x - moon.x) / (0.045 + d * 0.55)));
            float glitter = smoothstep(0.10, 0.42, w1 * 0.7 + w2 * 0.8);
            c += mix(lightA, vec3(1.0), 0.6) * column * (glitter * 0.55 + 0.05);
            c += mix(lightA, lightB, 0.5) * 0.10 * exp(-d * 90.0);
        }
        // Mist lying on the water, drifting.
        if (full) {
            float mist = fbm(vec2(p.x * 2.0 + pan * 24.0 + time * 0.02, p.y * 9.0 - time * 0.015), 24.0);
            c += (mix(lightA, lightB, 0.5) * 0.5 + 0.12) * smoothstep(0.35, 0.85, mist) * exp(-sq((p.y - 0.775) / 0.045)) * 0.42;
        }
        // Pines on the far shore.
        float shore = forest(vec2(m.x, m.y + 0.001), 0.0, 0.812, 42.0, 256.0, 0.050, 90.0, px);
        shore *= smoothstep(0.42, 0.70, abs(m.x) + 0.12 * noise1(m.x * 3.0 + pan * 18.0, 18.0, 95.0));
        c = mix(c, lightA * 0.045 + vec3(0.006, 0.007, 0.020), shore * 0.94);
    }
    c = mix(c, lightA * 0.022 + vec3(0.004, 0.004, 0.013), trees);

    vec2 v = screen - 0.5;
    c *= 1.0 - dot(v, v) * 0.40;
    c = c / (1.0 + max(c - 0.75, 0.0));
    // Less than one step of noise, against banding in the dark gradients.
    c += (hash(gl_FragCoord.xy + fract(time) * 61.0) - 0.5) / 255.0;
    fragColor = vec4(c, 1.0) * ColorModulator;
}
