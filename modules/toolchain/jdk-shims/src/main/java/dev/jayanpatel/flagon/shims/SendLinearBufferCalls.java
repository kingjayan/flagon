package dev.jayanpatel.flagon.shims;

import org.teavm.model.ClassHolder;
import org.teavm.model.ClassHolderTransformer;
import org.teavm.model.ClassHolderTransformerContext;
import org.teavm.vm.spi.TeaVMHost;
import org.teavm.vm.spi.TeaVMPlugin;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

// teavm matches classlib buffer types only in classes it loads by their java.* name
public final class SendLinearBufferCalls implements TeaVMPlugin, ClassHolderTransformer {

    private static final String SUBJECT = "org.teavm.classlib.java.nio.TLinearBuffers";
    private static final String BUFFERS = "java.nio.LinearBuffers";

    private static final Map<String, String> SENT = List.of("address", "view", "release", "copy",
            "fill", "getByte", "getShort", "getInt", "getLong", "getFloat", "getDouble", "putByte",
            "putShort", "putInt", "putLong", "putFloat", "putDouble").stream()
            .collect(Collectors.toMap(Function.identity(), Function.identity()));

    private static final String[] NOT_OURS = {};

    @Override
    public void install(TeaVMHost host) {
        host.add(this);
    }

    @Override
    public void transformClass(ClassHolder type, ClassHolderTransformerContext context) {
        Reroute.apply(type, SUBJECT, BUFFERS, SENT, NOT_OURS);
    }
}
