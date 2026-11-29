package dev.jayanpatel.flagon.shims;

import org.teavm.model.ClassHolder;
import org.teavm.model.ClassHolderTransformer;
import org.teavm.model.ClassHolderTransformerContext;
import org.teavm.vm.spi.TeaVMHost;
import org.teavm.vm.spi.TeaVMPlugin;

import java.util.Map;

public final class SendStreamCalls implements TeaVMPlugin, ClassHolderTransformer {

    private static final String SUBJECT = "java.io.ByteArrayOutputStream";
    private static final String STREAMS = "dev.jayanpatel.flagon.platform.Streams";

    private static final Map<String, String> SENT = Map.of("writeBytes", "writeBytes");

    private static final String[] NOT_OURS = {"org.teavm.", STREAMS};

    @Override
    public void install(TeaVMHost host) {
        host.add(this);
    }

    @Override
    public void transformClass(ClassHolder type, ClassHolderTransformerContext context) {
        Reroute.apply(type, SUBJECT, STREAMS, SENT, NOT_OURS);
    }
}
