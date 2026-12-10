package org.lwjgl.util.shaderc;

import dev.jayanpatel.flagon.lwjgl.glsl.Compiler;
import dev.jayanpatel.flagon.lwjgl.glsl.GlslException;
import dev.jayanpatel.flagon.lwjgl.system.Handles;
import dev.jayanpatel.flagon.lwjgl.system.PageLibrary;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.util.LinkedHashMap;
import java.util.Map;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.SharedLibrary;

// shaderc over flagon's glsl compiler: vulkan glsl to spir-v 1.0, no optimizer
public final class Shaderc {
    public static final int shaderc_target_env_vulkan = 0;
    public static final int shaderc_target_env_opengl = 1;
    public static final int shaderc_target_env_opengl_compat = 2;
    public static final int shaderc_target_env_webgpu = 3;
    public static final int shaderc_target_env_default = 0;
    public static final int shaderc_env_version_vulkan_1_0 = 4194304;
    public static final int shaderc_env_version_vulkan_1_1 = 4198400;
    public static final int shaderc_env_version_vulkan_1_2 = 4202496;
    public static final int shaderc_env_version_vulkan_1_3 = 4206592;
    public static final int shaderc_env_version_vulkan_1_4 = 4210688;
    public static final int shaderc_env_version_opengl_4_5 = 450;
    public static final int shaderc_env_version_webgpu = 451;
    public static final int shaderc_spirv_version_1_0 = 65536;
    public static final int shaderc_spirv_version_1_1 = 65792;
    public static final int shaderc_spirv_version_1_2 = 66048;
    public static final int shaderc_spirv_version_1_3 = 66304;
    public static final int shaderc_spirv_version_1_4 = 66560;
    public static final int shaderc_spirv_version_1_5 = 66816;
    public static final int shaderc_spirv_version_1_6 = 67072;
    public static final int shaderc_compilation_status_success = 0;
    public static final int shaderc_compilation_status_invalid_stage = 1;
    public static final int shaderc_compilation_status_compilation_error = 2;
    public static final int shaderc_compilation_status_internal_error = 3;
    public static final int shaderc_compilation_status_null_result_object = 4;
    public static final int shaderc_compilation_status_invalid_assembly = 5;
    public static final int shaderc_compilation_status_validation_error = 6;
    public static final int shaderc_compilation_status_transformation_error = 7;
    public static final int shaderc_compilation_status_configuration_error = 8;
    public static final int shaderc_source_language_glsl = 0;
    public static final int shaderc_source_language_hlsl = 1;
    public static final int shaderc_vertex_shader = 0;
    public static final int shaderc_fragment_shader = 1;
    public static final int shaderc_compute_shader = 2;
    public static final int shaderc_geometry_shader = 3;
    public static final int shaderc_tess_control_shader = 4;
    public static final int shaderc_tess_evaluation_shader = 5;
    public static final int shaderc_glsl_vertex_shader = 0;
    public static final int shaderc_glsl_fragment_shader = 1;
    public static final int shaderc_glsl_compute_shader = 2;
    public static final int shaderc_glsl_geometry_shader = 3;
    public static final int shaderc_glsl_tess_control_shader = 4;
    public static final int shaderc_glsl_tess_evaluation_shader = 5;
    public static final int shaderc_glsl_infer_from_source = 6;
    public static final int shaderc_glsl_default_vertex_shader = 7;
    public static final int shaderc_glsl_default_fragment_shader = 8;
    public static final int shaderc_glsl_default_compute_shader = 9;
    public static final int shaderc_glsl_default_geometry_shader = 10;
    public static final int shaderc_glsl_default_tess_control_shader = 11;
    public static final int shaderc_glsl_default_tess_evaluation_shader = 12;
    public static final int shaderc_spirv_assembly = 13;
    public static final int shaderc_raygen_shader = 14;
    public static final int shaderc_anyhit_shader = 15;
    public static final int shaderc_closesthit_shader = 16;
    public static final int shaderc_miss_shader = 17;
    public static final int shaderc_intersection_shader = 18;
    public static final int shaderc_callable_shader = 19;
    public static final int shaderc_glsl_raygen_shader = 14;
    public static final int shaderc_glsl_anyhit_shader = 15;
    public static final int shaderc_glsl_closesthit_shader = 16;
    public static final int shaderc_glsl_miss_shader = 17;
    public static final int shaderc_glsl_intersection_shader = 18;
    public static final int shaderc_glsl_callable_shader = 19;
    public static final int shaderc_glsl_default_raygen_shader = 20;
    public static final int shaderc_glsl_default_anyhit_shader = 21;
    public static final int shaderc_glsl_default_closesthit_shader = 22;
    public static final int shaderc_glsl_default_miss_shader = 23;
    public static final int shaderc_glsl_default_intersection_shader = 24;
    public static final int shaderc_glsl_default_callable_shader = 25;
    public static final int shaderc_task_shader = 26;
    public static final int shaderc_mesh_shader = 27;
    public static final int shaderc_glsl_task_shader = 26;
    public static final int shaderc_glsl_mesh_shader = 27;
    public static final int shaderc_glsl_default_task_shader = 28;
    public static final int shaderc_glsl_default_mesh_shader = 29;
    public static final int shaderc_profile_none = 0;
    public static final int shaderc_profile_core = 1;
    public static final int shaderc_profile_compatibility = 2;
    public static final int shaderc_profile_es = 3;
    public static final int shaderc_optimization_level_zero = 0;
    public static final int shaderc_optimization_level_size = 1;
    public static final int shaderc_optimization_level_performance = 2;
    public static final int shaderc_limit_max_lights = 0;
    public static final int shaderc_limit_max_clip_planes = 1;
    public static final int shaderc_limit_max_texture_units = 2;
    public static final int shaderc_limit_max_texture_coords = 3;
    public static final int shaderc_limit_max_vertex_attribs = 4;
    public static final int shaderc_limit_max_vertex_uniform_components = 5;
    public static final int shaderc_limit_max_varying_floats = 6;
    public static final int shaderc_limit_max_vertex_texture_image_units = 7;
    public static final int shaderc_limit_max_combined_texture_image_units = 8;
    public static final int shaderc_limit_max_texture_image_units = 9;
    public static final int shaderc_limit_max_fragment_uniform_components = 10;
    public static final int shaderc_limit_max_draw_buffers = 11;
    public static final int shaderc_limit_max_vertex_uniform_vectors = 12;
    public static final int shaderc_limit_max_varying_vectors = 13;
    public static final int shaderc_limit_max_fragment_uniform_vectors = 14;
    public static final int shaderc_limit_max_vertex_output_vectors = 15;
    public static final int shaderc_limit_max_fragment_input_vectors = 16;
    public static final int shaderc_limit_min_program_texel_offset = 17;
    public static final int shaderc_limit_max_program_texel_offset = 18;
    public static final int shaderc_limit_max_clip_distances = 19;
    public static final int shaderc_limit_max_compute_work_group_count_x = 20;
    public static final int shaderc_limit_max_compute_work_group_count_y = 21;
    public static final int shaderc_limit_max_compute_work_group_count_z = 22;
    public static final int shaderc_limit_max_compute_work_group_size_x = 23;
    public static final int shaderc_limit_max_compute_work_group_size_y = 24;
    public static final int shaderc_limit_max_compute_work_group_size_z = 25;
    public static final int shaderc_limit_max_compute_uniform_components = 26;
    public static final int shaderc_limit_max_compute_texture_image_units = 27;
    public static final int shaderc_limit_max_compute_image_uniforms = 28;
    public static final int shaderc_limit_max_compute_atomic_counters = 29;
    public static final int shaderc_limit_max_compute_atomic_counter_buffers = 30;
    public static final int shaderc_limit_max_varying_components = 31;
    public static final int shaderc_limit_max_vertex_output_components = 32;
    public static final int shaderc_limit_max_geometry_input_components = 33;
    public static final int shaderc_limit_max_geometry_output_components = 34;
    public static final int shaderc_limit_max_fragment_input_components = 35;
    public static final int shaderc_limit_max_image_units = 36;
    public static final int shaderc_limit_max_combined_image_units_and_fragment_outputs = 37;
    public static final int shaderc_limit_max_combined_shader_output_resources = 38;
    public static final int shaderc_limit_max_image_samples = 39;
    public static final int shaderc_limit_max_vertex_image_uniforms = 40;
    public static final int shaderc_limit_max_tess_control_image_uniforms = 41;
    public static final int shaderc_limit_max_tess_evaluation_image_uniforms = 42;
    public static final int shaderc_limit_max_geometry_image_uniforms = 43;
    public static final int shaderc_limit_max_fragment_image_uniforms = 44;
    public static final int shaderc_limit_max_combined_image_uniforms = 45;
    public static final int shaderc_limit_max_geometry_texture_image_units = 46;
    public static final int shaderc_limit_max_geometry_output_vertices = 47;
    public static final int shaderc_limit_max_geometry_total_output_components = 48;
    public static final int shaderc_limit_max_geometry_uniform_components = 49;
    public static final int shaderc_limit_max_geometry_varying_components = 50;
    public static final int shaderc_limit_max_tess_control_input_components = 51;
    public static final int shaderc_limit_max_tess_control_output_components = 52;
    public static final int shaderc_limit_max_tess_control_texture_image_units = 53;
    public static final int shaderc_limit_max_tess_control_uniform_components = 54;
    public static final int shaderc_limit_max_tess_control_total_output_components = 55;
    public static final int shaderc_limit_max_tess_evaluation_input_components = 56;
    public static final int shaderc_limit_max_tess_evaluation_output_components = 57;
    public static final int shaderc_limit_max_tess_evaluation_texture_image_units = 58;
    public static final int shaderc_limit_max_tess_evaluation_uniform_components = 59;
    public static final int shaderc_limit_max_tess_patch_components = 60;
    public static final int shaderc_limit_max_patch_vertices = 61;
    public static final int shaderc_limit_max_tess_gen_level = 62;
    public static final int shaderc_limit_max_viewports = 63;
    public static final int shaderc_limit_max_vertex_atomic_counters = 64;
    public static final int shaderc_limit_max_tess_control_atomic_counters = 65;
    public static final int shaderc_limit_max_tess_evaluation_atomic_counters = 66;
    public static final int shaderc_limit_max_geometry_atomic_counters = 67;
    public static final int shaderc_limit_max_fragment_atomic_counters = 68;
    public static final int shaderc_limit_max_combined_atomic_counters = 69;
    public static final int shaderc_limit_max_atomic_counter_bindings = 70;
    public static final int shaderc_limit_max_vertex_atomic_counter_buffers = 71;
    public static final int shaderc_limit_max_tess_control_atomic_counter_buffers = 72;
    public static final int shaderc_limit_max_tess_evaluation_atomic_counter_buffers = 73;
    public static final int shaderc_limit_max_geometry_atomic_counter_buffers = 74;
    public static final int shaderc_limit_max_fragment_atomic_counter_buffers = 75;
    public static final int shaderc_limit_max_combined_atomic_counter_buffers = 76;
    public static final int shaderc_limit_max_atomic_counter_buffer_size = 77;
    public static final int shaderc_limit_max_transform_feedback_buffers = 78;
    public static final int shaderc_limit_max_transform_feedback_interleaved_components = 79;
    public static final int shaderc_limit_max_cull_distances = 80;
    public static final int shaderc_limit_max_combined_clip_and_cull_distances = 81;
    public static final int shaderc_limit_max_samples = 82;
    public static final int shaderc_limit_max_mesh_output_vertices_nv = 83;
    public static final int shaderc_limit_max_mesh_output_primitives_nv = 84;
    public static final int shaderc_limit_max_mesh_work_group_size_x_nv = 85;
    public static final int shaderc_limit_max_mesh_work_group_size_y_nv = 86;
    public static final int shaderc_limit_max_mesh_work_group_size_z_nv = 87;
    public static final int shaderc_limit_max_task_work_group_size_x_nv = 88;
    public static final int shaderc_limit_max_task_work_group_size_y_nv = 89;
    public static final int shaderc_limit_max_task_work_group_size_z_nv = 90;
    public static final int shaderc_limit_max_mesh_view_count_nv = 91;
    public static final int shaderc_limit_max_mesh_output_vertices_ext = 92;
    public static final int shaderc_limit_max_mesh_output_primitives_ext = 93;
    public static final int shaderc_limit_max_mesh_work_group_size_x_ext = 94;
    public static final int shaderc_limit_max_mesh_work_group_size_y_ext = 95;
    public static final int shaderc_limit_max_mesh_work_group_size_z_ext = 96;
    public static final int shaderc_limit_max_task_work_group_size_x_ext = 97;
    public static final int shaderc_limit_max_task_work_group_size_y_ext = 98;
    public static final int shaderc_limit_max_task_work_group_size_z_ext = 99;
    public static final int shaderc_limit_max_mesh_view_count_ext = 100;
    public static final int shaderc_limit_max_dual_source_draw_buffers_ext = 101;
    public static final int shaderc_uniform_kind_image = 0;
    public static final int shaderc_uniform_kind_sampler = 1;
    public static final int shaderc_uniform_kind_texture = 2;
    public static final int shaderc_uniform_kind_buffer = 3;
    public static final int shaderc_uniform_kind_storage_buffer = 4;
    public static final int shaderc_uniform_kind_unordered_access_view = 5;
    public static final int shaderc_include_type_relative = 0;
    public static final int shaderc_include_type_standard = 1;

