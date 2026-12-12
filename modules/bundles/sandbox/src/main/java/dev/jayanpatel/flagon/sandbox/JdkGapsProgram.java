package dev.jayanpatel.flagon.sandbox;

import dev.jayanpatel.flagon.platform.ConsoleSink;
import dev.jayanpatel.flagon.platform.Platforms;
import dev.jayanpatel.flagon.runtime.Program;
import org.example.absent.MissingFilter;
import org.example.absent.MissingFromBundle;
import org.example.absent.MissingOptions;
import org.example.absent.MissingStream;
import org.example.library.Factories;
import org.example.library.LibraryReader;
import org.example.library.Named;
import org.example.library.NamedPlugin;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.lang.invoke.VarHandle;
import java.lang.management.ManagementFactory;
import java.lang.ref.PhantomReference;
import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;
import java.net.IDN;
import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.Proxy;
import java.net.URL;
import java.net.UnknownHostException;
import java.nio.channels.Selector;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.spi.FileSystemProvider;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

public final class JdkGapsProgram implements Program {
    private static final Inet6Address LOOPBACK6 = loopback6();

    @Override
    public String id() {
        return "jdkgaps";
    }

    @Override
    public String description() {
        return "asks for the jdk calls the browser classlib has none of";
    }

    @Override
    public void run(String[] arguments) throws Exception {
        ConsoleSink console = Platforms.get().console();

        console.info("jdkgaps: the java vendor is " + System.getProperty("java.vendor"));
        console.info("jdkgaps: the memory ceiling is "
                + Runtime.getRuntime().maxMemory() / (1024 * 1024) + "mb");

        try {
            Runtime.getRuntime().exec("ls");
            console.info("jdkgaps: a process started, which cannot happen");
        } catch (RuntimeException refused) {
            console.info("jdkgaps: starting a process is refused by name");
        }

        try {
            System.loadLibrary("lwjgl");
            console.info("jdkgaps: a native library loaded, which cannot happen");
        } catch (RuntimeException refused) {
            console.info("jdkgaps: loading a native library is refused by name");
        }

        console.info("jdkgaps: the superclass of a string is "
                + String.class.getGenericSuperclass());
        console.info("jdkgaps: an array list extends "
                + ArrayList.class.getGenericSuperclass());
        console.info("jdkgaps: a string is anonymous " + String.class.isAnonymousClass());

        console.info("jdkgaps: punycode writes a name as " + IDN.toASCII("münchen.de"));
        ByteArrayOutputStream written = new ByteArrayOutputStream();
        written.writeBytes(new byte[] {1, 2, 3});
        console.info("jdkgaps: writeBytes appends " + written.size() + " bytes");
        console.info("jdkgaps: rint and round give " + Math.rint(2.5) + " " + Math.rint(-0.3)
                + " " + Math.rint(3.5) + " " + Math.round(-2.5) + " "
                + Math.round(0.49999999999999994) + " " + Math.round(-2.5f));
        double zero = Double.parseDouble(arguments.length > 99 ? "1" : "0");
        console.info("jdkgaps: negated zeros are " + -zero + " " + -(float) zero);
        console.info("jdkgaps: a replacement with an unmatched group gives "
                + Pattern.compile("%(\\d+\\$)?[\\d\\.]*[df]")
                        .matcher("%d and %2$d").replaceAll("%$1s"));
        console.info("jdkgaps: a block by its constant name strips "
                + Pattern.compile("\\P{InBasic_Latin}").matcher("münchen").replaceAll(""));

        console.info("jdkgaps: the sql day is " + java.sql.Date.valueOf("2026-01-02"));
        console.info("jdkgaps: uptime is at least 0ms "
                + (ManagementFactory.getRuntimeMXBean().getUptime() >= 0));

        Callable<Object> wrapped = Executors.callable(() -> { });
        console.info("jdkgaps: a wrapped runnable answers " + wrapped.call());
        Set<String> keys = ConcurrentHashMap.newKeySet();
        keys.add("key");
        console.info("jdkgaps: a concurrent key set walks to " + keys.iterator().next());

        int[][] grid = (int[][]) java.lang.reflect.Array.newInstance(int.class, 2, 3);
        grid[1][2] = 7;
        console.info("jdkgaps: an array of arrays is " + grid.length + "x" + grid[0].length
                + " holding " + grid[1][2]);

        InetAddress four = InetAddress.getByAddress(new byte[] {127, 0, 0, 1});
        console.info("jdkgaps: four bytes make an ipv4 address " + (four instanceof Inet4Address)
                + " at " + four.getHostAddress());
        console.info("jdkgaps: sixteen bytes make a loopback ipv6 address "
                + describe(LOOPBACK6));

        try {
            refuse();
        } catch (ExceptionInInitializerError failed) {
            console.info("jdkgaps: a refusal became a failed class setup");
        } catch (IllegalStateException refused) {
            console.info("jdkgaps: a catch for a failed class setup compiles");
        }

        try {
            refuse();
        } catch (MissingFromBundle missing) {
            console.info("jdkgaps: a missing class caught the refusal");
        } catch (IllegalStateException refused) {
            console.info("jdkgaps: a catch for a missing class compiles");
        }

        try {
            console.info("jdkgaps: a failed class setup gave " + FailingSetup.VALUE);
        } catch (ExceptionInInitializerError failed) {
            console.info("jdkgaps: a failed class setup wraps " + failed.getCause().getMessage());
        }

        try {
            console.info("jdkgaps: a missing stream skips " + skip(new MissingStream()));
        } catch (NoClassDefFoundError missing) {
            console.info("jdkgaps: a missing stream fails where it is made");
        }

        try {
            console.info("jdkgaps: missing options filter " + filter(new MissingOptions()));
        } catch (NoClassDefFoundError missing) {
            console.info("jdkgaps: missing options fail where they are made");
        }
        console.info("jdkgaps: a lambda of a missing type is made " + Factories.made());
        try {
            console.info("jdkgaps: a reader on a missing class reads "
                    + first(new LibraryReader()));
        } catch (NoClassDefFoundError missing) {
            console.info("jdkgaps: a reader on a missing class fails where it is made");
        }

        VarHandle.fullFence();
        try {
            console.info("jdkgaps: a probe finds " + Class.forName("java.lang.invoke.VarHandle"));
        } catch (ClassNotFoundException absent) {
            console.info("jdkgaps: a probe for var handles finds none");
        }

        URL url = new URL("http://localhost/nothing");
        console.info("jdkgaps: a connection through a named proxy opens "
                + (url.openConnection(Proxy.NO_PROXY) != null));
        Named named = NamedPlugin.class.getAnnotation(Named.class);
        console.info("jdkgaps: a library's annotation reads " + named.value() + " "
                + (int) named.mark());

        // zlib errors on a no-op; the jdk returns 0
        Deflater idle = new Deflater();
        byte[] out = new byte[16];
        console.info("jdkgaps: with nothing to take a deflater writes its header, "
                + idle.deflate(out) + " bytes, then " + idle.deflate(out)
                + ", and an inflater reads " + new Inflater().inflate(out));

        // netty's leak detector
        console.info("jdkgaps: references to nothing read "
                + new WeakReference<Object>(null).get() + " and "
                + new PhantomReference<Object>(null, new ReferenceQueue<>()).get());

        // netty event loop pattern
        Selector selector = Selector.open();
        long before = System.currentTimeMillis();
        selector.select(50);
        console.info("jdkgaps: an empty select waits out its time "
                + (System.currentTimeMillis() - before >= 40));
        Thread waker = new Thread(() -> {
            try {
                Thread.sleep(50);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            selector.wakeup();
        });
        waker.start();
        console.info("jdkgaps: another thread wakes a select holding "
                + selector.select() + " keys");
        selector.close();

        Path made = Path.of("/jdkgaps");
        Files.createDirectories(made);
        Files.createDirectories(made);
        console.info("jdkgaps: making a directory twice leaves a directory "
                + Files.isDirectory(made));

        FileSystemProvider jar = FileSystemProvider.installedProviders().stream()
                .filter(provider -> provider.getScheme().equals("jar")).findFirst().orElseThrow();
        Path zip = made.resolve("made.zip");
        try (FileSystem packed = jar.newFileSystem(zip, Map.of("create", "true"))) {
            Path entry = packed.getPath("/inner/note.txt");
            Files.createDirectories(entry.getParent());
            Files.writeString(entry, "zipped");
        }
        try (FileSystem unpacked = FileSystems.newFileSystem(zip)) {
            console.info("jdkgaps: a jar file system reads back "
                    + Files.readString(unpacked.getPath("/inner/note.txt")));
        }

        List<String> hooks = new CopyOnWriteArrayList<>(List.of("kept", "gone"));
        hooks.removeIf("gone"::equals);
        console.info("jdkgaps: a copy-on-write list filters to " + hooks);

        Runtime.getRuntime().addShutdownHook(
                new Thread(() -> console.info("jdkgaps: a shutdown hook runs on exit")));
        System.exit(0);
    }

    private static long skip(InputStream in) throws IOException {
        return in.skip(1);
    }

    private static int first(Reader reader) throws IOException {
        return reader.read();
    }

    private static String filter(MissingFilter filter) {
        return filter.getClass().getName();
    }

    private static void refuse() {
        throw new IllegalStateException("refused");
    }

    private static Inet6Address loopback6() {
        byte[] bytes = new byte[16];
        bytes[15] = 1;
        try {
            return (Inet6Address) InetAddress.getByAddress(bytes);
        } catch (UnknownHostException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private static boolean describe(InetAddress address) {
        return address instanceof Inet6Address && address.isLoopbackAddress();
    }

    private static final class FailingSetup {
        static final int VALUE = fail();

        private static int fail() {
            throw new IllegalStateException("setup");
        }
    }
}
