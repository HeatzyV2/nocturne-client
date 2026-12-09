#version 330

// Analytic anti-aliased discs, rings and rounded corners for Nocturne's interface.
//
// The quad's texture coordinates carry the shape: U and fract(V) are the position inside a circle's bounding box
// (0..1), and floor(V) is the inner radius in thousandths of the outer radius (0 = filled disc). Coverage is
// computed from the exact distance to the edge, with the screen-space derivative as the filter width, so every
// edge gets exactly one pixel of anti-aliasing at any size or interface scale.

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

void main() {
    // Derivatives of the continuous coordinates (the integer part is constant per quad).
    vec2 dx = dFdx(texCoord0) * 2.0;
    vec2 dy = dFdy(texCoord0) * 2.0;

    float k = floor(texCoord0.y);
    vec2 p = vec2(texCoord0.x, texCoord0.y - k) * 2.0 - 1.0;
    float d = length(p);
    vec2 n = d > 1e-5 ? p / d : vec2(0.0);
    float aa = max(length(vec2(dot(n, dx), dot(n, dy))), 1e-5);

    float coverage = clamp((1.0 - d) / aa + 0.5, 0.0, 1.0);
    float inner = k / 1000.0;
    if (inner > 0.0) coverage *= clamp((d - inner) / aa + 0.5, 0.0, 1.0);

    vec4 color = texture(Sampler0, vec2(0.5)) * vertexColor;
    color.a *= coverage;
    if (color.a <= 0.0) {
        discard;
    }
    fragColor = color * ColorModulator;
}