    private static final SharedLibrary LIBRARY = new PageLibrary("shaderc");

    private static final class Options {
        final Map<String, String> defines = new LinkedHashMap<>();
        int language = shaderc_source_language_glsl;
        int environment = shaderc_target_env_vulkan;
        boolean autoBind;
        ShadercIncludeResolveI resolver;
        ShadercIncludeResultReleaseI releaser;
        long userData;

        Options copy() {
            Options copy = new Options();
            copy.defines.putAll(defines);
            copy.language = language;
            copy.environment = environment;
            copy.autoBind = autoBind;
            copy.resolver = resolver;
            copy.releaser = releaser;
            copy.userData = userData;
            return copy;
        }
    }

    private record Result(int status, ByteBuffer bytes, String errors) {
    }

    private Shaderc() {
    }

    public static SharedLibrary getLibrary() {
        return LIBRARY;
    }

    public static long shaderc_compiler_initialize() {
        return Handles.add(new Object());
    }

    public static void shaderc_compiler_release(long compiler) {
        Handles.drop(compiler);
    }

    public static long shaderc_compile_options_initialize() {
        return Handles.add(new Options());
    }

    public static long shaderc_compile_options_clone(long options) {
        Options from = Handles.get(options, Options.class);
        return Handles.add(from == null ? new Options() : from.copy());
    }

