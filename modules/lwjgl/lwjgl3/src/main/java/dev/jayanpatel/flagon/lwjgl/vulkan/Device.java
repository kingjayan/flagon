package dev.jayanpatel.flagon.lwjgl.vulkan;

import static dev.jayanpatel.flagon.lwjgl.vulkan.Resources.map;

import dev.jayanpatel.flagon.lwjgl.vulkan.Resources.Allocation;
import dev.jayanpatel.flagon.platform.graphics.WebGpu;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class Device {
    static final int SLOT = 256;

    final WebGpu gpu;
    final Queue queue;
    final Helpers helpers;
    final List<Allocation> hostMemory = new ArrayList<>();
    private final Map<String, Object> groupLayouts = new HashMap<>();
    private final Map<String, Object> modules = new HashMap<>();
    private final Map<String, Object> emptyGroups = new HashMap<>();
    private Object ring;
    private long ringSize;
    private final Map<String, Object> ringGroups = new HashMap<>();

    Device(WebGpu gpu) {
        this.gpu = gpu;
        queue = new Queue(this);
        helpers = new Helpers(this);
    }

    Object groupLayout(String key, List<Object> entries) {
        return groupLayouts.computeIfAbsent(key, ignored -> gpu.create("BindGroupLayout",
                map("entries", entries)));
    }

    Object module(String code) {
        return modules.computeIfAbsent(code, ignored -> gpu.create("ShaderModule",
                map("code", code)));
    }

    Object emptyGroup(String key, Object layout) {
        return emptyGroups.computeIfAbsent(key, ignored -> gpu.create("BindGroup",
                map("layout", layout, "entries", List.of())));
    }

    // the uniform ring push constants and helper parameters live in, at least this big
    Object ring(long size) {
        if (ring == null || ringSize < size) {
            if (ring != null) {
                Object old = ring;
                gpu.whenDone(() -> gpu.destroy(old));
            }
            ringSize = Math.max(size, ringSize * 2);
            ring = gpu.create("Buffer", map("size", ringSize, "usage", 0x40 | 0x8));
            ringGroups.clear();
        }
        return ring;
    }

    // a bind group holding a ring slot, read with a dynamic offset
    Object ringGroup(String key, Object layout) {
        return ringGroups.computeIfAbsent(key, ignored -> gpu.create("BindGroup",
                map("layout", layout, "entries", List.of(map("binding", 0, "resource",
                        map("buffer", ring, "offset", 0, "size", SLOT))))));
    }
}
