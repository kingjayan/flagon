package org.lwjgl.util.spvc;

import dev.jayanpatel.flagon.lwjgl.spirv.Decompiler;
import dev.jayanpatel.flagon.lwjgl.spirv.Module;
import dev.jayanpatel.flagon.lwjgl.spirv.Reflection;
import dev.jayanpatel.flagon.lwjgl.spirv.ShaderException;
import dev.jayanpatel.flagon.lwjgl.system.Handles;
import dev.jayanpatel.flagon.lwjgl.system.PageLibrary;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.SharedLibrary;

// spirv-cross over flagon's spir-v reflection and glsl decompiler: reflection and glsl only
public final class Spvc {
    public static final int SPVC_C_API_VERSION_MAJOR = 0;
    public static final int SPVC_C_API_VERSION_MINOR = 68;
    public static final int SPVC_C_API_VERSION_PATCH = 0;
    public static final int SPVC_COMPILER_OPTION_COMMON_BIT = 16777216;
    public static final int SPVC_COMPILER_OPTION_GLSL_BIT = 33554432;
    public static final int SPVC_COMPILER_OPTION_HLSL_BIT = 67108864;
    public static final int SPVC_COMPILER_OPTION_MSL_BIT = 134217728;
    public static final int SPVC_COMPILER_OPTION_LANG_BITS = 251658240;
    public static final int SPVC_COMPILER_OPTION_ENUM_BITS = 16777215;
    public static final int SPVC_MSL_PUSH_CONSTANT_DESC_SET = -1;
    public static final int SPVC_MSL_PUSH_CONSTANT_BINDING = 0;
    public static final int SPVC_MSL_SWIZZLE_BUFFER_BINDING = -2;
    public static final int SPVC_MSL_BUFFER_SIZE_BUFFER_BINDING = -3;
    public static final int SPVC_MSL_ARGUMENT_BUFFER_BINDING = -4;
    public static final int SPVC_MSL_AUX_BUFFER_STRUCT_VERSION = 1;
    public static final int SPVC_SUCCESS = 0;
    public static final int SPVC_ERROR_INVALID_SPIRV = -1;
    public static final int SPVC_ERROR_UNSUPPORTED_SPIRV = -2;
    public static final int SPVC_ERROR_OUT_OF_MEMORY = -3;
    public static final int SPVC_ERROR_INVALID_ARGUMENT = -4;
    public static final int SPVC_CAPTURE_MODE_COPY = 0;
    public static final int SPVC_CAPTURE_MODE_TAKE_OWNERSHIP = 1;
    public static final int SPVC_BACKEND_NONE = 0;
    public static final int SPVC_BACKEND_GLSL = 1;
    public static final int SPVC_BACKEND_HLSL = 2;
    public static final int SPVC_BACKEND_MSL = 3;
    public static final int SPVC_BACKEND_CPP = 4;
    public static final int SPVC_BACKEND_JSON = 5;
    public static final int SPVC_RESOURCE_TYPE_UNKNOWN = 0;
    public static final int SPVC_RESOURCE_TYPE_UNIFORM_BUFFER = 1;
    public static final int SPVC_RESOURCE_TYPE_STORAGE_BUFFER = 2;
    public static final int SPVC_RESOURCE_TYPE_STAGE_INPUT = 3;
    public static final int SPVC_RESOURCE_TYPE_STAGE_OUTPUT = 4;
    public static final int SPVC_RESOURCE_TYPE_SUBPASS_INPUT = 5;
    public static final int SPVC_RESOURCE_TYPE_STORAGE_IMAGE = 6;
    public static final int SPVC_RESOURCE_TYPE_SAMPLED_IMAGE = 7;
    public static final int SPVC_RESOURCE_TYPE_ATOMIC_COUNTER = 8;
    public static final int SPVC_RESOURCE_TYPE_PUSH_CONSTANT = 9;
    public static final int SPVC_RESOURCE_TYPE_SEPARATE_IMAGE = 10;
    public static final int SPVC_RESOURCE_TYPE_SEPARATE_SAMPLERS = 11;
    public static final int SPVC_RESOURCE_TYPE_ACCELERATION_STRUCTURE = 12;
    public static final int SPVC_RESOURCE_TYPE_RAY_QUERY = 13;
    public static final int SPVC_RESOURCE_TYPE_SHADER_RECORD_BUFFER = 14;
    public static final int SPVC_RESOURCE_TYPE_GL_PLAIN_UNIFORM = 15;
    public static final int SPVC_RESOURCE_TYPE_TENSOR = 16;
    public static final int SPVC_BUILTIN_RESOURCE_TYPE_UNKNOWN = 0;
    public static final int SPVC_BUILTIN_RESOURCE_TYPE_STAGE_INPUT = 1;
    public static final int SPVC_BUILTIN_RESOURCE_TYPE_STAGE_OUTPUT = 2;
    public static final int SPVC_BASETYPE_UNKNOWN = 0;
    public static final int SPVC_BASETYPE_VOID = 1;
    public static final int SPVC_BASETYPE_BOOLEAN = 2;
    public static final int SPVC_BASETYPE_INT8 = 3;
    public static final int SPVC_BASETYPE_UINT8 = 4;
    public static final int SPVC_BASETYPE_INT16 = 5;
    public static final int SPVC_BASETYPE_UINT16 = 6;
    public static final int SPVC_BASETYPE_INT32 = 7;
    public static final int SPVC_BASETYPE_UINT32 = 8;
    public static final int SPVC_BASETYPE_INT64 = 9;
    public static final int SPVC_BASETYPE_UINT64 = 10;
    public static final int SPVC_BASETYPE_ATOMIC_COUNTER = 11;
    public static final int SPVC_BASETYPE_FP16 = 12;
    public static final int SPVC_BASETYPE_FP32 = 13;
    public static final int SPVC_BASETYPE_FP64 = 14;
    public static final int SPVC_BASETYPE_STRUCT = 15;
    public static final int SPVC_BASETYPE_IMAGE = 16;
    public static final int SPVC_BASETYPE_SAMPLED_IMAGE = 17;
    public static final int SPVC_BASETYPE_SAMPLER = 18;
    public static final int SPVC_BASETYPE_ACCELERATION_STRUCTURE = 19;
    public static final int SPVC_MSL_PLATFORM_IOS = 0;
    public static final int SPVC_MSL_PLATFORM_MACOS = 1;
    public static final int SPVC_MSL_INDEX_TYPE_NONE = 0;
    public static final int SPVC_MSL_INDEX_TYPE_UINT16 = 1;
    public static final int SPVC_MSL_INDEX_TYPE_UINT32 = 2;
    public static final int SPVC_MSL_SHADER_VARIABLE_FORMAT_OTHER = 0;
    public static final int SPVC_MSL_SHADER_VARIABLE_FORMAT_UINT8 = 1;
    public static final int SPVC_MSL_SHADER_VARIABLE_FORMAT_UINT16 = 2;
    public static final int SPVC_MSL_SHADER_VARIABLE_FORMAT_ANY16 = 3;
    public static final int SPVC_MSL_SHADER_VARIABLE_FORMAT_ANY32 = 4;
    public static final int SPVC_MSL_VERTEX_FORMAT_OTHER = 0;
    public static final int SPVC_MSL_VERTEX_FORMAT_UINT8 = 1;
    public static final int SPVC_MSL_VERTEX_FORMAT_UINT16 = 2;
    public static final int SPVC_MSL_SHADER_INPUT_FORMAT_OTHER = 0;
    public static final int SPVC_MSL_SHADER_INPUT_FORMAT_UINT8 = 1;
    public static final int SPVC_MSL_SHADER_INPUT_FORMAT_UINT16 = 2;
    public static final int SPVC_MSL_SHADER_INPUT_FORMAT_ANY16 = 3;
    public static final int SPVC_MSL_SHADER_INPUT_FORMAT_ANY32 = 4;
    public static final int SPVC_MSL_SHADER_VARIABLE_RATE_PER_VERTEX = 0;
    public static final int SPVC_MSL_SHADER_VARIABLE_RATE_PER_PRIMITIVE = 1;
    public static final int SPVC_MSL_SHADER_VARIABLE_RATE_PER_PATCH = 2;
    public static final int SPVC_MSL_SAMPLER_COORD_NORMALIZED = 0;
    public static final int SPVC_MSL_SAMPLER_COORD_PIXEL = 1;
    public static final int SPVC_MSL_SAMPLER_FILTER_NEAREST = 0;
    public static final int SPVC_MSL_SAMPLER_FILTER_LINEAR = 1;
    public static final int SPVC_MSL_SAMPLER_MIP_FILTER_NONE = 0;
    public static final int SPVC_MSL_SAMPLER_MIP_FILTER_NEAREST = 1;
    public static final int SPVC_MSL_SAMPLER_MIP_FILTER_LINEAR = 2;
    public static final int SPVC_MSL_SAMPLER_ADDRESS_CLAMP_TO_ZERO = 0;
    public static final int SPVC_MSL_SAMPLER_ADDRESS_CLAMP_TO_EDGE = 1;
    public static final int SPVC_MSL_SAMPLER_ADDRESS_CLAMP_TO_BORDER = 2;
    public static final int SPVC_MSL_SAMPLER_ADDRESS_REPEAT = 3;
    public static final int SPVC_MSL_SAMPLER_ADDRESS_MIRRORED_REPEAT = 4;
    public static final int SPVC_MSL_SAMPLER_COMPARE_FUNC_NEVER = 0;
    public static final int SPVC_MSL_SAMPLER_COMPARE_FUNC_LESS = 1;
    public static final int SPVC_MSL_SAMPLER_COMPARE_FUNC_LESS_EQUAL = 2;
    public static final int SPVC_MSL_SAMPLER_COMPARE_FUNC_GREATER = 3;
    public static final int SPVC_MSL_SAMPLER_COMPARE_FUNC_GREATER_EQUAL = 4;
    public static final int SPVC_MSL_SAMPLER_COMPARE_FUNC_EQUAL = 5;
    public static final int SPVC_MSL_SAMPLER_COMPARE_FUNC_NOT_EQUAL = 6;
    public static final int SPVC_MSL_SAMPLER_COMPARE_FUNC_ALWAYS = 7;
    public static final int SPVC_MSL_SAMPLER_BORDER_COLOR_TRANSPARENT_BLACK = 0;
    public static final int SPVC_MSL_SAMPLER_BORDER_COLOR_OPAQUE_BLACK = 1;
    public static final int SPVC_MSL_SAMPLER_BORDER_COLOR_OPAQUE_WHITE = 2;
    public static final int SPVC_MSL_FORMAT_RESOLUTION_444 = 0;
    public static final int SPVC_MSL_FORMAT_RESOLUTION_422 = 1;
    public static final int SPVC_MSL_FORMAT_RESOLUTION_420 = 2;
    public static final int SPVC_MSL_CHROMA_LOCATION_COSITED_EVEN = 0;
    public static final int SPVC_MSL_CHROMA_LOCATION_MIDPOINT = 1;
    public static final int SPVC_MSL_COMPONENT_SWIZZLE_IDENTITY = 0;
    public static final int SPVC_MSL_COMPONENT_SWIZZLE_ZERO = 1;
    public static final int SPVC_MSL_COMPONENT_SWIZZLE_ONE = 2;
    public static final int SPVC_MSL_COMPONENT_SWIZZLE_R = 3;
    public static final int SPVC_MSL_COMPONENT_SWIZZLE_G = 4;
    public static final int SPVC_MSL_COMPONENT_SWIZZLE_B = 5;
    public static final int SPVC_MSL_COMPONENT_SWIZZLE_A = 6;
    public static final int SPVC_MSL_SAMPLER_YCBCR_MODEL_CONVERSION_RGB_IDENTITY = 0;
    public static final int SPVC_MSL_SAMPLER_YCBCR_MODEL_CONVERSION_YCBCR_IDENTITY = 1;
    public static final int SPVC_MSL_SAMPLER_YCBCR_MODEL_CONVERSION_YCBCR_BT_709 = 2;
    public static final int SPVC_MSL_SAMPLER_YCBCR_MODEL_CONVERSION_YCBCR_BT_601 = 3;
    public static final int SPVC_MSL_SAMPLER_YCBCR_MODEL_CONVERSION_YCBCR_BT_2020 = 4;
    public static final int SPVC_MSL_SAMPLER_YCBCR_RANGE_ITU_FULL = 0;
    public static final int SPVC_MSL_SAMPLER_YCBCR_RANGE_ITU_NARROW = 1;
    public static final int SPVC_HLSL_BINDING_AUTO_NONE_BIT = 0;
    public static final int SPVC_HLSL_BINDING_AUTO_PUSH_CONSTANT_BIT = 1;
    public static final int SPVC_HLSL_BINDING_AUTO_CBV_BIT = 2;
    public static final int SPVC_HLSL_BINDING_AUTO_SRV_BIT = 4;
    public static final int SPVC_HLSL_BINDING_AUTO_UAV_BIT = 8;
    public static final int SPVC_HLSL_BINDING_AUTO_SAMPLER_BIT = 16;
    public static final int SPVC_HLSL_BINDING_AUTO_ALL = 2147483647;
    public static final int SPVC_HLSL_PUSH_CONSTANT_DESC_SET = -1;
    public static final int SPVC_HLSL_PUSH_CONSTANT_BINDING = 0;
    public static final int SPVC_COMPILER_OPTION_UNKNOWN = 0;
    public static final int SPVC_COMPILER_OPTION_FORCE_TEMPORARY = 16777217;
    public static final int SPVC_COMPILER_OPTION_FLATTEN_MULTIDIMENSIONAL_ARRAYS = 16777218;
    public static final int SPVC_COMPILER_OPTION_FIXUP_DEPTH_CONVENTION = 16777219;
    public static final int SPVC_COMPILER_OPTION_FLIP_VERTEX_Y = 16777220;
    public static final int SPVC_COMPILER_OPTION_GLSL_SUPPORT_NONZERO_BASE_INSTANCE = 33554437;
    public static final int SPVC_COMPILER_OPTION_GLSL_SEPARATE_SHADER_OBJECTS = 33554438;
    public static final int SPVC_COMPILER_OPTION_GLSL_ENABLE_420PACK_EXTENSION = 33554439;
    public static final int SPVC_COMPILER_OPTION_GLSL_VERSION = 33554440;
    public static final int SPVC_COMPILER_OPTION_GLSL_ES = 33554441;
    public static final int SPVC_COMPILER_OPTION_GLSL_VULKAN_SEMANTICS = 33554442;
    public static final int SPVC_COMPILER_OPTION_GLSL_ES_DEFAULT_FLOAT_PRECISION_HIGHP = 33554443;
    public static final int SPVC_COMPILER_OPTION_GLSL_ES_DEFAULT_INT_PRECISION_HIGHP = 33554444;
    public static final int SPVC_COMPILER_OPTION_HLSL_SHADER_MODEL = 67108877;
    public static final int SPVC_COMPILER_OPTION_HLSL_POINT_SIZE_COMPAT = 67108878;
    public static final int SPVC_COMPILER_OPTION_HLSL_POINT_COORD_COMPAT = 67108879;
    public static final int SPVC_COMPILER_OPTION_HLSL_SUPPORT_NONZERO_BASE_VERTEX_BASE_INSTANCE =
            67108880;
    public static final int SPVC_COMPILER_OPTION_MSL_VERSION = 134217745;
    public static final int SPVC_COMPILER_OPTION_MSL_TEXEL_BUFFER_TEXTURE_WIDTH = 134217746;
    public static final int SPVC_COMPILER_OPTION_MSL_AUX_BUFFER_INDEX = 134217747;
    public static final int SPVC_COMPILER_OPTION_MSL_SWIZZLE_BUFFER_INDEX = 134217747;
    public static final int SPVC_COMPILER_OPTION_MSL_INDIRECT_PARAMS_BUFFER_INDEX = 134217748;
    public static final int SPVC_COMPILER_OPTION_MSL_SHADER_OUTPUT_BUFFER_INDEX = 134217749;
    public static final int SPVC_COMPILER_OPTION_MSL_SHADER_PATCH_OUTPUT_BUFFER_INDEX = 134217750;
    public static final int SPVC_COMPILER_OPTION_MSL_SHADER_TESS_FACTOR_OUTPUT_BUFFER_INDEX =
            134217751;
    public static final int SPVC_COMPILER_OPTION_MSL_SHADER_INPUT_WORKGROUP_INDEX = 134217752;
    public static final int SPVC_COMPILER_OPTION_MSL_ENABLE_POINT_SIZE_BUILTIN = 134217753;
    public static final int SPVC_COMPILER_OPTION_MSL_DISABLE_RASTERIZATION = 134217754;
    public static final int SPVC_COMPILER_OPTION_MSL_CAPTURE_OUTPUT_TO_BUFFER = 134217755;
    public static final int SPVC_COMPILER_OPTION_MSL_SWIZZLE_TEXTURE_SAMPLES = 134217756;
    public static final int SPVC_COMPILER_OPTION_MSL_PAD_FRAGMENT_OUTPUT_COMPONENTS = 134217757;
    public static final int SPVC_COMPILER_OPTION_MSL_TESS_DOMAIN_ORIGIN_LOWER_LEFT = 134217758;
    public static final int SPVC_COMPILER_OPTION_MSL_PLATFORM = 134217759;
    public static final int SPVC_COMPILER_OPTION_MSL_ARGUMENT_BUFFERS = 134217760;
    public static final int SPVC_COMPILER_OPTION_GLSL_EMIT_PUSH_CONSTANT_AS_UNIFORM_BUFFER =
            33554465;
    public static final int SPVC_COMPILER_OPTION_MSL_TEXTURE_BUFFER_NATIVE = 134217762;
    public static final int SPVC_COMPILER_OPTION_GLSL_EMIT_UNIFORM_BUFFER_AS_PLAIN_UNIFORMS =
            33554467;
    public static final int SPVC_COMPILER_OPTION_MSL_BUFFER_SIZE_BUFFER_INDEX = 134217764;
    public static final int SPVC_COMPILER_OPTION_EMIT_LINE_DIRECTIVES = 16777253;
    public static final int SPVC_COMPILER_OPTION_MSL_MULTIVIEW = 134217766;
    public static final int SPVC_COMPILER_OPTION_MSL_VIEW_MASK_BUFFER_INDEX = 134217767;
    public static final int SPVC_COMPILER_OPTION_MSL_DEVICE_INDEX = 134217768;
    public static final int SPVC_COMPILER_OPTION_MSL_VIEW_INDEX_FROM_DEVICE_INDEX = 134217769;
    public static final int SPVC_COMPILER_OPTION_MSL_DISPATCH_BASE = 134217770;
    public static final int SPVC_COMPILER_OPTION_MSL_DYNAMIC_OFFSETS_BUFFER_INDEX = 134217771;
    public static final int SPVC_COMPILER_OPTION_MSL_TEXTURE_1D_AS_2D = 134217772;
    public static final int SPVC_COMPILER_OPTION_MSL_ENABLE_BASE_INDEX_ZERO = 134217773;
    public static final int SPVC_COMPILER_OPTION_MSL_IOS_FRAMEBUFFER_FETCH_SUBPASS = 134217774;
    public static final int SPVC_COMPILER_OPTION_MSL_FRAMEBUFFER_FETCH_SUBPASS = 134217774;
    public static final int SPVC_COMPILER_OPTION_MSL_INVARIANT_FP_MATH = 134217775;
    public static final int SPVC_COMPILER_OPTION_MSL_EMULATE_CUBEMAP_ARRAY = 134217776;
    public static final int SPVC_COMPILER_OPTION_MSL_ENABLE_DECORATION_BINDING = 134217777;
    public static final int SPVC_COMPILER_OPTION_MSL_FORCE_ACTIVE_ARGUMENT_BUFFER_RESOURCES =
            134217778;
    public static final int SPVC_COMPILER_OPTION_MSL_FORCE_NATIVE_ARRAYS = 134217779;
    public static final int SPVC_COMPILER_OPTION_ENABLE_STORAGE_IMAGE_QUALIFIER_DEDUCTION =
            16777268;
    public static final int SPVC_COMPILER_OPTION_HLSL_FORCE_STORAGE_BUFFER_AS_UAV = 67108917;
    public static final int SPVC_COMPILER_OPTION_FORCE_ZERO_INITIALIZED_VARIABLES = 16777270;
    public static final int SPVC_COMPILER_OPTION_HLSL_NONWRITABLE_UAV_TEXTURE_AS_SRV = 67108919;
    public static final int SPVC_COMPILER_OPTION_MSL_ENABLE_FRAG_OUTPUT_MASK = 134217784;
    public static final int SPVC_COMPILER_OPTION_MSL_ENABLE_FRAG_DEPTH_BUILTIN = 134217785;
    public static final int SPVC_COMPILER_OPTION_MSL_ENABLE_FRAG_STENCIL_REF_BUILTIN = 134217786;
    public static final int SPVC_COMPILER_OPTION_MSL_ENABLE_CLIP_DISTANCE_USER_VARYING = 134217787;
    public static final int SPVC_COMPILER_OPTION_HLSL_ENABLE_16BIT_TYPES = 67108924;
    public static final int SPVC_COMPILER_OPTION_MSL_MULTI_PATCH_WORKGROUP = 134217789;
    public static final int SPVC_COMPILER_OPTION_MSL_SHADER_INPUT_BUFFER_INDEX = 134217790;
    public static final int SPVC_COMPILER_OPTION_MSL_SHADER_INDEX_BUFFER_INDEX = 134217791;
    public static final int SPVC_COMPILER_OPTION_MSL_VERTEX_FOR_TESSELLATION = 134217792;
    public static final int SPVC_COMPILER_OPTION_MSL_VERTEX_INDEX_TYPE = 134217793;
    public static final int SPVC_COMPILER_OPTION_GLSL_FORCE_FLATTENED_IO_BLOCKS = 33554498;
    public static final int SPVC_COMPILER_OPTION_MSL_MULTIVIEW_LAYERED_RENDERING = 134217795;
    public static final int SPVC_COMPILER_OPTION_MSL_ARRAYED_SUBPASS_INPUT = 134217796;
    public static final int SPVC_COMPILER_OPTION_MSL_R32UI_LINEAR_TEXTURE_ALIGNMENT = 134217797;
    public static final int SPVC_COMPILER_OPTION_MSL_R32UI_ALIGNMENT_CONSTANT_ID = 134217798;
    public static final int SPVC_COMPILER_OPTION_HLSL_FLATTEN_MATRIX_VERTEX_INPUT_SEMANTICS =
            67108935;
    public static final int SPVC_COMPILER_OPTION_MSL_IOS_USE_SIMDGROUP_FUNCTIONS = 134217800;
    public static final int SPVC_COMPILER_OPTION_MSL_EMULATE_SUBGROUPS = 134217801;
    public static final int SPVC_COMPILER_OPTION_MSL_FIXED_SUBGROUP_SIZE = 134217802;
    public static final int SPVC_COMPILER_OPTION_MSL_FORCE_SAMPLE_RATE_SHADING = 134217803;
    public static final int SPVC_COMPILER_OPTION_MSL_IOS_SUPPORT_BASE_VERTEX_INSTANCE = 134217804;
    public static final int SPVC_COMPILER_OPTION_GLSL_OVR_MULTIVIEW_VIEW_COUNT = 33554509;
    public static final int SPVC_COMPILER_OPTION_RELAX_NAN_CHECKS = 16777294;
    public static final int SPVC_COMPILER_OPTION_MSL_RAW_BUFFER_TESE_INPUT = 134217807;
    public static final int SPVC_COMPILER_OPTION_MSL_SHADER_PATCH_INPUT_BUFFER_INDEX = 134217808;
    public static final int SPVC_COMPILER_OPTION_MSL_MANUAL_HELPER_INVOCATION_UPDATES = 134217809;
    public static final int SPVC_COMPILER_OPTION_MSL_CHECK_DISCARDED_FRAG_STORES = 134217810;
    public static final int SPVC_COMPILER_OPTION_GLSL_ENABLE_ROW_MAJOR_LOAD_WORKAROUND = 33554515;
    public static final int SPVC_COMPILER_OPTION_MSL_ARGUMENT_BUFFERS_TIER = 134217812;
    public static final int SPVC_COMPILER_OPTION_MSL_SAMPLE_DREF_LOD_ARRAY_AS_GRAD = 134217813;
    public static final int SPVC_COMPILER_OPTION_MSL_READWRITE_TEXTURE_FENCES = 134217814;
    public static final int SPVC_COMPILER_OPTION_MSL_REPLACE_RECURSIVE_INPUTS = 134217815;
    public static final int SPVC_COMPILER_OPTION_MSL_AGX_MANUAL_CUBE_GRAD_FIXUP = 134217816;
    public static final int SPVC_COMPILER_OPTION_MSL_FORCE_FRAGMENT_WITH_SIDE_EFFECTS_EXECUTION =
            134217817;
    public static final int SPVC_COMPILER_OPTION_HLSL_USE_ENTRY_POINT_NAME = 67108954;
    public static final int SPVC_COMPILER_OPTION_HLSL_PRESERVE_STRUCTURED_BUFFERS = 67108955;
    public static final int SPVC_COMPILER_OPTION_MSL_AUTO_DISABLE_RASTERIZATION = 134217820;
    public static final int SPVC_COMPILER_OPTION_MSL_ENABLE_POINT_SIZE_DEFAULT = 134217821;
    public static final int SPVC_COMPILER_OPTION_HLSL_USER_SEMANTIC = 67108958;

