package dev.jayanpatel.flagon.platform.webgpu;

import dev.jayanpatel.flagon.platform.graphics.StateKey;
import dev.jayanpatel.flagon.platform.webgpu.glsl.Ast;
import dev.jayanpatel.flagon.platform.webgpu.glsl.Program;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.teavm.jso.JSObject;

final class GlObjects {
    private GlObjects() {
    }

    private static int ids;

    static int nextId() {
        return ++ids;
    }

    // a gpu object with a number to use in cache keys
    static final class Handle {
        final int id = nextId();
        final JSObject gpu;
        // the shape of a texture view
        int shape;

        Handle(JSObject gpu) {
            this.gpu = gpu;
        }

        static int id(Handle handle) {
            return handle == null ? 0 : handle.id;
        }
    }

    static final class Buffer {
        final int id = nextId();
        JSObject gpu;
        long size;
        int usage = Gl.STATIC_DRAW;
        int lastUse;
        int version;
        // the first target it was bound to; element buffers stay element buffers
        int target;
    }

    // sampling state shared by textures and sampler objects
    static class SamplerState {
        int minFilter = Gl.NEAREST_MIPMAP_LINEAR;
        int magFilter = Gl.LINEAR;
        int wrapS = Gl.REPEAT;
        int wrapT = Gl.REPEAT;
        int wrapR = Gl.REPEAT;
        float minLod = -1000;
        float maxLod = 1000;
        int compareMode = Gl.NONE;
        int compareFunc = Gl.LEQUAL;
        float anisotropy = 1;

        boolean mipmapped() {
            return minFilter != Gl.NEAREST && minFilter != Gl.LINEAR;
        }

        void addTo(StateKey key) {
            key.add(minFilter).add(magFilter).add(wrapS).add(wrapT).add(wrapR).add(minLod)
                    .add(maxLod).add(compareMode).add(compareFunc).add(anisotropy);
        }
    }

    static final class Sampler extends SamplerState {
    }

    static final class Texture extends SamplerState {
        int target;
        int baseLevel;
        int maxLevel = 1000;
        final int[] swizzle = {0x1903, 0x1904, 0x1905, 0x1906};
        boolean immutable;
        int immutableLevels;
        // what each level and face holds; faces only for cube maps
        final List<Level[]> levels = new ArrayList<>();
        // the gpu texture and its shape
        JSObject gpu;
        Formats.Format format;
        int width;
        int height;
        int depth;
        int allocatedLevels;
        int lastUse;
        int version;
        final Map<String, JSObject> views = new HashMap<>();
        final List<Handle> sampled = new ArrayList<>();

        void forgetViews() {
            views.clear();
            sampled.clear();
        }

        int faces() {
            return target == Gl.TEXTURE_CUBE_MAP ? 6 : 1;
        }

        Level level(int level, int face) {
            if (level >= levels.size()) {
                return null;
            }
            return levels.get(level)[face];
        }

        void define(int level, int face, Level spec) {
            while (levels.size() <= level) {
                levels.add(new Level[faces()]);
            }
            levels.get(level)[face] = spec;
        }

        // the last level sampling may reach
        int lastLevel() {
            Level base = level(baseLevel, 0);
            if (base == null) {
                return baseLevel;
            }
            int size = Math.max(base.width, Math.max(base.height,
                    target == Gl.TEXTURE_3D ? base.depth : 1));
            int full = baseLevel + 31 - Integer.numberOfLeadingZeros(Math.max(size, 1));
            int last = Math.min(maxLevel, full);
            if (immutable) {
                last = Math.min(last, immutableLevels - 1);
            }
            return last;
        }

        // texture completeness as es 3.0 defines it
        boolean complete(SamplerState sampling) {
            Level base = level(baseLevel, 0);
            if (base == null || base.width == 0 || base.height == 0 || baseLevel > maxLevel) {
                return false;
            }
            for (int face = 1; face < faces(); face++) {
                Level other = level(baseLevel, face);
                if (other == null || other.width != base.width || other.height != base.height
                        || other.format != base.format) {
                    return false;
                }
            }
            if (base.format.integer() && (sampling.magFilter != Gl.NEAREST
                    || sampling.minFilter != Gl.NEAREST
                    && sampling.minFilter != Gl.NEAREST_MIPMAP_NEAREST)) {
                return false;
            }
            if (!sampling.mipmapped()) {
                return true;
            }
            int last = lastLevel();
            for (int level = baseLevel + 1; level <= last; level++) {
                int shift = level - baseLevel;
                for (int face = 0; face < faces(); face++) {
                    Level spec = level(level, face);
                    if (spec == null || spec.format != base.format
                            || spec.width != Math.max(1, base.width >> shift)
                            || spec.height != Math.max(1, base.height >> shift)
                            || target == Gl.TEXTURE_3D
                            && spec.depth != Math.max(1, base.depth >> shift)
                            || target == Gl.TEXTURE_2D_ARRAY && spec.depth != base.depth) {
                        return false;
                    }
                }
            }
            return true;
        }
    }