    public static void shaderc_compile_options_release(long options) {
        Handles.drop(options);
    }

    public static void shaderc_compile_options_add_macro_definition(long options, ByteBuffer name,
                                                                    ByteBuffer value) {
        options(options).defines.put(text(name), value == null ? "" : text(value));
    }

    public static void shaderc_compile_options_add_macro_definition(long options,
                                                                    CharSequence name,
                                                                    CharSequence value) {
        options(options).defines.put(name.toString(), value == null ? "" : value.toString());
    }

    public static void shaderc_compile_options_set_source_language(long options, int language) {
        options(options).language = language;
    }

    // names are always kept
    public static void shaderc_compile_options_set_generate_debug_info(long options) {
    }

    // spir-v is never optimized
    public static void shaderc_compile_options_set_optimization_level(long options, int level) {
    }

    public static void shaderc_compile_options_set_include_callbacks(long options,
            ShadercIncludeResolveI resolver, ShadercIncludeResultReleaseI result_releaser,
            long user_data) {
        Options settings = options(options);
        settings.resolver = resolver;
        settings.releaser = result_releaser;
        settings.userData = user_data;
    }

    // the compiler gives no warnings
    public static void shaderc_compile_options_set_suppress_warnings(long options) {
    }

    public static void shaderc_compile_options_set_warnings_as_errors(long options) {
    }