    private static final SharedLibrary LIBRARY = new PageLibrary("spirv-cross");

    // owns every handle and allocation made under it
    private static final class Context {
        final List<Long> handles = new ArrayList<>();
        final List<ByteBuffer> allocations = new ArrayList<>();
        String error = "";

        long hold(Object value) {
            long handle = Handles.add(value);
            handles.add(handle);
            return handle;
        }

        ByteBuffer keep(ByteBuffer buffer) {
            allocations.add(buffer);
            return buffer;
        }

        int fail(int result, String message) {
            error = message;
            return result;
        }

        void release() {
            for (ByteBuffer buffer : allocations) {
                MemoryUtil.memFree(buffer);
            }
            allocations.clear();
        }
    }

    private record ParsedIr(int[] words) {
    }

    private static final class CompilerState {
        final Context context;
        final int backend;
        final Reflection reflection;
        final Map<Integer, Long> types = new HashMap<>();
        final Map<Integer, Integer> options = new HashMap<>();
        String entryPoint;
        int model;

        CompilerState(Context context, int backend, Reflection reflection) {
            this.context = context;
            this.backend = backend;
            this.reflection = reflection;
            this.entryPoint = reflection.firstEntryPoint();
            this.model = reflection.entryPoint(entryPoint, -1);
        }

