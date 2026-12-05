#version 450
layout(location = 0) in vec2 position;
layout(location = 1) in vec3 color;
layout(location = 2) in vec2 uv;
layout(location = 0) out vec3 shade;
layout(location = 1) out vec2 texel;
layout(location = 2) flat out int index;
layout(set = 0, binding = 0) uniform Frame { mat4 transform; vec4 tint; } frame;
layout(push_constant) uniform Push { vec2 offset; float scale; } push;
void main() {
    shade = color * frame.tint.rgb;
    texel = uv;
    index = gl_VertexIndex;
    gl_Position = frame.transform * vec4(position * push.scale + push.offset, 0.0, 1.0);
}