    static final class Level {
        final int width;
        final int height;
        final int depth;
        final Formats.Format format;

        Level(int width, int height, int depth, Formats.Format format) {
            this.width = width;
            this.height = height;
            this.depth = depth;
            this.format = format;
        }
    }

    static final class Renderbuffer {
        Formats.Format format;
        int internal;
        int width;
        int height;
        int samples;
        JSObject gpu;
        JSObject view;
        int lastUse;
        int version;
    }

    static final class Attachment {
        final Texture texture;
        final Renderbuffer renderbuffer;
        final int level;
        // cube face or array layer
        final int layer;
        final int textureTarget;

        Attachment(Texture texture, Renderbuffer renderbuffer, int level, int layer,
                   int textureTarget) {
            this.texture = texture;
            this.renderbuffer = renderbuffer;
            this.level = level;
            this.layer = layer;
            this.textureTarget = textureTarget;
        }

        Formats.Format format() {
            if (renderbuffer != null) {
                return renderbuffer.format;
            }
            Level spec = texture.level(level, texture.target == Gl.TEXTURE_CUBE_MAP ? layer : 0);
            return spec == null ? null : spec.format;
        }

        int width() {
            if (renderbuffer != null) {
                return renderbuffer.width;
            }
            Level spec = texture.level(level, texture.target == Gl.TEXTURE_CUBE_MAP ? layer : 0);
            return spec == null ? 0 : spec.width;
        }

        int height() {
            if (renderbuffer != null) {
                return renderbuffer.height;
            }
            Level spec = texture.level(level, texture.target == Gl.TEXTURE_CUBE_MAP ? layer : 0);
            return spec == null ? 0 : spec.height;
        }

        int samples() {
            return renderbuffer != null ? Math.max(renderbuffer.samples, 1) : 1;
        }
    }

    static final class Framebuffer {
        final Attachment[] colors = new Attachment[8];
        Attachment depth;
        Attachment stencil;
        final int[] drawBuffers = {Gl.COLOR_ATTACHMENT0, 0, 0, 0, 0, 0, 0, 0};
        int readBuffer = Gl.COLOR_ATTACHMENT0;
        int version;
        boolean bound;
    }

    static final class Pointer {
        boolean enabled;
        Buffer buffer;
        int size = 4;
        int type = Gl.FLOAT;
        boolean normalized;
        boolean integer;
        int stride;
        long offset;
        int divisor;

        int effectiveStride() {
            return stride != 0 ? stride : size * Formats.typeBytes(type)
                    / (type == Gl.INT_2_10_10_10_REV || type == Gl.UNSIGNED_INT_2_10_10_10_REV
                    ? size : 1);
        }
    }

    static final class VertexArray {
        final Pointer[] pointers = new Pointer[16];
        Buffer elements;
        boolean bound;

        VertexArray() {
            for (int index = 0; index < pointers.length; index++) {
                pointers[index] = new Pointer();
            }
        }
    }

    static final class Shader {
        final int type;
        String source = "";
        Ast.Shader compiled;
        boolean status;
        String log = "";
        boolean deleted;
        int attached;

        Shader(int type) {
            this.type = type;
        }
    }

    // a uniform location: one array element of an active uniform
    static final class Location {
        final Program.Uniform uniform;
        final int element;

        Location(Program.Uniform uniform, int element) {
            this.uniform = uniform;
            this.element = element;
        }
    }

    static final class ProgramObject {
        final List<Shader> shaders = new ArrayList<>();
        final Map<String, Integer> boundAttributes = new HashMap<>();
        String[] feedbackNames = new String[0];
        int feedbackMode = Gl.INTERLEAVED_ATTRIBS;
        Program linked;
        boolean status;
        boolean validated;
        String log = "";
        boolean deleted;
        byte[] uniforms = new byte[16];
        boolean dirty = true;
        // arena offset of the uniform bytes written this epoch
        int uploadedAt = -1;
        int uploadedEpoch;
        final List<Location> locations = new ArrayList<>();
        final Map<String, Integer> locationNames = new HashMap<>();
        int[] samplerUnits = new int[0];
        int[] blockBindings = new int[0];
        final Map<String, JSObject> modules = new HashMap<>();
        int serial;
    }

    static final class Query {
        int target;
        long result;
        boolean available = true;
        boolean active;
        // occlusion query slots still to resolve
        int pending;
        boolean anyPassed;
    }

    static final class Sync {
        boolean signaled;
    }

    static final class Feedback {
        final Buffer[] buffers = new Buffer[Program.MAX_FEEDBACK_BUFFERS];
        final long[] offsets = new long[Program.MAX_FEEDBACK_BUFFERS];
        final long[] sizes = new long[Program.MAX_FEEDBACK_BUFFERS];
        boolean active;
        boolean paused;
        int mode;
        ProgramObject program;
        // vertices written since begin
        long written;
        boolean bound;
    }
}