        boolean option(int option) {
            return options.getOrDefault(option, 0) != 0;
        }
    }

    private record Options(CompilerState compiler, Map<Integer, Integer> values) {
    }

    private record Resources(CompilerState compiler) {
    }

    private record TypeHandle(Reflection reflection, int id) {
    }

    private Spvc() {
    }

    public static SharedLibrary getLibrary() {
        return LIBRARY;
    }

    public static void spvc_get_version(IntBuffer major, IntBuffer minor, IntBuffer patch) {
        major.put(major.position(), SPVC_C_API_VERSION_MAJOR);
        minor.put(minor.position(), SPVC_C_API_VERSION_MINOR);
        patch.put(patch.position(), SPVC_C_API_VERSION_PATCH);
    }

    // ---- context

    public static int spvc_context_create(PointerBuffer context) {
        context.put(context.position(), Handles.add(new Context()));
        return SPVC_SUCCESS;
    }

    public static void spvc_context_destroy(long context) {
        Context held = Handles.get(context, Context.class);
        if (held == null) {
            return;
        }
        held.release();
        for (long handle : held.handles) {
            Handles.drop(handle);
        }
        Handles.drop(context);
    }

    public static void spvc_context_release_allocations(long context) {
        context(context).release();
    }

    public static String spvc_context_get_last_error_string(long context) {
        return context(context).error;
    }

