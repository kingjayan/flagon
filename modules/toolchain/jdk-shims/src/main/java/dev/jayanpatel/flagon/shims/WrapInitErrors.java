package dev.jayanpatel.flagon.shims;

import org.teavm.model.BasicBlock;
import org.teavm.model.ClassHolder;
import org.teavm.model.ClassHolderTransformer;
import org.teavm.model.ClassHolderTransformerContext;
import org.teavm.model.MethodDescriptor;
import org.teavm.model.MethodHolder;
import org.teavm.model.MethodReference;
import org.teavm.model.Program;
import org.teavm.model.TryCatchBlock;
import org.teavm.model.ValueType;
import org.teavm.model.Variable;
import org.teavm.model.instructions.InvocationType;
import org.teavm.model.instructions.InvokeInstruction;
import org.teavm.model.instructions.RaiseInstruction;
import org.teavm.vm.spi.TeaVMHost;
import org.teavm.vm.spi.TeaVMPlugin;

// a static initializer's exception leaves as ExceptionInInitializerError, like on the jvm
public final class WrapInitErrors implements TeaVMPlugin, ClassHolderTransformer {

    private static final String INIT = "dev.jayanpatel.flagon.classlib.ClassInit";
    private static final MethodDescriptor CLINIT = new MethodDescriptor("<clinit>", ValueType.VOID);
    private static final MethodReference FAILED = new MethodReference(INIT, "failed",
            ValueType.parse(Throwable.class), ValueType.parse(Error.class));

    private static final String[] NOT_OURS =
            {"java.", "javax.", "jdk.", "sun.", "org.teavm.", INIT};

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
        // bundles without jdk-classlib, like wasi, keep raw errors
        if (init != null && init.getProgram() != null
                && context.getHierarchy().getClassSource().get(INIT) != null) {
            wrap(init.getProgram());
        }
    }

    private static void wrap(Program program) {
        int blocks = program.basicBlockCount();
        BasicBlock handler = program.createBasicBlock();
        Variable thrown = program.createVariable();
        handler.setExceptionVariable(thrown);

        Variable error = program.createVariable();
        InvokeInstruction failed = new InvokeInstruction();
        failed.setType(InvocationType.SPECIAL);
        failed.setMethod(FAILED);
        failed.setArguments(thrown);
        failed.setReceiver(error);
        handler.add(failed);

        RaiseInstruction raise = new RaiseInstruction();
        raise.setException(error);
        handler.add(raise);

        for (int at = 0; at < blocks; at++) {
            BasicBlock block = program.basicBlockAt(at);
            if (block != null) {
                TryCatchBlock everything = new TryCatchBlock();
                everything.setHandler(handler);
                block.getTryCatchBlocks().add(everything);
            }
        }
    }
}