    public static void shaderc_compile_options_set_target_env(long options, int target,
                                                              int version) {
        options(options).environment = target;
    }

    // spir-v 1.0 runs on every vulkan version
    public static void shaderc_compile_options_set_target_spirv(long options, int version) {
    }

    public static void shaderc_compile_options_set_auto_bind_uniforms(long options,
                                                                      boolean auto_bind) {
        options(options).autoBind = auto_bind;
    }

    // unused bindings always stay
    public static void shaderc_compile_options_set_preserve_bindings(long options,
                                                                     boolean preserve_bindings) {
    }

    public static long shaderc_compile_into_spv(long compiler, ByteBuffer source_text,
            int shader_kind, ByteBuffer input_file_name, ByteBuffer entry_point_name,
            long additional_options) {
        return shaderc_compile_into_spv(compiler, text(source_text), shader_kind,
                text(input_file_name), text(entry_point_name), additional_options);
    }

    public static long shaderc_compile_into_spv(long compiler, CharSequence source_text,
            int shader_kind, CharSequence input_file_name, CharSequence entry_point_name,
            long additional_options) {
        Options options = additional_options == MemoryUtil.NULL ? new Options()
                : options(additional_options);
        String name = input_file_name.toString();
        Compiler.Stage stage = switch (shader_kind) {
            case shaderc_vertex_shader, shaderc_glsl_default_vertex_shader ->
                    Compiler.Stage.VERTEX;
            case shaderc_fragment_shader, shaderc_glsl_default_fragment_shader ->
                    Compiler.Stage.FRAGMENT;
            case shaderc_compute_shader, shaderc_glsl_default_compute_shader ->
                    Compiler.Stage.COMPUTE;
            default -> null;
        };
        if (stage == null) {
            return failure(shaderc_compilation_status_invalid_stage, name
                    + ": error: only vertex, fragment and compute shaders compile");
        }
        if (options.language != shaderc_source_language_glsl) {
            return failure(shaderc_compilation_status_compilation_error, name
                    + ": error: only glsl compiles");
        }
        if (options.environment != shaderc_target_env_vulkan) {
            return failure(shaderc_compilation_status_compilation_error, name
                    + ": error: only vulkan spir-v compiles");
        }
        try {
            int[] words = Compiler.compile(source_text.toString(), name, new Compiler.Options(
                    stage, entry_point_name.toString(), options.defines, includer(options),
                    options.autoBind));
            ByteBuffer bytes = MemoryUtil.memAlloc(words.length * 4)
                    .order(ByteOrder.LITTLE_ENDIAN);
            bytes.asIntBuffer().put(words);
            return Handles.add(new Result(shaderc_compilation_status_success, bytes, ""));
        } catch (GlslException e) {
            return failure(shaderc_compilation_status_compilation_error, e.getMessage());
        }
    }