    public static int spvc_context_parse_spirv(long context, IntBuffer spirv, long word_count,
                                               PointerBuffer parsed_ir) {
        Context held = context(context);
        int[] words = new int[(int) word_count];
        for (int at = 0; at < words.length; at++) {
            words[at] = spirv.get(spirv.position() + at);
        }
        try {
            Module.parse(words);
        } catch (ShaderException e) {
            return held.fail(SPVC_ERROR_INVALID_SPIRV, e.getMessage());
        }
        parsed_ir.put(parsed_ir.position(), held.hold(new ParsedIr(words)));
        return SPVC_SUCCESS;
    }

    public static int spvc_context_create_compiler(long context, int backend, long parsed_ir,
                                                   int mode, PointerBuffer compiler) {
        Context held = context(context);
        ParsedIr ir = Handles.get(parsed_ir, ParsedIr.class);
        if (ir == null) {
            return held.fail(SPVC_ERROR_INVALID_ARGUMENT, "no parsed ir");
        }
        if (backend != SPVC_BACKEND_NONE && backend != SPVC_BACKEND_GLSL) {
            return held.fail(SPVC_ERROR_INVALID_ARGUMENT, "only the none and glsl backends "
                    + "exist");
        }
        Reflection reflection = new Reflection(Module.parse(ir.words()));
        compiler.put(compiler.position(), held.hold(new CompilerState(held, backend,
                reflection)));
        return SPVC_SUCCESS;
    }

