package dev.jayanpatel.flagon.shims;

import org.teavm.model.ClassHolder;
import org.teavm.model.ClassReader;
import org.teavm.model.ClassReaderSource;
import org.teavm.model.ClassHolderTransformer;
import org.teavm.model.ClassHolderTransformerContext;
import org.teavm.model.MethodDescriptor;
import org.teavm.model.MethodHolder;
import org.teavm.model.ValueType;
import org.teavm.model.instructions.InitClassInstruction;
import org.teavm.vm.spi.TeaVMHost;
import org.teavm.vm.spi.TeaVMPlugin;

// a static initializer first initializes the superclass, like on the jvm
public final class InitSuperclassFirst implements TeaVMPlugin, ClassHolderTransformer {

    private static final MethodDescriptor CLINIT = new MethodDescriptor("<clinit>", ValueType.VOID);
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
        if (init == null || init.getProgram() == null) {
            return;
        }
        // the nearest one with an initializer; it starts its own superclass in turn
        ClassReaderSource classes = context.getHierarchy().getClassSource();
        for (ClassReader above = classes.get(type.getParent()); above != null;
                above = above.getParent() != null ? classes.get(above.getParent()) : null) {
            if (above.getName().equals("java.lang.Object")) {
                return;
            }
            if (above.getMethod(CLINIT) != null) {
                InitClassInstruction first = new InitClassInstruction();
                first.setClassName(above.getName());
                init.getProgram().basicBlockAt(0).addFirst(first);
                return;
            }
        }
    }
}
