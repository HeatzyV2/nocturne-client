#version 330

uniform sampler2D BloomSampler;

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec3 bloomColor = texture(BloomSampler, texCoord).rgb;
    float intensity = float(BLOOM_INTENSITY_PERCENT) / 100.0;
    fragColor = vec4(clamp(bloomColor * intensity, 0.0, 1.0), 1.0);
}