    // ---- compiling

    public static int spvc_compiler_get_current_id_bound(long compiler) {
        return compiler(compiler).reflection.idBound();
    }

    public static int spvc_compiler_create_compiler_options(long compiler,
                                                            PointerBuffer options) {
        CompilerState held = compiler(compiler);
        options.put(options.position(), held.context.hold(new Options(held,
                new HashMap<>(held.options))));
        return SPVC_SUCCESS;
    }

    public static int spvc_compiler_options_set_bool(long options, int option, boolean value) {
        return spvc_compiler_options_set_uint(options, option, value ? 1 : 0);
    }

    public static int spvc_compiler_options_set_uint(long options, int option, int value) {
        Options held = Handles.get(options, Options.class);
        if (held == null) {
            return SPVC_ERROR_INVALID_ARGUMENT;
        }
        held.values().put(option, value);
        return SPVC_SUCCESS;
    }

    public static int spvc_compiler_install_compiler_options(long compiler, long options) {
        CompilerState held = compiler(compiler);
        Options installed = Handles.get(options, Options.class);
        if (installed == null) {
            return held.context.fail(SPVC_ERROR_INVALID_ARGUMENT, "no compiler options");
        }
        held.options.clear();
        held.options.putAll(installed.values());
        return SPVC_SUCCESS;
    }

