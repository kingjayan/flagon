package dev.jayanpatel.flagon.shims;

import java.util.Arrays;
import org.teavm.model.BasicBlock;
import org.teavm.model.ClassHolder;
import org.teavm.model.ClassHolderTransformer;
import org.teavm.model.ClassHolderTransformerContext;
import org.teavm.model.Instruction;
import org.teavm.model.MethodDescriptor;
import org.teavm.model.MethodHolder;
import org.teavm.model.MethodReference;
import org.teavm.model.Program;
import org.teavm.model.TryCatchBlock;
import org.teavm.model.ValueType;
import org.teavm.model.Variable;
import org.teavm.model.instructions.ExitInstruction;
import org.teavm.model.instructions.InvocationType;
import org.teavm.model.instructions.InvokeInstruction;
import org.teavm.model.instructions.RaiseInstruction;
import org.teavm.model.util.TransitionExtractor;
import org.teavm.vm.spi.TeaVMHost;
import org.teavm.vm.spi.TeaVMPlugin;

// a thread in a static initializer keeps running, since other threads would see half-set statics
public final class HoldInitThread implements TeaVMPlugin, ClassHolderTransformer {

    private static final String THREAD = "java.lang.Thread";
    private static final MethodDescriptor CLINIT = new MethodDescriptor("<clinit>", ValueType.VOID);
    private static final MethodReference HOLD = new MethodReference(THREAD, "hold", ValueType.VOID);
    private static final MethodReference RELEASE =
            new MethodReference(THREAD, "release", ValueType.VOID);

    private static final String[] NOT_OURS = {"java.", "javax.", "jdk.", "sun.", "org.teavm."};

    @Override
    public void install(TeaVMHost host) {
        host.add(this);
    }

    @Override
    public void transformClass(ClassHolder type, ClassHolderTransformerContext context) {
        for (String prefix : NOT_OURS) {
            if (type.getName().startsWith(prefix)) {
                return;
            }
        }
        MethodHolder init = type.getMethod(CLINIT);
        if (init != null && init.getProgram() != null && !loopsToStart(init.getProgram())) {
            hold(init.getProgram());
        }
    }

    // the hold goes first in block 0, so it must run once
    private static boolean loopsToStart(Program program) {
        TransitionExtractor targets = new TransitionExtractor();
        for (int at = 0; at < program.basicBlockCount(); at++) {
            BasicBlock block = program.basicBlockAt(at);
            if (block == null || block.getLastInstruction() == null) {
                continue;
            }
            block.getLastInstruction().acceptVisitor(targets);
            if (targets.getTargets() != null
                    && Arrays.asList(targets.getTargets()).contains(program.basicBlockAt(0))) {
                return true;
            }
        }
        return false;
    }

    private static void hold(Program program) {
        int blocks = program.basicBlockCount();
        for (int at = 0; at < blocks; at++) {
            BasicBlock block = program.basicBlockAt(at);
            if (block != null && block.getLastInstruction() instanceof ExitInstruction exit) {
                exit.insertPrevious(call(RELEASE));
            }
        }

        BasicBlock handler = program.createBasicBlock();
        Variable thrown = program.createVariable();
        handler.setExceptionVariable(thrown);
        handler.add(call(RELEASE));
        RaiseInstruction raise = new RaiseInstruction();
        raise.setException(thrown);
        handler.add(raise);
        for (int at = 0; at < blocks; at++) {
            BasicBlock block = program.basicBlockAt(at);
            if (block != null) {
                TryCatchBlock everything = new TryCatchBlock();
                everything.setHandler(handler);
                block.getTryCatchBlocks().add(everything);
            }
        }

        program.basicBlockAt(0).addFirst(call(HOLD));
    }

    private static Instruction call(MethodReference method) {
        InvokeInstruction invoke = new InvokeInstruction();
        invoke.setType(InvocationType.SPECIAL);
        invoke.setMethod(method);
        return invoke;
    }
}
