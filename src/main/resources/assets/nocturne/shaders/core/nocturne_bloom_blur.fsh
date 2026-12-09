#version 330

uniform sampler2D InSampler;

in vec2 texCoord;
out vec4 fragColor;

float gaussian(float x, float sigmaSquared) {
    return exp(-0.5 * (x * x) / sigmaSquared);
}

vec3 sample_bloom(vec2 uv) {
    if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) {
        return vec3(0.0);
    }
    return texture(InSampler, uv).rgb;
}

void main() {
    vec2 texelSize = 1.0 / vec2(textureSize(InSampler, 0));
#if BLOOM_HORIZONTAL == 1
    vec2 direction = vec2(texelSize.x, 0.0);
#else
    vec2 direction = vec2(0.0, texelSize.y);
#endif
    float radius = float(BLOOM_RADIUS_PIXELS);
    float spread = radius * 0.85;
    float sigma = max(0.85, spread * 0.56);
    float sigmaSquared = max(sigma * sigma, 0.0001);
    vec3 sum = sample_bloom(texCoord);
    float weightSum = 1.0;
    for (int i = 1; i <= 6; i++) {
        float dist = float(i) * spread / 6.0;
        float weight = gaussian(dist, sigmaSquared);
        vec2 offset = direction * dist;
        sum += (sample_bloom(texCoord - offset) + sample_bloom(texCoord + offset)) * weight;
        weightSum += weight * 2.0;
    }
    fragColor = vec4(sum / max(weightSum, 0.0001), 1.0);
}