    public static int spvc_compiler_compile(long compiler, PointerBuffer source) {
        CompilerState held = compiler(compiler);
        if (held.backend != SPVC_BACKEND_GLSL) {
            return held.context.fail(SPVC_ERROR_INVALID_ARGUMENT, "the none backend writes "
                    + "no source");
        }
        if (held.option(SPVC_COMPILER_OPTION_GLSL_ES)) {
            return held.context.fail(SPVC_ERROR_UNSUPPORTED_SPIRV, "glsl es is not written");
        }
        int version = held.options.getOrDefault(SPVC_COMPILER_OPTION_GLSL_VERSION, 450);
        try {
            String glsl = new Decompiler(held.reflection.module(), new Decompiler.Options(
                    version, held.option(SPVC_COMPILER_OPTION_FORCE_ZERO_INITIALIZED_VARIABLES)))
                    .decompile(held.entryPoint, held.model);
            ByteBuffer text = held.context.keep(MemoryUtil.memUTF8(glsl));
            source.put(source.position(), MemoryUtil.memAddress(text));
            return SPVC_SUCCESS;
        } catch (ShaderException e) {
            return held.context.fail(SPVC_ERROR_UNSUPPORTED_SPIRV, e.getMessage());
        }
    }

    public static int spvc_compiler_set_entry_point(long compiler, ByteBuffer name,
                                                    int execution_model) {
        return spvc_compiler_set_entry_point(compiler, text(name), execution_model);
    }

