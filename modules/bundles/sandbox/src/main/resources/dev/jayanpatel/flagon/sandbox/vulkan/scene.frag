#version 450
layout(location = 0) in vec2 texel;
layout(location = 0) out vec4 color;
layout(set = 0, binding = 1) uniform sampler2D image;
layout(push_constant) uniform Push { vec4 offset; vec4 color; } push;
void main() {
    color = push.color.a > 0.0 ? push.color : texture(image, texel);
}
