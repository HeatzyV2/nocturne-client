#version 330

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};
layout(std140) uniform Projection {
    mat4 ProjMat;
};

in vec3 Position;
in vec4 Color; // first light colour, and the ambient strength (halved) in the alpha
in vec2 UV0;   // time in seconds, second light colour packed as 0xRRGGBB
in ivec2 UV1;  // light radius * 1000 (negative: cheap version), height of the moon * 10000
in ivec2 UV2;  // camera position around the landscape (one turn = 65536), camera zoom * 10000

in vec3 Normal; // x: moon, in half screen heights from the centre

out vec2 screen;
flat out float time;
flat out vec3 lightA;
flat out vec3 lightB;
flat out float strength;
flat out float radius;
flat out vec2 moon;
flat out float pan;
flat out float zoom;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vec2 ndc = gl_Position.xy / gl_Position.w;
    screen = vec2(ndc.x * 0.5 + 0.5, 0.5 - ndc.y * 0.5);
    time = UV0.x;
    lightA = Color.rgb;
    strength = Color.a * 2.0;
    float packed2 = UV0.y;
    float r = floor(packed2 / 65536.0), g = floor((packed2 - r * 65536.0) / 256.0);
    lightB = vec3(r, g, packed2 - r * 65536.0 - g * 256.0) / 255.0;
    radius = float(UV1.x) / 1000.0;
    moon = vec2(Normal.x * 2.0, float(UV1.y) / 10000.0);
    pan = float(UV2.x) / 65536.0;
    zoom = float(UV2.y) / 10000.0;
}
