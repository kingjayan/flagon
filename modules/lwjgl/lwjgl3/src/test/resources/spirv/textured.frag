#version 450
layout(location = 0) in vec3 shade;
layout(location = 1) in vec2 texel;
layout(location = 2) flat in int index;
layout(location = 0) out vec4 color;
layout(set = 0, binding = 1) uniform sampler2D image;
void main() {
    vec4 sampled = texture(image, texel);
    if (sampled.a < 0.5) {
        discard;
    }
    color = vec4(shade * sampled.rgb, index > 2 ? 0.5 : 1.0);
}
