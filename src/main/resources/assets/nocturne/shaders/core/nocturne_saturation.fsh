#version 330

uniform sampler2D InSampler;

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec3 color = texture(InSampler, texCoord).rgb;
    float luma = dot(color, vec3(0.2126, 0.7152, 0.0722));
    float sat = float(SATURATION_PERCENT) / 100.0;
    vec3 adjusted = mix(vec3(luma), color, sat);
    fragColor = vec4(clamp(adjusted, 0.0, 1.0), 1.0);
}
