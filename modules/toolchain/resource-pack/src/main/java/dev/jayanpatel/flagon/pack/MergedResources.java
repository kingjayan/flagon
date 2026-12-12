package dev.jayanpatel.flagon.pack;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

// files that several jars ship under one name and a loader reads all of, merged as shading does
final class MergedResources {
    private MergedResources() {
    }

    static final String PLUGINS = "META-INF/org/apache/logging/log4j/core/config/plugins/"
            + "Log4j2Plugins.dat";

    private static final String SERVICES = "META-INF/services/";

    private record Plugin(String className, String name, boolean printable, boolean defer) {
    }

    static Map<String, byte[]> of(List<Path> jars) throws IOException {
        Map<String, List<byte[]>> copies = new LinkedHashMap<>();
        for (Path jar : jars) {
            if (!jar.toString().endsWith(".jar")) {
                continue;
            }
            try (ZipFile open = new ZipFile(jar.toFile())) {
                for (ZipEntry entry : open.stream().toList()) {
                    String name = entry.getName();
                    if (!entry.isDirectory() && (name.equals(PLUGINS) || name.startsWith(SERVICES)
                            && name.indexOf('/', SERVICES.length()) < 0)) {
                        try (var in = open.getInputStream(entry)) {
                            copies.computeIfAbsent(name, unused -> new ArrayList<>())
                                    .add(in.readAllBytes());
                        }
                    }
                }
            }
        }
        Map<String, byte[]> merged = new LinkedHashMap<>();
        for (Map.Entry<String, List<byte[]>> copy : copies.entrySet()) {
            if (copy.getValue().size() > 1) {
                merged.put(copy.getKey(), copy.getKey().equals(PLUGINS)
                        ? plugins(copy.getValue()) : lines(copy.getValue()));
            }
        }
        return merged;
    }

    private static byte[] lines(List<byte[]> lists) {
        ByteArrayOutputStream joined = new ByteArrayOutputStream();
        for (byte[] list : lists) {
            joined.writeBytes(list);
            if (list.length > 0 && list[list.length - 1] != '\n') {
                joined.write('\n');
            }
        }
        return joined.toByteArray();
    }

    // log4j's PluginCache format; the first jar wins a key, as in loadCacheFiles
    private static byte[] plugins(List<byte[]> caches) throws IOException {
        Map<String, Map<String, Plugin>> categories = new LinkedHashMap<>();
        for (byte[] cache : caches) {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(cache));
            for (int category = in.readInt(); category > 0; category--) {
                Map<String, Plugin> plugins = categories.computeIfAbsent(in.readUTF(),
                        unused -> new LinkedHashMap<>());
                for (int entry = in.readInt(); entry > 0; entry--) {
                    String key = in.readUTF();
                    plugins.putIfAbsent(key, new Plugin(in.readUTF(), in.readUTF(),
                            in.readBoolean(), in.readBoolean()));
                }
            }
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        out.writeInt(categories.size());
        for (Map.Entry<String, Map<String, Plugin>> category : categories.entrySet()) {
            out.writeUTF(category.getKey());
            out.writeInt(category.getValue().size());
            for (Map.Entry<String, Plugin> entry : category.getValue().entrySet()) {
                Plugin plugin = entry.getValue();
                out.writeUTF(entry.getKey());
                out.writeUTF(plugin.className());
                out.writeUTF(plugin.name());
                out.writeBoolean(plugin.printable());
                out.writeBoolean(plugin.defer());
            }
        }
        out.flush();
        return bytes.toByteArray();
    }
}
