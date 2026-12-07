package org.lwjgl.opengl;

import java.util.Collections;
import java.util.Set;
import java.util.TreeSet;

public final class GLCapabilities {
    public final boolean OpenGL11;
    public final boolean OpenGL12;
    public final boolean OpenGL13;
    public final boolean OpenGL14;
    public final boolean OpenGL15;
    public final boolean OpenGL20;
    public final boolean OpenGL21;
    public final boolean OpenGL30;
    public final boolean OpenGL31;
    public final boolean OpenGL32;
    public final boolean OpenGL33;
    public final boolean GL_ARB_instanced_arrays;
    public final boolean GL_ARB_vertex_array_object;
    // gl 4 paths webgl has no entry points for
    public final boolean GL_ARB_base_instance;
    public final boolean GL_ARB_clip_control;
    public final boolean GL_ARB_draw_indirect;
    public final boolean GL_ARB_multi_draw_indirect;
    public final boolean GL_ARB_shader_draw_parameters;
    public final boolean GL_ARB_buffer_storage;
    public final boolean GL_ARB_debug_output;
    public final boolean GL_ARB_direct_state_access;
    public final boolean GL_ARB_vertex_attrib_binding;
    public final boolean GL_EXT_debug_label;
    public final boolean GL_KHR_debug;
    public final boolean GL_EXT_texture_filter_anisotropic;

    private final Set<String> extensions;

    GLCapabilities(Set<String> extensions) {
        this.extensions = Collections.unmodifiableSet(new TreeSet<>(extensions));
        this.OpenGL11 = true;
        this.OpenGL12 = true;
        this.OpenGL13 = true;
        this.OpenGL14 = true;
        this.OpenGL15 = true;
        this.OpenGL20 = true;
        this.OpenGL21 = true;
        this.OpenGL30 = true;
        this.OpenGL31 = true;
        this.OpenGL32 = true;
        // only the divisor matters below
        this.OpenGL33 = true;
        this.GL_ARB_instanced_arrays = true;
        this.GL_ARB_vertex_array_object = true;
        this.GL_ARB_base_instance = false;
        this.GL_ARB_clip_control = false;
        this.GL_ARB_draw_indirect = false;
        this.GL_ARB_multi_draw_indirect = false;
        this.GL_ARB_shader_draw_parameters = false;
        this.GL_ARB_buffer_storage = false;
        this.GL_ARB_debug_output = false;
        this.GL_ARB_direct_state_access = false;
        this.GL_ARB_vertex_attrib_binding = false;
        this.GL_EXT_debug_label = false;
        this.GL_KHR_debug = false;
        this.GL_EXT_texture_filter_anisotropic =
                this.extensions.contains("GL_EXT_texture_filter_anisotropic");
    }

    public Set<String> getExtensions() {
        return extensions;
    }

    public boolean hasExtension(String name) {
        return extensions.contains(name);
    }
}
