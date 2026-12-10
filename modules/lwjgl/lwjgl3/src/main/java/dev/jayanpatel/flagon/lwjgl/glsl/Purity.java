package dev.jayanpatel.flagon.lwjgl.glsl;

import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Assign;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Binary;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Call;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Expr;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Field;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Index;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Length;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Literal;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Name;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Sequence;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Ternary;
import dev.jayanpatel.flagon.lwjgl.glsl.Ast.Unary;

// whether evaluating an expression early, or not at all, changes nothing
final class Purity {
    private Purity() {
    }

    static boolean pure(Expr expr) {
        return switch (expr) {
            case Literal literal -> true;
            case Name name -> true;
            case Assign assign -> false;
            case Unary unary -> !unary.at().text().equals("++") && !unary.at().text().equals("--")
                    && pure(unary.operand());
            case Binary binary -> pure(binary.left()) && pure(binary.right());
            case Ternary ternary -> pure(ternary.condition()) && pure(ternary.whenTrue())
                    && pure(ternary.whenFalse());
            case Sequence sequence -> sequence.parts().stream().allMatch(Purity::pure);
            case Index index -> pure(index.base()) && pure(index.index());
            case Field field -> pure(field.base());
            case Length length -> pure(length.base());
            case Call call -> (call.type() != null || Builtins.isPure(call.at().text()))
                    && call.arguments().stream().allMatch(Purity::pure);
        };
    }
}
