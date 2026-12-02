package dev.jayanpatel.flagon.platform.webgpu;

import org.teavm.model.ClassHolder;
import org.teavm.model.ClassHolderTransformer;
import org.teavm.model.ClassHolderTransformerContext;
import org.teavm.model.MethodHolder;
import org.teavm.model.emit.ProgramEmitter;
import org.teavm.vm.spi.TeaVMHost;
import org.teavm.vm.spi.TeaVMPlugin;

// links the backend into a bundle built with flagon.webgpu=true
public final class WebGpuPlugin implements TeaVMPlugin, ClassHolderTransformer {
    static final String PROPERTY = "flagon.webgpu";
    private static final String HOOK =
            "dev.jayanpatel.flagon.platform.browser.graphics.GpuBackends";

    @Override
    public void install(TeaVMHost host) {
        if ("true".equals(host.getProperties().getProperty(PROPERTY))) {
            host.add(this);
        }
    }

    @Override
    public void transformClass(ClassHolder type, ClassHolderTransformerContext context) {
        if (!HOOK.equals(type.getName())) {
            return;
        }
        for (MethodHolder method : type.getMethods()) {
            if (method.getName().equals("webgpu")) {
                ProgramEmitter emitter = ProgramEmitter.create(method, context.getHierarchy());
                emitter.construct(WebGpuBackend.class).returnValue();
            }
        }
    }
}
