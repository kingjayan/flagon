package org.lwjgl.system;

import java.util.function.Function;

// lwjgl's settings, read from system properties as the real class does
public class Configuration<T> {
    private static final Function<String, Object> STRING = System::getProperty;
    private static final Function<String, Object> INT = Integer::getInteger;
    private static final Function<String, Object> BOOLEAN = property -> {
        String value = System.getProperty(property);
        return value == null ? null : Boolean.parseBoolean(value);
    };

    public static final Configuration<String> LIBRARY_PATH =
            new Configuration<>("org.lwjgl.librarypath", STRING);
    public static final Configuration<Object> BUNDLED_LIBRARY_NAME_MAPPER =
            new Configuration<>("org.lwjgl.system.bundledLibrary.nameMapper", STRING);
    public static final Configuration<Object> BUNDLED_LIBRARY_PATH_MAPPER =
            new Configuration<>("org.lwjgl.system.bundledLibrary.pathMapper", STRING);
    public static final Configuration<String> SHARED_LIBRARY_EXTRACT_DIRECTORY =
            new Configuration<>("org.lwjgl.system.SharedLibraryExtractDirectory", STRING);
    public static final Configuration<String> SHARED_LIBRARY_EXTRACT_PATH =
            new Configuration<>("org.lwjgl.system.SharedLibraryExtractPath", STRING);
    public static final Configuration<Boolean> SHARED_LIBRARY_EXTRACT_FORCE =
            new Configuration<>("org.lwjgl.system.SharedLibraryExtractForce", BOOLEAN);
    public static final Configuration<Boolean> EMULATE_SYSTEM_LOADLIBRARY =
            new Configuration<>("org.lwjgl.system.EmulateSystemLoadLibrary", BOOLEAN);
    public static final Configuration<String> LIBRARY_NAME =
            new Configuration<>("org.lwjgl.libname", STRING);
    public static final Configuration<Object> MEMORY_BACKEND =
            new Configuration<>("org.lwjgl.system.memoryBackend", STRING);
    public static final Configuration<Object> MEMORY_ALLOCATOR =
            new Configuration<>("org.lwjgl.system.allocator", STRING);
    public static final Configuration<Integer> STACK_SIZE =
            new Configuration<>("org.lwjgl.system.stackSize", INT);
    public static final Configuration<Integer> ARRAY_TLC_SIZE =
            new Configuration<>("org.lwjgl.system.arrayTLCSize", INT);
    public static final Configuration<Integer> JNI_NATIVE_INTERFACE_FUNCTION_COUNT =
            new Configuration<>("org.lwjgl.system.JNINativeInterfaceSize", INT);
    public static final Configuration<Boolean> DISABLE_CHECKS =
            new Configuration<>("org.lwjgl.util.NoChecks", BOOLEAN);
    public static final Configuration<Boolean> DISABLE_FUNCTION_CHECKS =
            new Configuration<>("org.lwjgl.util.NoFunctionChecks", BOOLEAN);
    public static final Configuration<Boolean> DISABLE_HASH_CHECKS =
            new Configuration<>("org.lwjgl.util.NoHashChecks", BOOLEAN);
    public static final Configuration<Boolean> DEBUG =
            new Configuration<>("org.lwjgl.util.Debug", BOOLEAN);
    public static final Configuration<Boolean> DEBUG_LOADER =
            new Configuration<>("org.lwjgl.util.DebugLoader", BOOLEAN);
    public static final Configuration<Boolean> DEBUG_GENERATOR =
            new Configuration<>("org.lwjgl.util.DebugGenerator", BOOLEAN);
    public static final Configuration<Object> DEBUG_STREAM =
            new Configuration<>("org.lwjgl.util.DebugStream", STRING);
    public static final Configuration<Boolean> DEBUG_MEMORY_ALLOCATOR =
            new Configuration<>("org.lwjgl.util.DebugAllocator", BOOLEAN);
    public static final Configuration<Boolean> DEBUG_MEMORY_ALLOCATOR_INTERNAL =
            new Configuration<>("org.lwjgl.util.DebugAllocator.internal", BOOLEAN);
    public static final Configuration<Boolean> DEBUG_MEMORY_ALLOCATOR_FAST =
            new Configuration<>("org.lwjgl.util.DebugAllocator.fast", BOOLEAN);
    public static final Configuration<Boolean> DEBUG_STACK =
            new Configuration<>("org.lwjgl.util.DebugStack", BOOLEAN);
    public static final Configuration<Boolean> DEBUG_FUNCTIONS =
            new Configuration<>("org.lwjgl.util.DebugFunctions", BOOLEAN);
    public static final Configuration<Object> FFM_DEFAULT_NULLABLE_ANNOTATION =
            new Configuration<>("org.lwjgl.system.ffm.nullable", STRING);
    public static final Configuration<String> FFM_UPCALL_ARENA =
            new Configuration<>("org.lwjgl.system.ffm.upcall.arena", STRING);
    public static final Configuration<Boolean> FFM_UPCALL_EXCEPTION_CATCH =
            new Configuration<>("org.lwjgl.system.ffm.upcall.exception.catch", BOOLEAN);
    public static final Configuration<Object> FFM_UPCALL_EXCEPTION_HANDLER =
            new Configuration<>("org.lwjgl.system.ffm.upcall.exception.handler", STRING);
    public static final Configuration<String> ASSIMP_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.assimp.libname", STRING);
    public static final Configuration<String> ASSIMP_DRACO_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.assimp.draco.libname", STRING);
    public static final Configuration<String> BGFX_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.bgfx.libname", STRING);
    public static final Configuration<Boolean> EGL_EXPLICIT_INIT =
            new Configuration<>("org.lwjgl.egl.explicitInit", BOOLEAN);
    public static final Configuration<String> EGL_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.egl.libname", STRING);
    public static final Configuration<Object> EGL_EXTENSION_FILTER =
            new Configuration<>("org.lwjgl.egl.extensionFilter", STRING);
    public static final Configuration<String> FMOD_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.fmod.libname", STRING);
    public static final Configuration<String> FMOD_STUDIO_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.fmod.studio.libname", STRING);
    public static final Configuration<String> FMOD_FSBANK_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.fmod.fsbank.libname", STRING);
    public static final Configuration<String> FREETYPE_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.freetype.libname", STRING);
    public static final Configuration<String> GLFW_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.glfw.libname", STRING);
    public static final Configuration<Boolean> GLFW_CHECK_THREAD0 =
            new Configuration<>("org.lwjgl.glfw.checkThread0", BOOLEAN);
    public static final Configuration<Object> HARFBUZZ_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.harfbuzz.libname", STRING);
    public static final Configuration<String> HARFBUZZ_GPU_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.harfbuzz.gpu.libname", STRING);
    public static final Configuration<String> HARFBUZZ_RASTER_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.harfbuzz.raster.libname", STRING);
    public static final Configuration<String> HARFBUZZ_VECTOR_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.harfbuzz.vector.libname", STRING);
    public static final Configuration<String> HWLOC_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.hwloc.libname", STRING);
    public static final Configuration<String> JAWT_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.system.jawt.libname", STRING);
    public static final Configuration<String> JEMALLOC_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.system.jemalloc.libname", STRING);
    public static final Configuration<String> KTX_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.ktx.libname", STRING);
    public static final Configuration<String> LLVM_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.llvm.libname", STRING);
    public static final Configuration<String> LLVM_CLANG_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.llvm.clang.libname", STRING);
    public static final Configuration<String> LLVM_LTO_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.llvm.lto.libname", STRING);
    public static final Configuration<String> MIMALLOC_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.system.mimalloc.libname", STRING);
    public static final Configuration<Boolean> NFD_LINUX_PORTAL =
            new Configuration<>("org.lwjgl.nfd.linux.portal", BOOLEAN);
    public static final Configuration<String> ODBC_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.odbc.libname", STRING);
    public static final Configuration<Boolean> OPENAL_EXPLICIT_INIT =
            new Configuration<>("org.lwjgl.openal.explicitInit", BOOLEAN);
    public static final Configuration<String> OPENAL_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.openal.libname", STRING);
    public static final Configuration<Object> OPENAL_EXTENSION_FILTER =
            new Configuration<>("org.lwjgl.openal.extensionFilter", STRING);
    public static final Configuration<Boolean> OPENCL_EXPLICIT_INIT =
            new Configuration<>("org.lwjgl.opencl.explicitInit", BOOLEAN);
    public static final Configuration<String> OPENCL_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.opencl.libname", STRING);
    public static final Configuration<Object> OPENCL_EXTENSION_FILTER =
            new Configuration<>("org.lwjgl.opencl.extensionFilter", STRING);
    public static final Configuration<Boolean> OPENGL_EXPLICIT_INIT =
            new Configuration<>("org.lwjgl.opengl.explicitInit", BOOLEAN);
    public static final Configuration<String> OPENGL_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.opengl.libname", STRING);
    public static final Configuration<String> OPENGL_OSMESA_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.opengl.osmesa.libname", STRING);
    public static final Configuration<Object> OPENGL_MAXVERSION =
            new Configuration<>("org.lwjgl.opengl.maxVersion", STRING);
    public static final Configuration<Object> OPENGL_EXTENSION_FILTER =
            new Configuration<>("org.lwjgl.opengl.extensionFilter", STRING);
    public static final Configuration<String> OPENGL_CONTEXT_API =
            new Configuration<>("org.lwjgl.opengl.contextAPI", STRING);
    public static final Configuration<Boolean> OPENGLES_EXPLICIT_INIT =
            new Configuration<>("org.lwjgl.opengles.explicitInit", BOOLEAN);
    public static final Configuration<String> OPENGLES_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.opengles.libname", STRING);
    public static final Configuration<Object> OPENGLES_MAXVERSION =
            new Configuration<>("org.lwjgl.opengles.maxVersion", STRING);
    public static final Configuration<Object> OPENGLES_EXTENSION_FILTER =
            new Configuration<>("org.lwjgl.opengles.extensionFilter", STRING);
    public static final Configuration<String> OPENGLES_CONTEXT_API =
            new Configuration<>("org.lwjgl.opengles.contextAPI", STRING);
    public static final Configuration<Boolean> OPENXR_EXPLICIT_INIT =
            new Configuration<>("org.lwjgl.openxr.explicitInit", BOOLEAN);
    public static final Configuration<String> OPENXR_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.openxr.libname", STRING);
    public static final Configuration<String> OPUS_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.opus.libname", STRING);
    public static final Configuration<String> RENDERDOC_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.renderdoc.libname", STRING);
    public static final Configuration<String> SDL_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.sdl.libname", STRING);
    public static final Configuration<String> SHADERC_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.shaderc.libname", STRING);
    public static final Configuration<String> GLSLANG_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.shaderc.glslang.libname", STRING);
    public static final Configuration<String> GLSLANG_RESOURCE_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.shaderc.glslang_resource.libname", STRING);
    public static final Configuration<String> SPIRV_TOOLS_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.shaderc.spirv_tools.libname", STRING);
    public static final Configuration<String> SPIRV_TOOLS_OPTIMIZER_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.shaderc.spirv_tools_optimizer.libname", STRING);
    public static final Configuration<String> SPVC_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.spvc.libname", STRING);
    public static final Configuration<Boolean> VULKAN_EXPLICIT_INIT =
            new Configuration<>("org.lwjgl.vulkan.explicitInit", BOOLEAN);
    public static final Configuration<String> VULKAN_LIBRARY_NAME =
            new Configuration<>("org.lwjgl.vulkan.libname", STRING);

    private final String property;
    private volatile T state;

    @SuppressWarnings("unchecked")
    Configuration(String property, Function<String, Object> init) {
        this.property = property;
        this.state = (T) init.apply(property);
    }

    public String getProperty() {
        return property;
    }

    public void set(T value) {
        this.state = value;
    }

    public T get() {
        return state;
    }

    public T get(T defaultValue) {
        T current = state;
        return current == null ? defaultValue : current;
    }
}
