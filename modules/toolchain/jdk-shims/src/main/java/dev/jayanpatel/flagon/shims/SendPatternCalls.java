package dev.jayanpatel.flagon.shims;

import org.teavm.model.ClassHolder;
import org.teavm.model.ClassHolderTransformer;
import org.teavm.model.ClassHolderTransformerContext;
import org.teavm.vm.spi.TeaVMHost;
import org.teavm.vm.spi.TeaVMPlugin;

import java.util.Map;

public final class SendPatternCalls implements TeaVMPlugin, ClassHolderTransformer {

    private static final String SUBJECT = "java.util.regex.Pattern";
    private static final String PATTERNS = "dev.jayanpatel.flagon.platform.Patterns";

    private static final Map<String, String> SENT = Map.of(
            "asPredicate", "asPredicate",
            "asMatchPredicate", "asMatchPredicate");

    private static final String[] NOT_OURS = {"org.teavm.", PATTERNS};

    @Override
    public void install(TeaVMHost host) {
        host.add(this);
    }

    @Override
    public void transformClass(ClassHolder type, ClassHolderTransformerContext context) {
        Reroute.apply(type, SUBJECT, PATTERNS, SENT, NOT_OURS);
    }
}