    public static int spvc_compiler_set_entry_point(long compiler, CharSequence name,
                                                    int execution_model) {
        CompilerState held = compiler(compiler);
        if (held.reflection.entryPoint(name.toString(), execution_model) < 0) {
            return held.context.fail(SPVC_ERROR_INVALID_ARGUMENT, "no entry point " + name);
        }
        held.entryPoint = name.toString();
        held.model = execution_model;
        return SPVC_SUCCESS;
    }

    public static int spvc_compiler_get_execution_model(long compiler) {
        return compiler(compiler).model;
    }

    // ---- resources

    public static int spvc_compiler_create_shader_resources(long compiler,
                                                            PointerBuffer resources) {
        CompilerState held = compiler(compiler);
        resources.put(resources.position(), held.context.hold(new Resources(held)));
        return SPVC_SUCCESS;
    }

    public static int spvc_resources_get_resource_list_for_type(long resources, int type,
            PointerBuffer resource_list, PointerBuffer resource_size) {
        Resources held = Handles.get(resources, Resources.class);
        if (held == null) {
            return SPVC_ERROR_INVALID_ARGUMENT;
        }
        CompilerState compiler = held.compiler();
        List<Reflection.Resource> found = compiler.reflection.resources(type);
        // never null, even when empty
        SpvcReflectedResource.Buffer list = new SpvcReflectedResource.Buffer(compiler.context
                .keep(MemoryUtil.memCalloc(Math.max(1, found.size())
                        * SpvcReflectedResource.SIZEOF)));
        for (int at = 0; at < found.size(); at++) {
            Reflection.Resource resource = found.get(at);
            list.get(at).set(resource.id(), resource.baseType(), resource.type(),
                    compiler.context.keep(MemoryUtil.memUTF8(resource.name())));
        }
        resource_list.put(resource_list.position(), list.address0());
        resource_size.put(resource_size.position(), found.size());
        return SPVC_SUCCESS;
    }

    // ---- names and decorations

    public static void spvc_compiler_set_name(long compiler, int id, ByteBuffer argument) {
        spvc_compiler_set_name(compiler, id, text(argument));
    }

    public static void spvc_compiler_set_name(long compiler, int id, CharSequence argument) {
        compiler(compiler).reflection.rename(id, argument.toString());
    }

    public static String spvc_compiler_get_name(long compiler, int id) {
        return compiler(compiler).reflection.name(id);
    }

    public static String spvc_compiler_get_member_name(long compiler, int id,
                                                       int member_index) {
        return compiler(compiler).reflection.memberName(id, member_index);
    }

    public static boolean spvc_compiler_has_decoration(long compiler, int id, int decoration) {
        return compiler(compiler).reflection.decorated(id, decoration);
    }

    public static int spvc_compiler_get_decoration(long compiler, int id, int decoration) {
        return compiler(compiler).reflection.decoration(id, decoration);
    }

    public static int spvc_compiler_get_member_decoration(long compiler, int id,
                                                          int member_index, int decoration) {
        return compiler(compiler).reflection.memberDecoration(id, member_index, decoration);
    }

