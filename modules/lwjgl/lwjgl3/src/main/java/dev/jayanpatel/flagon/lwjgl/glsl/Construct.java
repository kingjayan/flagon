package dev.jayanpatel.flagon.lwjgl.glsl;

import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Scalar;
import dev.jayanpatel.flagon.lwjgl.glsl.Builder.Layout;
import dev.jayanpatel.flagon.lwjgl.glsl.Generator.Value;
import dev.jayanpatel.flagon.lwjgl.glsl.Type.Array;
import dev.jayanpatel.flagon.lwjgl.glsl.Type.Basic;
import dev.jayanpatel.flagon.lwjgl.glsl.Type.Matrix;
import dev.jayanpatel.flagon.lwjgl.glsl.Type.Opaque;
import dev.jayanpatel.flagon.lwjgl.glsl.Type.Struct;
import dev.jayanpatel.flagon.lwjgl.glsl.Type.Usage;
import dev.jayanpatel.flagon.lwjgl.glsl.Type.Vector;
import dev.jayanpatel.flagon.lwjgl.spirv.Op;
import java.util.ArrayList;
import java.util.List;

// constructors: float(x), vec4(...), mat3(...), float[2](...), S(...)
final class Construct {
    record Composite(Value[] parts) {
    }

    private Construct() {
    }

    static Value build(Generator g, Type type, List<Value> arguments, Token at) {
        if (arguments.isEmpty()) {
            throw new GlslException(at, "'" + Type.name(type) + "' : constructor needs arguments");
        }
        if (type instanceof Opaque combined && combined.usage() == Usage.COMBINED) {
            return combined(g, combined, arguments, at);
        }
        for (Value argument : arguments) {
            if (Type.opaque(argument.type()) || argument.type() == Type.VOID) {
                throw new GlslException(at, "'" + Type.name(type) + "' : cannot construct from "
                        + Type.name(argument.type()));
            }
        }
        return switch (type) {
            case Basic basic -> scalar(g, basic, arguments, at);
            case Vector vector -> vector(g, vector, arguments, at);
            case Matrix matrix -> matrix(g, matrix, arguments, at);
            case Array array -> aggregate(g, type, arguments, array.length(), at);
            case Struct struct -> aggregate(g, type, arguments, struct.members.size(), at);
            default -> throw new GlslException(at, "'" + Type.name(type) + "' : cannot construct");
        };
    }

    // a texture and a sampler, combined over the texture's image as glslang does
    private static Value combined(Generator g, Opaque type, List<Value> arguments, Token at) {
        if (arguments.size() != 2
                || !(arguments.get(0).type() instanceof Opaque texture)
                || texture.usage() != Usage.TEXTURE
                || !(arguments.get(1).type() instanceof Opaque sampler)
                || sampler.usage() != Usage.SAMPLER || texture.dim() != type.dim()
                || texture.arrayed() != type.arrayed()
                || texture.multisampled() != type.multisampled()
                || texture.sampled() != type.sampled()) {
            throw new GlslException(at, "'" + Type.name(type) + "' : sampler-constructor "
                    + "requires two arguments: a texture and a sampler of the same kind");
        }
        Opaque over = new Opaque(Type.name(type), texture.sampled(), texture.dim(),
                texture.arrayed(), texture.depth(), texture.multisampled(), Usage.COMBINED);
        int id = g.emitRaw(Op.SAMPLED_IMAGE, g.spv.type(over, Layout.NONE),
                arguments.get(0).id(), arguments.get(1).id());
        return new Value(type, id, null);
    }

    private static Value scalar(Generator g, Basic type, List<Value> arguments, Token at) {
        if (arguments.size() != 1 || Type.scalar(arguments.getFirst().type()) == null) {
            throw new GlslException(at, "'" + Type.name(type) + "' : constructor takes one value");
        }
        Value argument = arguments.getFirst();
        Value first = argument.type() instanceof Basic ? argument : component(g, argument, 0);
        return g.convertScalar(first, type.scalar());
    }

    // component i of a scalar, vector or matrix, in column-major order
    static Value component(Generator g, Value value, int index) {
        Type scalar = Type.of(Type.scalar(value.type()), 1);
        if (value.type() instanceof Basic) {
            return value;
        }
        if (value.constant() != null) {
            return g.constant(scalar, Fold.pick(value.constant(), new int[] {index}));
        }
        if (value.type() instanceof Matrix matrix) {
            return g.op(Op.COMPOSITE_EXTRACT, scalar, value.id(), index / matrix.rows(),
                    index % matrix.rows());
        }
        return g.op(Op.COMPOSITE_EXTRACT, scalar, value.id(), index);
    }

    private static List<Value> converted(Generator g, List<Value> arguments, Scalar scalar,
            Token at) {
        List<Value> out = new ArrayList<>();
        for (Value argument : arguments) {
            if (Type.scalar(argument.type()) == null) {
                throw new GlslException(at, "cannot construct from " + Type.name(argument.type()));
            }
            out.add(g.convertScalar(argument, scalar));
        }
        return out;
    }

    private static Value vector(Generator g, Vector type, List<Value> arguments, Token at) {
        List<Value> parts = converted(g, arguments, type.scalar(), at);
        if (parts.size() == 1 && parts.getFirst().type() instanceof Basic) {
            return g.splat(parts.getFirst(), type);
        }
        return gather(g, type, parts, type.size(), at);
    }