    private static long failure(int status, String message) {
        return Handles.add(new Result(status, null, message + "\n"));
    }

    private static Compiler.Includer includer(Options options) {
        if (options.resolver == null) {
            return null;
        }
        return (requested, relative, requesting, depth) -> {
            ByteBuffer wanted = MemoryUtil.memUTF8(requested);
            ByteBuffer from = MemoryUtil.memUTF8(requesting);
            long address;
            try {
                address = options.resolver.invoke(options.userData, MemoryUtil.memAddress(wanted),
                        relative ? shaderc_include_type_relative : shaderc_include_type_standard,
                        MemoryUtil.memAddress(from), depth);
            } finally {
                MemoryUtil.memFree(wanted);
                MemoryUtil.memFree(from);
            }
            if (address == MemoryUtil.NULL) {
                return new Compiler.Source("", "include resolver returned null");
            }
            ShadercIncludeResult result = ShadercIncludeResult.create(address);
            Compiler.Source source = new Compiler.Source(result.source_nameString(),
                    result.contentString());
            if (options.releaser != null) {
                options.releaser.invoke(options.userData, address);
            }
            return source;
        };
    }

    public static void shaderc_result_release(long result) {
        Result held = Handles.get(result, Result.class);
        if (held != null && held.bytes() != null) {
            MemoryUtil.memFree(held.bytes());
        }
        Handles.drop(result);
    }

    public static long shaderc_result_get_length(long result) {
        ByteBuffer bytes = result(result).bytes();
        return bytes == null ? 0 : bytes.capacity();
    }

    public static long shaderc_result_get_num_warnings(long result) {
        return 0;
    }

    public static long shaderc_result_get_num_errors(long result) {
        return result(result).bytes() == null ? 1 : 0;
    }

    public static int shaderc_result_get_compilation_status(long result) {
        return result(result).status();
    }

    public static ByteBuffer shaderc_result_get_bytes(long result) {
        return result(result).bytes();
    }

    public static ByteBuffer shaderc_result_get_bytes(long result, long length) {
        ByteBuffer bytes = result(result).bytes();
        return bytes == null ? null : MemoryUtil.memSlice(bytes, 0, (int) length);
    }

    public static String shaderc_result_get_error_message(long result) {
        return result(result).errors();
    }

    public static void shaderc_get_spv_version(IntBuffer version, IntBuffer revision) {
        version.put(version.position(), shaderc_spirv_version_1_0);
        revision.put(revision.position(), 0);
    }

    private static Options options(long options) {
        Options held = Handles.get(options, Options.class);
        if (held == null) {
            throw new IllegalArgumentException("not shaderc compile options: " + options);
        }
        return held;
    }

    private static Result result(long result) {
        Result held = Handles.get(result, Result.class);
        if (held == null) {
            throw new IllegalArgumentException("not a shaderc result: " + result);
        }
        return held;
    }

    // up to the terminator, if any
    private static String text(ByteBuffer buffer) {
        String all = MemoryUtil.memUTF8(buffer);
        int end = all.indexOf('\0');
        return end < 0 ? all : all.substring(0, end);
    }
}
