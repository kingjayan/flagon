package dev.jayanpatel.flagon.lwjgl.glsl;

import dev.jayanpatel.flagon.lwjgl.glsl.Generator.Value;
import dev.jayanpatel.flagon.lwjgl.glsl.Type.Basic;
import dev.jayanpatel.flagon.lwjgl.glsl.Type.Matrix;
import dev.jayanpatel.flagon.lwjgl.glsl.Type.Vector;
import dev.jayanpatel.flagon.lwjgl.spirv.Op;

// operators with a matrix operand
final class Linear {
    private Linear() {
    }

    static Value multiply(Generator g, Value left, Value right, Token at) {
        Type a = left.type();
        Type b = right.type();
        if (!Type.floating(a) || !Type.floating(b)) {
            throw mismatch(at, a, b);
        }
        if (a instanceof Matrix m && b instanceof Matrix n) {
            if (m.columns() != n.rows()) {
                throw mismatch(at, a, b);
            }
            return g.op(Op.MATRIX_TIMES_MATRIX, new Matrix(m.scalar(), n.columns(), m.rows()),
                    left.id(), right.id());
        }
        if (a instanceof Matrix m && b instanceof Vector v) {
            if (m.columns() != v.size()) {
                throw mismatch(at, a, b);
            }
            return g.op(Op.MATRIX_TIMES_VECTOR, m.column(), left.id(), right.id());
        }
        if (a instanceof Vector v && b instanceof Matrix m) {
            if (m.rows() != v.size()) {
                throw mismatch(at, a, b);
            }
            return g.op(Op.VECTOR_TIMES_MATRIX, new Vector(m.scalar(), m.columns()), left.id(),
                    right.id());
        }
        if (a instanceof Matrix m && b instanceof Basic) {
            return g.op(Op.MATRIX_TIMES_SCALAR, m, left.id(), right.id());
        }
        if (a instanceof Basic && b instanceof Matrix m) {
            return g.op(Op.MATRIX_TIMES_SCALAR, m, right.id(), left.id());
        }
        throw mismatch(at, a, b);
    }

    // + - / between matrices of one shape, or a matrix and a scalar
    static Value componentWise(Generator g, String op, Value left, Value right, Token at) {
        Type a = left.type();
        Type b = right.type();
        Matrix matrix = a instanceof Matrix m ? m : (Matrix) b;
        if (!Type.floating(a) || !Type.floating(b) || op.equals("%")
                || !(a.equals(b) || a instanceof Basic || b instanceof Basic)) {
            throw mismatch(at, a, b);
        }
        int[] columns = new int[matrix.columns()];
        for (int c = 0; c < columns.length; c++) {
            Value x = column(g, left, matrix, c);
            Value y = column(g, right, matrix, c);
            columns[c] = g.arithmetic(op, x, y, at).id();
        }
        return g.op(Op.COMPOSITE_CONSTRUCT, matrix, columns);
    }

    private static Value column(Generator g, Value value, Matrix matrix, int index) {
        if (value.type() instanceof Matrix) {
            return g.op(Op.COMPOSITE_EXTRACT, matrix.column(), value.id(), index);
        }
        return g.splat(value, matrix.column());
    }

    private static GlslException mismatch(Token at, Type a, Type b) {
        return new GlslException(at, "'" + at.text() + "' : wrong operand types: no operation '"
                + at.text() + "' exists that takes a left-hand operand of type '" + Type.name(a)
                + "' and a right operand of type '" + Type.name(b) + "'");
    }
}