    // takes components from the parts in order until the target is full
    private static Value gather(Generator g, Type type, List<Value> parts, int needed, Token at) {
        int available = 0;
        for (int i = 0; i < parts.size(); i++) {
            if (available >= needed) {
                throw new GlslException(at, "'" + Type.name(type)
                        + "' : too many arguments");
            }
            available += Type.count(parts.get(i).type());
        }
        if (available < needed) {
            throw new GlslException(at, "'" + Type.name(type)
                    + "' : not enough data provided for construction");
        }
        boolean folded = parts.stream().allMatch(part -> part.constant() != null);
        if (folded) {
            Object[] components = new Object[parts.size()];
            for (int i = 0; i < components.length; i++) {
                components[i] = parts.get(i).constant();
            }
            Object all = Fold.concat(components, Type.scalar(type));
            int[] first = new int[needed];
            for (int i = 0; i < needed; i++) {
                first[i] = i;
            }
            return g.constant(type, Fold.pick(all, first));
        }
        List<Integer> ids = new ArrayList<>();
        int filled = 0;
        for (Value part : parts) {
            int count = Type.count(part.type());
            if (filled + count <= needed && !(part.type() instanceof Matrix)) {
                ids.add(part.id());
                filled += count;
                continue;
            }
            for (int i = 0; i < count && filled < needed; i++, filled++) {
                ids.add(component(g, part, i).id());
            }
        }
        return g.op(Op.COMPOSITE_CONSTRUCT, type,
                ids.stream().mapToInt(Integer::intValue).toArray());
    }

    private static Value matrix(Generator g, Matrix type, List<Value> arguments, Token at) {
        List<Value> parts = converted(g, arguments, type.scalar(), at);
        Value only = parts.size() == 1 ? parts.getFirst() : null;
        if (only != null && only.type() instanceof Basic) {
            return fill(g, type, (column, row) -> column == row ? only
                    : g.floatConstant(Type.of(type.scalar(), 1), 0));
        }
        if (only != null && only.type() instanceof Matrix source) {
            return fill(g, type, (column, row) -> column < source.columns() && row < source.rows()
                    ? component(g, only, column * source.rows() + row)
                    : g.floatConstant(Type.of(type.scalar(), 1), column == row ? 1 : 0));
        }
        List<Value> columns = new ArrayList<>();
        List<Value> pending = new ArrayList<>();
        int pendingCount = 0;
        int total = 0;
        for (Value part : parts) {
            total += Type.count(part.type());
        }
        if (total < type.columns() * type.rows()) {
            throw new GlslException(at, "'" + Type.name(type)
                    + "' : not enough data provided for construction");
        }
        for (Value part : parts) {
            if (columns.size() == type.columns()) {
                throw new GlslException(at, "'" + Type.name(type) + "' : too many arguments");
            }
            if (pendingCount == 0 && part.type().equals(type.column())) {
                columns.add(part);
                continue;
            }
            for (int i = 0; i < Type.count(part.type()) && columns.size() < type.columns(); i++) {
                pending.add(component(g, part, i));
                if (++pendingCount == type.rows()) {
                    columns.add(gather(g, type.column(), pending, type.rows(), at));
                    pending.clear();
                    pendingCount = 0;
                }
            }
        }
        return columnsToMatrix(g, type, columns);
    }

    private interface Entry {
        Value at(int column, int row);
    }

    private static Value fill(Generator g, Matrix type, Entry entry) {
        List<Value> columns = new ArrayList<>();
        for (int c = 0; c < type.columns(); c++) {
            List<Value> rows = new ArrayList<>();
            for (int r = 0; r < type.rows(); r++) {
                rows.add(entry.at(c, r));
            }
            columns.add(gather(g, type.column(), rows, type.rows(), null));
        }
        return columnsToMatrix(g, type, columns);
    }

    private static Value columnsToMatrix(Generator g, Matrix type, List<Value> columns) {
        if (columns.stream().allMatch(column -> column.constant() != null)) {
            Object[] components = new Object[columns.size()];
            for (int i = 0; i < components.length; i++) {
                components[i] = columns.get(i).constant();
            }
            return g.constant(type, Fold.concat(components, type.scalar()));
        }
        return g.op(Op.COMPOSITE_CONSTRUCT, type,
                columns.stream().mapToInt(Value::id).toArray());
    }

    private static Value aggregate(Generator g, Type type, List<Value> arguments, int count,
            Token at) {
        if (arguments.size() != count) {
            throw new GlslException(at, "'" + Type.name(type) + "' : wrong number of arguments");
        }
        Value[] parts = new Value[count];
        for (int i = 0; i < count; i++) {
            Type element = type instanceof Array array ? array.element()
                    : ((Struct) type).members.get(i).type();
            parts[i] = g.convert(arguments.get(i), element, at);
        }
        int[] ids = new int[count];
        boolean constant = true;
        for (int i = 0; i < count; i++) {
            ids[i] = parts[i].id();
            constant &= parts[i].constant() != null;
        }
        if (constant) {
            return new Value(type, g.spv.composite(g.type(type), ids), new Composite(parts));
        }
        return g.op(Op.COMPOSITE_CONSTRUCT, type, ids);
    }
}
