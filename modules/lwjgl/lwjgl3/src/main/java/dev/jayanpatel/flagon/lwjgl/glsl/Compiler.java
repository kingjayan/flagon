package dev.jayanpatel.flagon.lwjgl.glsl;

import java.util.List;
import java.util.Map;

// GLSL to SPIR-V for Vulkan, as glslang compiles desktop GLSL: one stage per call
public final class Compiler {
    public enum Stage { VERTEX, FRAGMENT, COMPUTE }

    // name is empty when the include failed; text then says why
    public record Source(String name, String text) {
    }

    public interface Includer {
        Source include(String requested, boolean relative, String requesting, int depth);
    }

    public record Options(Stage stage, String entryPoint, Map<String, String> defines,
            Includer includer, boolean autoBind) {
    }

    private Compiler() {
    }

    // throws GlslException with a glslang-style message
    public static int[] compile(String source, String name, Options options) {
        Preprocessor preprocessor = new Preprocessor(options.includer(), options.defines());
        List<Token> tokens = preprocessor.run(source, name);
        if (preprocessor.version() < 140) {
            throw new GlslException(name, 1, "'#version' : Desktop shaders for Vulkan SPIR-V"
                    + " require version 140 or higher");
        }
        List<Ast.Decl> unit = Parser.parse(tokens);
        Generator generator = new Generator(options.stage(), preprocessor.version(),
                options.autoBind());
        return generator.generate(unit, options.entryPoint());
    }
}
