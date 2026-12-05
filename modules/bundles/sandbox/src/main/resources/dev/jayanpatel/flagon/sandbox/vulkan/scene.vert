#version 450
layout(location = 0) in vec3 position;
layout(location = 1) in vec2 uv;
layout(location = 0) out vec2 texel;
layout(set = 0, binding = 0) uniform Frame { vec4 scale; } frame;
layout(push_constant) uniform Push { vec4 offset; vec4 color; } push;
void main() {
    texel = uv;
    gl_Position = vec4(position.xy * frame.scale.xy + push.offset.xy, position.z + push.offset.z,
            1.0);
}
