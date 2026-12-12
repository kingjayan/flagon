package dev.jayanpatel.flagon.pack;

import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public final class WriteResourcePack {
    static final byte[] MAGIC = "FLGNPK04".getBytes(StandardCharsets.US_ASCII);

    static final int INSIDE = 0;
    static final int APART = 1;
    static final int SHIPPED = 2;

    private static final int BUFFER = 1 << 16;
    private static final String DEPS = "deps";

    record Item(Path source, String entry, boolean shipped) {
    }

    record Options(Integer vorbisQuality, int apartFrom, List<Pattern> apart,
                   List<Pattern> inside, Path cache) {
        static Options parse(String[] args) {
            Integer quality = null;
            int apartFrom = 0;
            List<Pattern> apart = new ArrayList<>();
            List<Pattern> inside = new ArrayList<>();
            Path cache = null;
            for (String arg : args) {
                String value = arg.substring(arg.indexOf('=') + 1);
                if (arg.startsWith("--vorbis-quality=")) {
                    quality = Integer.valueOf(value);
                } else if (arg.startsWith("--apart-from=")) {
                    apartFrom = Integer.parseInt(value);
                } else if (arg.startsWith("--apart=")) {
                    for (String glob : value.split(",")) {
                        String trimmed = glob.trim();
                        if (trimmed.startsWith("!")) {
                            inside.add(glob(trimmed.substring(1)));
                        } else if (!trimmed.isEmpty()) {
                            apart.add(glob(trimmed));
                        }
                    }
                } else if (!arg.startsWith("--")) {
                    cache = Path.of(arg);
                } else {
                    throw new IllegalArgumentException("unknown option " + arg);
                }
            }
            if (quality != null && cache == null) {
                throw new IllegalArgumentException("--vorbis-quality needs a cache folder");
            }
            return new Options(quality, apartFrom, List.copyOf(apart), List.copyOf(inside),
                    cache);
        }
    }

    static Pattern glob(String glob) {
        StringBuilder regex = new StringBuilder();
        for (int at = 0; at < glob.length(); at++) {
            char next = glob.charAt(at);
            if (glob.startsWith("**", at)) {
                regex.append(".*");
                at++;
            } else if (next == '*') {
                regex.append("[^/]*");
            } else if (next == '?') {
                regex.append("[^/]");
            } else {
                regex.append(Pattern.quote(String.valueOf(next)));
            }
        }
        return Pattern.compile(regex.toString());
    }

    private WriteResourcePack() {
    }

    public static void main(String[] args) throws IOException, InterruptedException {
        Path given = Path.of(args[0]);
        Path pack = Path.of(args[1]);
        Options options = Options.parse(List.of(args).subList(2, args.length)
                .toArray(String[]::new));
        Map<String, Item> files = collect(given);
        Files.createDirectories(pack.getParent());
        Map<String, byte[]> replaced = new LinkedHashMap<>(MergedResources.of(sourcesIn(given)));
        if (options.vorbisQuality() != null) {
            replaced.putAll(shrink(files, new Vorbis(Vorbis.ffmpeg(options.vorbisQuality()),
                    options.cache()), "vorbis-q" + options.vorbisQuality()));
        }
        Path apart = apartOf(pack);
        clear(apart);
        // gzipped whole; the browser inflates as it streams
        try (OutputStream out = new GZIPOutputStream(
                new BufferedOutputStream(Files.newOutputStream(pack), BUFFER), BUFFER)) {
            write(files, replaced, options, apart, out);
        }
        System.out.println(files.isEmpty()
                ? "no resources in " + given + ", so the bundle carries an empty pack"
                : "packed " + files.size() + " resources from " + given + " into " + pack);
    }

    static Path apartOf(Path pack) {
        String name = pack.getFileName().toString();
        int dot = name.lastIndexOf('.');
        return pack.resolveSibling((dot > 0 ? name.substring(0, dot) : name) + ".files");
    }

    private static void clear(Path folder) throws IOException {
        if (!Files.exists(folder)) {
            return;
        }
        try (var tree = Files.walk(folder)) {
            for (Path file : tree.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(file);
            }
        }
    }

    static Map<String, byte[]> shrink(Map<String, Item> files, Vorbis vorbis, String key)
            throws IOException, InterruptedException {
        ExecutorService pool = Executors.newFixedThreadPool(
                Runtime.getRuntime().availableProcessors());
        try {
            Map<String, Future<byte[]>> pending = new LinkedHashMap<>();
            for (Map.Entry<String, Item> file : files.entrySet()) {
                // hashed by content, like launcher assets
                Item item = file.getValue();
                if (item.entry() != null
                        && !file.getKey().toLowerCase(Locale.ROOT).endsWith(".ogg")) {
                    continue;
                }
                pending.put(file.getKey(), pool.submit(() -> {
                    byte[] original;
                    try (Jars open = new Jars()) {
                        original = open.read(item);
                    }
                    if (!Vorbis.is(original)) {
                        return null;
                    }
                    byte[] smaller = vorbis.shrink(original, key);
                    return smaller == original ? null : smaller;
                }));
            }
            Map<String, byte[]> shrunk = new LinkedHashMap<>();
            for (Map.Entry<String, Future<byte[]>> result : pending.entrySet()) {
                byte[] smaller = result.getValue().get();
                if (smaller != null) {
                    shrunk.put(result.getKey(), smaller);
                }
            }
            return shrunk;
        } catch (ExecutionException failed) {
            if (failed.getCause() instanceof IOException io) {
                throw io;
            }
            throw new IOException(failed.getCause());
        } finally {
            pool.shutdownNow();
        }
    }

    static Map<String, Item> collect(Path given) throws IOException {
        Map<String, Item> files = new LinkedHashMap<>();
        for (Path source : sourcesIn(given)) {
            if (Files.isDirectory(source)) {
                readTree(source, given, !source.equals(given), files);
            } else {
                readJar(source, files);
            }
        }
        return files;
    }

    private static List<Path> sourcesIn(Path given) throws IOException {
        if (!Files.exists(given)) {
            return List.of();
        }
        if (!Files.isDirectory(given)) {
            return List.of(given);
        }
        List<Path> jars = new ArrayList<>();
        List<Path> folders = new ArrayList<>();
        try (var listing = Files.list(given)) {
            for (Path entry : listing.sorted().toList()) {
                if (entry.toString().endsWith(".jar")) {
                    jars.add(entry);
                } else if (Files.isDirectory(entry)
                        && shipsFolder(entry.getFileName().toString())) {
                    folders.add(entry);
                }
            }
        }
        jars.addAll(jarsIn(given.resolve(DEPS)));
        if (jars.isEmpty()) {
            return List.of(given);
        }
        // loose folders after jars so jar names win
        jars.addAll(folders);
        return jars;
    }

    // deps are jars; dot folders are git's and the os's
    private static boolean shipsFolder(String name) {
        return !name.equals(DEPS) && !name.startsWith(".");
    }

    private static List<Path> jarsIn(Path folder) throws IOException {
        if (!Files.isDirectory(folder)) {
            return List.of();
        }
        try (var listing = Files.list(folder)) {
            return listing.filter(entry -> entry.toString().endsWith(".jar")).sorted().toList();
        }
    }

    private static void readJar(Path jar, Map<String, Item> files) throws IOException {
        try (ZipFile open = new ZipFile(jar.toFile())) {
            for (ZipEntry entry : open.stream().sorted(
                    (left, right) -> left.getName().compareTo(right.getName())).toList()) {
                if (entry.isDirectory() || !wanted(entry.getName())) {
                    continue;
                }
                files.putIfAbsent(entry.getName(), new Item(jar, entry.getName(), false));
            }
        }
    }

    private static void readTree(Path root, Path base, boolean shipped, Map<String, Item> files)
            throws IOException {
        try (var tree = Files.walk(root)) {
            for (Path file : tree.filter(Files::isRegularFile).sorted().toList()) {
                String name = base.relativize(file).toString().replace('\\', '/');
                if (wanted(name)) {
                    files.putIfAbsent(name, new Item(file, null, shipped));
                }
            }
        }
    }

    private static final Set<String> UNWANTED = Set.of(
            "class", "so", "dll", "dylib", "jnilib", "a", "lib", "pdb", "sha1", "md5",
            "sf", "dsa", "rsa", "ec", "swp", "swo", "bak", "orig", "html", "htm");

    static boolean wanted(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        int slash = lower.lastIndexOf('/');
        String file = lower.substring(slash + 1);
        int dot = file.lastIndexOf('.');
        String base = dot > 0 ? file.substring(0, dot) : file;
        return !UNWANTED.contains(dot >= 0 ? file.substring(dot + 1) : "")
                && !file.endsWith("~")
                && !file.equals(".ds_store")
                && !lower.equals("meta-inf/manifest.mf")
                // log4j 2.0 loads every class this lists; without it, it scans
                && !lower.equals("org/apache/logging/log4j/core/config/plugins/log4j2plugins.dat")
                && !lower.startsWith("meta-inf/flagon/")
                && !lower.startsWith("meta-inf/maven/")
                && !base.equals("license") && !base.equals("notice")
                && !base.startsWith("license-") && !base.startsWith("notice-");
    }

    static void write(Map<String, Item> files, OutputStream out) throws IOException {
        write(files, Map.of(), new Options(null, 0, List.of(), List.of(), null), null, out);
    }

    private record Packed(String name, Item item, byte[] raw, boolean apart) {
    }

    static void write(Map<String, Item> files, Map<String, byte[]> replaced, Options options,
                      Path apart, OutputStream out) throws IOException {
        Map<String, byte[]> read = new LinkedHashMap<>();
        try (Jars open = new Jars()) {
            for (Map.Entry<String, Item> file : files.entrySet()) {
                byte[] raw = replaced.get(file.getKey());
                read.put(file.getKey(), raw == null ? open.read(file.getValue()) : raw);
            }
        }
        Map<String, List<String>> indexed = assetNames(read);
        List<Packed> packed = new ArrayList<>();
        for (Map.Entry<String, Item> file : files.entrySet()) {
            byte[] raw = read.get(file.getKey());
            packed.add(new Packed(file.getKey(), file.getValue(), raw,
                    isApart(file.getKey(), raw, indexed, options)));
        }
        // gzip's window is 32 KiB, so group by kind; loose files load smallest first
        packed.sort(Comparator.comparing(Packed::apart)
                .thenComparingInt(file -> file.apart() ? file.raw().length : kindOf(file.raw()))
                .thenComparing(Packed::name));
        DataOutputStream data = new DataOutputStream(out);
        data.write(MAGIC);
        data.writeInt(packed.size());
        for (Packed file : packed) {
            byte[] label = file.name().getBytes(StandardCharsets.UTF_8);
            byte[] raw = file.raw();
            data.writeInt(label.length);
            data.write(label);
            data.writeInt(raw.length);
            int shipped = file.item().shipped() ? SHIPPED : 0;
            if (file.apart()) {
                byte[] hash = Hashes.sha256(raw);
                Files.createDirectories(apart);
                Files.write(apart.resolve(HexFormat.of().formatHex(hash)), raw);
                data.writeByte(APART | shipped);
                data.write(hash);
            } else {
                data.writeByte(INSIDE | shipped);
                data.write(raw);
            }
        }
        data.flush();
    }

    private static boolean isApart(String name, byte[] raw, Map<String, List<String>> indexed,
                                   Options options) {
        List<String> names = new ArrayList<>(List.of(name));
        names.addAll(indexed.getOrDefault(name, List.of()));
        if (matches(options.inside(), names)) {
            return false;
        }
        return options.apartFrom() > 0 && raw.length >= options.apartFrom()
                || matches(options.apart(), names);
    }

    private static boolean matches(List<Pattern> globs, List<String> names) {
        return globs.stream()
                .anyMatch(glob -> names.stream().anyMatch(one -> glob.matcher(one).matches()));
    }

    private static final Pattern INDEX = Pattern.compile("(?:.*/)?assets/indexes/[^/]+\\.json");
    private static final Pattern OBJECT =
            Pattern.compile("\"([^\"]+)\"\\s*:\\s*\\{\\s*\"hash\"\\s*:\\s*\"([0-9a-f]{40})\"");

    private static Map<String, List<String>> assetNames(Map<String, byte[]> read) {
        Map<String, List<String>> names = new LinkedHashMap<>();
        for (Map.Entry<String, byte[]> file : read.entrySet()) {
            if (!INDEX.matcher(file.getKey()).matches()) {
                continue;
            }
            String objects = file.getKey().substring(0, file.getKey().lastIndexOf("indexes/"))
                    + "objects/";
            Matcher object = OBJECT.matcher(new String(file.getValue(), StandardCharsets.UTF_8));
            while (object.find()) {
                String hash = object.group(2);
                names.computeIfAbsent(objects + hash.substring(0, 2) + "/" + hash,
                        entry -> new ArrayList<>()).add(object.group(1));
            }
        }
        return names;
    }

    private static int kindOf(byte[] raw) {
        if (startsWith(raw, "OggS")) {
            return 0;
        }
        return startsWith(raw, "\u0089PNG") ? 1 : 2;
    }

    private static boolean startsWith(byte[] raw, String magic) {
        if (raw.length < magic.length()) {
            return false;
        }
        for (int at = 0; at < magic.length(); at++) {
            if ((raw[at] & 0xff) != magic.charAt(at)) {
                return false;
            }
        }
        return true;
    }

    private static final class Jars implements AutoCloseable {
        private Path at;
        private ZipFile open;

        byte[] read(Item item) throws IOException {
            if (item.entry() == null) {
                return Files.readAllBytes(item.source());
            }
            if (!item.source().equals(at)) {
                close();
                open = new ZipFile(item.source().toFile());
                at = item.source();
            }
            try (InputStream bytes = open.getInputStream(open.getEntry(item.entry()))) {
                return bytes.readAllBytes();
            }
        }

        @Override
        public void close() throws IOException {
            if (open != null) {
                open.close();
                open = null;
                at = null;
            }
        }
    }
}
