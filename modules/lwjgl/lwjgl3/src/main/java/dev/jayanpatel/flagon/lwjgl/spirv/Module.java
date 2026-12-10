package dev.jayanpatel.flagon.lwjgl.spirv;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// parsed spir-v module; types, constants, decorations, globals, func bodies
public final class Module {
    static final int MAGIC = 0x07230203;

    final Map<Integer, Type> types = new HashMap<>();
    final Map<Integer, Instruction> constants = new LinkedHashMap<>();
    final Map<Integer, Map<Integer, int[]>> decorations = new HashMap<>();
    final Map<Long, Map<Integer, int[]>> memberDecorations = new HashMap<>();
    final Map<Integer, Instruction> globals = new LinkedHashMap<>();
    final Map<Integer, Function> functions = new LinkedHashMap<>();
    final Map<Integer, String> imports = new HashMap<>();
    final List<EntryPoint> entryPoints = new ArrayList<>();
    final Map<Integer, Integer> resultTypes = new HashMap<>();
    final Map<Integer, String> names = new HashMap<>();
    final Map<Long, String> memberNames = new HashMap<>();
    final Map<Long, Integer> decorationOffsets = new HashMap<>();
    int bound;

    private Module() {
    }

    public static Module parse(int[] words) {
        if (words.length < 5 || words[0] != MAGIC) {
            throw new ShaderException("not spir-v: the module has no magic number");
        }
        Module module = new Module();
        module.bound = words[3];
        Function function = null;
        Block block = null;
        int at = 5;
        while (at < words.length) {
            int count = words[at] >>> 16;
            int opcode = words[at] & 0xFFFF;
            if (count == 0 || at + count > words.length) {
                throw new ShaderException("spir-v instruction at word " + at
                        + " runs past the end");
            }
            Instruction instruction = new Instruction(opcode, java.util.Arrays.copyOfRange(words,
                    at + 1, at + count));
            int start = at;
            at += count;
            switch (opcode) {
                case Op.FUNCTION -> {
                    function = new Function(instruction.word(1), instruction.word(0));
                    module.functions.put(function.id, function);
                    module.resultTypes.put(function.id, instruction.word(0));
                }
                case Op.FUNCTION_PARAMETER -> {
                    function.parameters.add(instruction);
                    module.resultTypes.put(instruction.word(1), instruction.word(0));
                }
                case Op.FUNCTION_END -> {
                    function = null;
                    block = null;
                }
                case Op.LABEL -> {
                    block = new Block(instruction.word(0));
                    function.blocks.put(block.label, block);
                    if (function.entry == 0) {
                        function.entry = block.label;
                    }
                }
                default -> {
                    if (function != null) {
                        module.body(block, instruction);
                    } else {
                        module.global(instruction, start);
                    }
                }
            }
        }
        return module;
    }

    private void body(Block block, Instruction instruction) {
        switch (instruction.opcode) {
            case Op.LOOP_MERGE, Op.SELECTION_MERGE -> block.merge = instruction;
            case Op.BRANCH, Op.BRANCH_CONDITIONAL, Op.SWITCH, Op.RETURN, Op.RETURN_VALUE,
                 Op.KILL, Op.UNREACHABLE, Op.TERMINATE_INVOCATION ->
                    block.terminator = instruction;
            case Op.LINE, Op.NO_LINE, Op.NOP -> {
            }
            default -> {
                if (instruction.opcode == Op.PHI) {
                    block.phis.add(instruction);
                }
                block.body.add(instruction);
                if (Op.hasResult(instruction.opcode)) {
                    resultTypes.put(instruction.word(1), instruction.word(0));
                }
            }
        }
    }

