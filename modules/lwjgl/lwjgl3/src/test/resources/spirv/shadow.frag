#version 450
layout(location = 0) in vec2 texel;
layout(location = 0) out vec4 color;
layout(set = 0, binding = 0) uniform texture2D depths;
layout(set = 0, binding = 1) uniform samplerShadow compare;
layout(set = 0, binding = 2) uniform Weights { float weights[4]; mat2 turn; } weights;
layout(set = 1, binding = 0) uniform sampler2D colors;
void main() {
    float lit = texture(sampler2DShadow(depths, compare), vec3(texel, 0.5));
    ivec2 size = textureSize(colors, 0);
    vec4 fetched = texelFetch(colors, ivec2(texel * vec2(size)), 0);
    vec2 turned = weights.turn * texel;
    float total = 0.0;
    for (int k = 0; k < 4; k++) {
        total += weights.weights[k];
    }
    color = vec4(fetched.rgb * lit * total, turned.x);
}
