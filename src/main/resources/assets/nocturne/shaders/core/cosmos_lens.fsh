#version 330

// Nocturne - Cosmos: bends the finished picture around black holes (kind 0) and shock waves (kind 1).
// Runs only during an execution, before the hand is drawn. What stands in front of the effect is never touched.

uniform sampler2D SceneSampler;
uniform sampler2D DepthSampler;

layout(std140) uniform NocturneLens {
    mat4 Proj;
    mat4 InvProj;
    vec4 Center[4];   // view space, w: radius in blocks
    vec4 Look[4];     // x: kind, y: strength 0 to 1, z: seconds, w: thickness of the wave
    vec4 Axis[4];     // xyz: axis of the disc in view space
    vec4 Hot[4];
    vec4 Cold[4];
    vec4 Info;        // x: how many
};

in vec2 texCoord;
out vec4 fragColor;

vec3 viewPos(vec2 uv, float depth) {
    vec4 p = InvProj * vec4(uv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    return p.xyz / p.w;
}

vec2 screenOf(vec3 v) {
    vec4 c = Proj * vec4(v, 1.0);
    return c.xy / max(c.w, 0.001) * 0.5 + 0.5;
}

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

/** Never picks something that stands in front of the effect. */
vec3 behind(vec2 uv, float nearest) {
    vec2 at = clamp(uv, vec2(0.002), vec2(0.998));
    return length(viewPos(at, texture(DepthSampler, at).r)) < nearest ? texture(SceneSampler, texCoord).rgb : texture(SceneSampler, at).rgb;
}

/** Light of the disc where the ray crosses it. rho: distance to the hole, in radii. */
vec4 disc(vec3 q, float rho, vec3 v, vec3 axis, vec3 side, vec3 other, int i) {
    float angle = atan(dot(q, other), dot(q, side));
    float turn = Look[i].z * 9.0 / pow(rho, 1.5);
    float streak = noise(vec2(rho * 5.0, 1.0)) * 0.45 + 0.55 * noise(vec2(cos(angle + turn), sin(angle + turn)) * rho * 1.8 + rho * 2.2);
    float body = smoothstep(1.35, 1.9, rho) * smoothstep(4.6, 2.3, rho) * (0.35 + 0.9 * streak);
    // The side that comes towards you is brighter.
    float beam = 1.0 + 0.65 * dot(normalize(cross(axis, q)), -v);
    vec3 color = mix(mix(Hot[i].rgb, vec3(1.0), 0.65 * smoothstep(2.4, 1.5, rho)), Cold[i].rgb, smoothstep(2.0, 4.2, rho));
    return vec4(color * body * beam * 1.3, clamp(body * 0.85, 0.0, 1.0)) * Look[i].y;
}

void main() {
    vec3 scene = texture(SceneSampler, texCoord).rgb;
    vec3 here = viewPos(texCoord, texture(DepthSampler, texCoord).r);
    float sceneAt = length(here);
    vec3 dir = here / sceneAt;
    vec3 color = scene;
    for (int i = 0; i < int(Info.x + 0.5); i++) {
        vec3 center = Center[i].xyz;
        float r = Center[i].w, along = dot(center, dir);
        float b = length(dir * along - center);
        if (Look[i].x > 0.5) {
            // A thin shell of bent light that runs outwards.
            float k = (b - r) / Look[i].w;
            if (along <= 0.0 || abs(k) > 3.0 || along > sceneAt + 0.2) continue;
            float wave = exp(-k * k) * Look[i].y;
            vec3 push = normalize(dir * along - center + 1e-4);
            color = behind(screenOf(dir * along - push * wave * r * 0.22), along * 0.6);
            // Mixed in rather than added: by day it must not turn the screen white.
            color = mix(color, mix(Hot[i].rgb, vec3(1.0), 0.45), wave * 0.32);
            continue;
        }
        const float REACH = 6.5;
        if (along <= 0.0 || b > r * REACH || r < 0.01) continue;
        float enter = max(along - r * REACH, 0.0);
        if (enter > sceneAt) continue;
        // The path of the light, step by step, in radii of the hole.
        vec3 p = (dir * enter - center) / r, v = dir;
        vec3 axis = Axis[i].xyz, side = normalize(cross(axis, vec3(0.31, 0.17, 0.93))), other = cross(axis, side);
        float momentum = dot(cross(p, v), cross(p, v)), gone = enter, pull = 1.5 * Look[i].y;
        vec4 light = vec4(0.0);
        bool swallowed = false, stopped = false;
        for (int s = 0; s < 40; s++) {
            float far = length(p);
            if (far < 1.0) {
                swallowed = true;
                break;
            }
            if (far > REACH * 1.02 && dot(p, v) > 0.0) break;
            float stride = clamp(far * 0.16, 0.10, 0.75);
            if (gone > sceneAt) {
                // A wall, the ground or the body: the light comes from there.
                stopped = true;
                break;
            }
            vec3 was = p;
            v = normalize(v - pull * momentum * p / pow(far, 5.0) * stride);
            p += v * stride;
            gone += stride * r;
            float before = dot(was, axis), after = dot(p, axis);
            if (before * after < 0.0) {
                vec3 q = mix(was, p, before / (before - after));
                float rho = length(q);
                if (rho < 4.7) {
                    vec4 d = disc(q, rho, v, axis, side, other, i);
                    light += d * (1.0 - light.a);
                }
            }
        }
        vec3 back;
        if (swallowed) back = vec3(0.0);
        else if (stopped) back = color;
        else {
            float left = max(sceneAt - gone, r * 2.0);
            vec3 bent = behind(screenOf(center + p * r + v * left), along - r * 1.5);
            back = mix(bent, color, smoothstep(REACH * 0.72, REACH * 0.98, b / r));
        }
        color = back * (1.0 - light.a) + light.rgb;
    }
    fragColor = vec4(color, 1.0);
}