    private void global(Instruction instruction, int start) {
        int op = instruction.opcode;
        switch (op) {
            case Op.EXT_INST_IMPORT -> imports.put(instruction.word(0), instruction.string(1));
            case Op.NAME -> names.put(instruction.word(0), instruction.string(1));
            case Op.MEMBER_NAME -> memberNames.put(key(instruction.word(0), instruction.word(1)),
                    instruction.string(2));
            case Op.ENTRY_POINT -> {
                EntryPoint entry = new EntryPoint(instruction.word(0), instruction.word(1),
                        instruction.string(2), instruction.tail(instruction.afterString(2)));
                entryPoints.add(entry);
            }
            case Op.EXECUTION_MODE, Op.EXECUTION_MODE_ID -> {
                for (EntryPoint entry : entryPoints) {
                    if (entry.function == instruction.word(0)) {
                        entry.modes.put(instruction.word(1), instruction.words);
                    }
                }
            }
            case Op.DECORATE, Op.DECORATE_ID -> {
                decorations.computeIfAbsent(instruction.word(0), key -> new HashMap<>())
                        .put(instruction.word(1), instruction.tail(2));
                if (instruction.count() > 2) {
                    decorationOffsets.put(key(instruction.word(0), instruction.word(1)), start + 3);
                }
            }
            case Op.MEMBER_DECORATE -> memberDecorations
                    .computeIfAbsent(key(instruction.word(0), instruction.word(1)),
                            key -> new HashMap<>())
                    .put(instruction.word(2), instruction.tail(3));
            case Op.VARIABLE -> {
                globals.put(instruction.word(1), instruction);
                resultTypes.put(instruction.word(1), instruction.word(0));
            }
            case Op.CONSTANT_TRUE, Op.CONSTANT_FALSE, Op.CONSTANT, Op.CONSTANT_COMPOSITE,
                 Op.CONSTANT_NULL, Op.SPEC_CONSTANT_TRUE, Op.SPEC_CONSTANT_FALSE,
                 Op.SPEC_CONSTANT, Op.SPEC_CONSTANT_COMPOSITE, Op.SPEC_CONSTANT_OP, Op.UNDEF -> {
                constants.put(instruction.word(1), instruction);
                resultTypes.put(instruction.word(1), instruction.word(0));
            }
            default -> {
                if (op >= Op.TYPE_VOID && op <= Op.TYPE_FUNCTION || op == Op.TYPE_FORWARD) {
                    if (op != Op.TYPE_FORWARD) {
                        types.put(instruction.word(0), new Type(op, instruction.words));
                    }
                }
            }
        }
    }

    static long key(int id, int member) {
        return ((long) id << 32) | member;
    }

    int[] decoration(int id, int decoration) {
        Map<Integer, int[]> all = decorations.get(id);
        return all == null ? null : all.get(decoration);
    }

    boolean decorated(int id, int decoration) {
        return decoration(id, decoration) != null;
    }

    int[] memberDecoration(int id, int member, int decoration) {
        Map<Integer, int[]> all = memberDecorations.get(key(id, member));
        return all == null ? null : all.get(decoration);
    }

    Type type(int id) {
        Type type = types.get(id);
        if (type == null) {
            throw new ShaderException("spir-v id " + id + " is not a type");
        }
        return type;
    }

    Type typeOf(int id) {
        Integer type = resultTypes.get(id);
        return type == null ? null : types.get(type);
    }

    public List<EntryPoint> entryPoints() {
        return entryPoints;
    }

    // ---- parts

    static final class Instruction {
        final int opcode;
        final int[] words;

        Instruction(int opcode, int[] words) {
            this.opcode = opcode;
            this.words = words;
        }

        int word(int index) {
            return words[index];
        }

        int count() {
            return words.length;
        }

        int[] tail(int from) {
            return java.util.Arrays.copyOfRange(words, Math.min(from, words.length), words.length);
        }

        String string(int from) {
            StringBuilder text = new StringBuilder();
            for (int at = from; at < words.length; at++) {
                for (int shift = 0; shift < 32; shift += 8) {
                    int character = (words[at] >>> shift) & 0xFF;
                    if (character == 0) {
                        return text.toString();
                    }
                    text.append((char) character);
                }
            }
            return text.toString();
        }

        // the first word after a string that starts at the given word
        int afterString(int from) {
            int at = from;
            while (at < words.length && (words[at] & 0xFF000000) != 0
                    && (words[at] & 0xFF0000) != 0 && (words[at] & 0xFF00) != 0
                    && (words[at] & 0xFF) != 0) {
                at++;
            }
            return at + 1;
        }
    }

    static final class Type {
        final int opcode;
        final int[] words;

        Type(int opcode, int[] words) {
            this.opcode = opcode;
            this.words = words;
        }

        int word(int index) {
            return words[index];
        }

        boolean is(int op) {
            return opcode == op;
        }
    }

    static final class Block {
        final int label;
        final List<Instruction> body = new ArrayList<>();
        final List<Instruction> phis = new ArrayList<>();
        Instruction merge;
        Instruction terminator;

        Block(int label) {
            this.label = label;
        }
    }

    static final class Function {
        final int id;
        final int resultType;
        final List<Instruction> parameters = new ArrayList<>();
        final Map<Integer, Block> blocks = new LinkedHashMap<>();
        int entry;

        Function(int id, int resultType) {
            this.id = id;
            this.resultType = resultType;
        }
    }

    public static final class EntryPoint {
        final int model;
        final int function;
        final String name;
        final int[] interfaces;
        final Map<Integer, int[]> modes = new HashMap<>();

        EntryPoint(int model, int function, String name, int[] interfaces) {
            this.model = model;
            this.function = function;
            this.name = name;
            this.interfaces = interfaces;
        }

        public String name() {
            return name;
        }

        public int model() {
            return model;
        }
    }
}
