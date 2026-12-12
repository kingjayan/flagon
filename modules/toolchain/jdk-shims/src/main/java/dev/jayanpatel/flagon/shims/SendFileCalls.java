package dev.jayanpatel.flagon.shims;

import org.teavm.model.ClassHolder;
import org.teavm.model.ClassHolderTransformer;
import org.teavm.model.ClassHolderTransformerContext;
import org.teavm.vm.spi.TeaVMHost;
import org.teavm.vm.spi.TeaVMPlugin;

import java.util.Map;

public final class SendFileCalls implements TeaVMPlugin, ClassHolderTransformer {

    private static final String INPUT = "java.io.FileInputStream";
    private static final String OUTPUT = "java.io.FileOutputStream";
    private static final String RANDOM = "java.io.RandomAccessFile";
    private static final String PATHS = "java.nio.file.Files";
    private static final String FILES = "dev.jayanpatel.flagon.platform.Files";

    private static final Map<String, String> SENT = Map.of("getChannel", "getChannel");
    private static final Map<String, String> CHANNELS = Map.of("newByteChannel", "newByteChannel");

    private static final String[] NOT_OURS = {"org.teavm.", FILES};

    @Override
    public void install(TeaVMHost host) {
        host.add(this);
    }

    @Override
    public void transformClass(ClassHolder type, ClassHolderTransformerContext context) {
        Reroute.apply(type, INPUT, FILES, SENT, NOT_OURS);
        Reroute.apply(type, OUTPUT, FILES, SENT, NOT_OURS);
        Reroute.apply(type, RANDOM, FILES, SENT, NOT_OURS);
        Reroute.apply(type, PATHS, FILES, CHANNELS, NOT_OURS);
    }
}