    public static boolean spvc_compiler_get_binary_offset_for_decoration(long compiler, int id,
            int decoration, IntBuffer word_offset) {
        int offset = compiler(compiler).reflection.decorationOffset(id, decoration);
        if (offset < 0) {
            return false;
        }
        word_offset.put(word_offset.position(), offset);
        return true;
    }

    // ---- types

    public static long spvc_compiler_get_type_handle(long compiler, int id) {
        CompilerState held = compiler(compiler);
        return held.types.computeIfAbsent(id, key -> held.context.hold(
                new TypeHandle(held.reflection, key)));
    }

    public static int spvc_type_get_base_type_id(long type) {
        TypeHandle held = type(type);
        return held.reflection().base(held.id());
    }

    public static int spvc_type_get_basetype(long type) {
        TypeHandle held = type(type);
        return held.reflection().baseType(held.id());
    }

    public static int spvc_type_get_bit_width(long type) {
        TypeHandle held = type(type);
        return held.reflection().bitWidth(held.id());
    }

    public static int spvc_type_get_vector_size(long type) {
        TypeHandle held = type(type);
        return held.reflection().vectorSize(held.id());
    }

    public static int spvc_type_get_columns(long type) {
        TypeHandle held = type(type);
        return held.reflection().columns(held.id());
    }

    public static int spvc_type_get_num_array_dimensions(long type) {
        TypeHandle held = type(type);
        return held.reflection().arrayDimensions(held.id()).length;
    }

    public static int spvc_type_get_array_dimension(long type, int dimension) {
        TypeHandle held = type(type);
        return held.reflection().arrayDimensions(held.id())[dimension];
    }

    public static int spvc_type_get_num_member_types(long type) {
        TypeHandle held = type(type);
        return held.reflection().memberTypes(held.id()).length;
    }

    public static int spvc_type_get_member_type(long type, int index) {
        TypeHandle held = type(type);
        return held.reflection().memberTypes(held.id())[index];
    }

    public static int spvc_type_get_storage_class(long type) {
        TypeHandle held = type(type);
        return held.reflection().storageClass(held.id());
    }

    public static int spvc_type_get_image_sampled_type(long type) {
        TypeHandle held = type(type);
        return held.reflection().imageSampledType(held.id());
    }

    public static int spvc_type_get_image_dimension(long type) {
        TypeHandle held = type(type);
        return held.reflection().imageDimension(held.id());
    }

    public static boolean spvc_type_get_image_is_depth(long type) {
        TypeHandle held = type(type);
        return held.reflection().imageDepth(held.id());
    }

    public static boolean spvc_type_get_image_arrayed(long type) {
        TypeHandle held = type(type);
        return held.reflection().imageArrayed(held.id());
    }

    public static boolean spvc_type_get_image_multisampled(long type) {
        TypeHandle held = type(type);
        return held.reflection().imageMultisampled(held.id());
    }

    public static boolean spvc_type_get_image_is_storage(long type) {
        TypeHandle held = type(type);
        return held.reflection().imageStorage(held.id());
    }

    public static int spvc_compiler_get_declared_struct_size(long compiler, long struct_type,
                                                             PointerBuffer size) {
        TypeHandle held = type(struct_type);
        size.put(size.position(), held.reflection().declaredStructSize(held.id()));
        return SPVC_SUCCESS;
    }

    public static int spvc_compiler_get_declared_struct_member_size(long compiler,
            long struct_type, int index, PointerBuffer size) {
        TypeHandle held = type(struct_type);
        size.put(size.position(), held.reflection().declaredMemberSize(held.id(), index));
        return SPVC_SUCCESS;
    }

    public static int spvc_compiler_type_struct_member_offset(long compiler, long type,
                                                              int index, IntBuffer offset) {
        TypeHandle held = type(type);
        offset.put(offset.position(), held.reflection().memberOffset(
                held.reflection().base(held.id()), index));
        return SPVC_SUCCESS;
    }

    public static int spvc_compiler_type_struct_member_array_stride(long compiler, long type,
                                                                    int index, IntBuffer stride) {
        TypeHandle held = type(type);
        stride.put(stride.position(), held.reflection().arrayStride(held.id(), index));
        return SPVC_SUCCESS;
    }

    public static int spvc_compiler_type_struct_member_matrix_stride(long compiler, long type,
                                                                     int index, IntBuffer stride) {
        TypeHandle held = type(type);
        stride.put(stride.position(), held.reflection().matrixStride(held.id(), index));
        return SPVC_SUCCESS;
    }

    // ---- handles

    private static Context context(long context) {
        Context held = Handles.get(context, Context.class);
        if (held == null) {
            throw new IllegalArgumentException("not an spvc context: " + context);
        }
        return held;
    }

    private static CompilerState compiler(long compiler) {
        CompilerState held = Handles.get(compiler, CompilerState.class);
        if (held == null) {
            throw new IllegalArgumentException("not an spvc compiler: " + compiler);
        }
        return held;
    }

    private static TypeHandle type(long type) {
        TypeHandle held = Handles.get(type, TypeHandle.class);
        if (held == null) {
            throw new IllegalArgumentException("not an spvc type: " + type);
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
