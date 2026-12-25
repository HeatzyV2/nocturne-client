#version 330
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec3 Normal;

uniform sampler2D Sampler2;

out vec2 texCoord0;
out vec2 local;
out vec3 view;
out vec3 normal;
out vec4 state;
out vec3 lightMap;
out float sphericalVertexDistance;
out float cylindricalVertexDistance;

void main() {
    // Same expression as Minecraft's own shaders: the silhouette is exactly the one of the item.
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    texCoord0 = UV0;
    // Items give their own coordinates, 4096 to a block; models use their texture's.
    local = vec2(UV1) / 256.0;
    view = Position;
    normal = Normal;
    state = Color;
    lightMap = texelFetch(Sampler2, UV2 / 16, 0).rgb;
    sphericalVertexDistance = fog_spherical_distance(Position);
    cylindricalVertexDistance = fog_cylindrical_distance(Position);
}
