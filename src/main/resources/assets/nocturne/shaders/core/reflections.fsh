#version 330

// Nocturne - Reflections: screen-space reflections on upward-facing surfaces, with a Fresnel falloff and
// light ripples in world space. Runs once per frame over the finished world, before the hand is drawn.

uniform sampler2D SceneSampler;
uniform sampler2D DepthSampler;

layout(std140) uniform NocturneReflections {
    mat4 Proj;
    mat4 InvProj;
    mat4 InvView;
    vec4 Up;       // xyz: world up in view space
    vec4 Screen;   // xy: size in pixels, z: strength, w: time in seconds
    vec4 Camera;   // xyz: camera position modulo 512, w: ripple amount
    vec4 Sky;      // rgb: fog colour used where a ray leaves the screen, a: max distance
};

in vec2 texCoord;
out vec4 fragColor;

vec3 viewPos(vec2 uv, float depth) {
    vec4 p = InvProj * vec4(uv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    return p.xyz / p.w;
}

vec3 projectUv(vec3 v) {
    vec4 c = Proj * vec4(v, 1.0);
    return vec3(c.xy / c.w * 0.5 + 0.5, c.w);
}

float hash(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

float noise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash(i), b = hash(i + vec2(1, 0)), c = hash(i + vec2(0, 1)), d = hash(i + vec2(1, 1));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

float waves(vec2 p, float t) {
    return noise(p * 1.7 + vec2(t * 0.35, t * 0.22)) * 0.6 + noise(p * 4.3 - vec2(t * 0.5, -t * 0.31)) * 0.4;
}

void main() {
    vec4 scene = texture(SceneSampler, texCoord);
    float depth = texture(DepthSampler, texCoord).r;
    fragColor = scene;
    if (depth >= 0.99999) return;

    vec3 P = viewPos(texCoord, depth);
    float dist = length(P);
    float maxDistance = Sky.a;
    float fade = 1.0 - smoothstep(maxDistance * 0.55, maxDistance, dist);
    if (fade <= 0.0) return;

    // surface normal from the depth of the neighbouring pixels (the smaller difference avoids silhouettes)
    vec2 px = 1.0 / Screen.xy;
    vec3 Pr = viewPos(texCoord + vec2(px.x, 0.0), texture(DepthSampler, texCoord + vec2(px.x, 0.0)).r);
    vec3 Pl = viewPos(texCoord - vec2(px.x, 0.0), texture(DepthSampler, texCoord - vec2(px.x, 0.0)).r);
    vec3 Pu = viewPos(texCoord + vec2(0.0, px.y), texture(DepthSampler, texCoord + vec2(0.0, px.y)).r);
    vec3 Pd = viewPos(texCoord - vec2(0.0, px.y), texture(DepthSampler, texCoord - vec2(0.0, px.y)).r);
    vec3 dx = abs(Pr.z - P.z) < abs(P.z - Pl.z) ? Pr - P : P - Pl;
    vec3 dy = abs(Pu.z - P.z) < abs(P.z - Pd.z) ? Pu - P : P - Pd;
    vec3 N = normalize(cross(dx, dy));
    if (dot(N, Up.xyz) < 0.0) N = -N;
    float flatness = dot(N, Up.xyz);
    if (flatness < 0.94) return;

    // ripples, anchored in the world
    vec3 world = (InvView * vec4(P, 1.0)).xyz + Camera.xyz;
    float t = Screen.w;
    vec2 wp = world.xz;
    float e = 0.08;
    float h = waves(wp, t);
    vec2 grad = vec2(waves(wp + vec2(e, 0.0), t) - h, waves(wp + vec2(0.0, e), t) - h) / e;
    vec3 tilt = (transpose(InvView) * vec4(grad.x, 0.0, grad.y, 0.0)).xyz;
    N = normalize(N - tilt * 0.018 * Camera.w);

    vec3 V = normalize(P);
    vec3 R = normalize(reflect(V, N));
    float ndv = max(dot(-V, N), 0.0);
    float fresnel = 0.06 + 0.94 * pow(1.0 - ndv, 5.0);

    // ray march in view space, growing steps, then refine the hit
    vec3 ray = P + N * 0.02 * (1.0 + dist * 0.01);
    float stepLen = 0.08 + dist * 0.012;
    vec3 hitColor = Sky.rgb;
    float hit = 0.0;
    vec3 prev = ray;
    for (int i = 0; i < 48; i++) {
        prev = ray;
        ray += R * stepLen;
        stepLen *= 1.1;
        vec3 uvz = projectUv(ray);
        if (uvz.z <= 0.0 || uvz.x < 0.0 || uvz.x > 1.0 || uvz.y < 0.0 || uvz.y > 1.0) break;
        float sceneDepth = texture(DepthSampler, uvz.xy).r;
        vec3 S = viewPos(uvz.xy, sceneDepth);
        float diff = S.z - ray.z; // > 0: the ray is behind the surface
        if (diff > 0.0 && diff < stepLen * 2.5 + 0.2) {
            vec3 a = prev, b = ray;
            for (int k = 0; k < 6; k++) {
                vec3 m = (a + b) * 0.5;
                vec3 mu = projectUv(m);
                vec3 Sm = viewPos(mu.xy, texture(DepthSampler, mu.xy).r);
                if (Sm.z - m.z > 0.0) b = m; else a = m;
            }
            vec2 uv = projectUv(b).xy;
            vec2 edge = smoothstep(vec2(0.0), vec2(0.08), uv) * (1.0 - smoothstep(vec2(0.92), vec2(1.0), uv));
            float sky = step(0.99999, texture(DepthSampler, uv).r);
            hitColor = mix(texture(SceneSampler, uv).rgb, Sky.rgb, (1.0 - edge.x * edge.y) * (1.0 - sky));
            hit = 1.0;
            break;
        }
    }
    // rays that leave the screen upwards see the sky
    float skyward = smoothstep(0.0, 0.35, dot(R, Up.xyz));
    float weight = Screen.z * fade * smoothstep(0.94, 0.985, flatness) * mix(0.35, 1.0, fresnel);
    weight *= hit > 0.5 ? 1.0 : 0.55 * skyward;
    vec3 tinted = hitColor * mix(vec3(1.0), scene.rgb * 1.6 + 0.2, 0.25);
    fragColor = vec4(mix(scene.rgb, tinted, clamp(weight, 0.0, 0.85)), scene.a);
}
