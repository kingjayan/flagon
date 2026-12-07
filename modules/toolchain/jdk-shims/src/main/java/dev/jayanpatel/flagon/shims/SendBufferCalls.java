package dev.jayanpatel.flagon.shims;

import org.teavm.model.ClassHolder;
import org.teavm.model.ClassHolderTransformer;
import org.teavm.model.ClassHolderTransformerContext;
import org.teavm.vm.spi.TeaVMHost;
import org.teavm.vm.spi.TeaVMPlugin;

import java.util.Map;

public final class SendBufferCalls implements TeaVMPlugin, ClassHolderTransformer {

    private static final String SUBJECT = "java.nio.ByteBuffer";
    private static final String BUFFERS = "dev.jayanpatel.flagon.platform.Buffers";

    private static final Map<String, String> SENT = Map.of("slice:2", "slice");

    private static final String[] NOT_OURS = {"org.teavm.", BUFFERS};

    @Override
    public void install(TeaVMHost host) {
        host.add(this);
    }

    @Override
    public void transformClass(ClassHolder type, ClassHolderTransformerContext context) {
        Reroute.apply(type, SUBJECT, BUFFERS, SENT, NOT_OURS);
    }
}
