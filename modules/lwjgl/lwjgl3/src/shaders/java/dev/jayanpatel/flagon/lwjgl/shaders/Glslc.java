package dev.jayanpatel.flagon.lwjgl.shaders;

import static org.lwjgl.util.shaderc.Shaderc.*;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

// compiles every .vert, .frag and .comp in the given folders to a .spv beside it
public final class Glslc {
    private Glslc() {
    }

    public static void main(String[] folders) throws IOException {
        long compiler = shaderc_compiler_initialize();
        long options = shaderc_compile_options_initialize();
        shaderc_compile_options_set_target_env(options, shaderc_target_env_vulkan,
                shaderc_env_version_vulkan_1_3);
        try {
            for (String folder : folders) {
                List<Path> sources;
                try (Stream<Path> files = Files.list(Path.of(folder))) {
                    sources = files.filter(path -> path.toString().matches(".*\\.(vert|frag|comp)"))
                            .sorted().toList();
                }
                for (Path source : sources) {
                    compile(compiler, options, source);
                }
            }
        } finally {
            shaderc_compile_options_release(options);
            shaderc_compiler_release(compiler);
        }
    }

    private static void compile(long compiler, long options, Path source) throws IOException {
        String name = source.getFileName().toString();
        int kind = name.endsWith(".vert") ? shaderc_vertex_shader
                : name.endsWith(".frag") ? shaderc_fragment_shader : shaderc_compute_shader;
        long result = shaderc_compile_into_spv(compiler, Files.readString(source), kind, name,
                "main", options);
        try {
            if (shaderc_result_get_compilation_status(result)
                    != shaderc_compilation_status_success) {
                throw new IllegalStateException(shaderc_result_get_error_message(result));
            }
            ByteBuffer bytes = shaderc_result_get_bytes(result);
            byte[] words = new byte[bytes.remaining()];
            bytes.get(words);
            Files.write(source.resolveSibling(name + ".spv"), words);
        } finally {
            shaderc_result_release(result);
        }
    }
}
