package dev.jayanpatel.flagon.sandbox;

import dev.jayanpatel.flagon.platform.ConsoleSink;
import dev.jayanpatel.flagon.platform.Platforms;
import dev.jayanpatel.flagon.runtime.Program;
import org.example.absent.MissingFromBundle;
import org.example.library.Named;
import org.example.library.NamedPlugin;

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
import java.util.ArrayList;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/** shows the jdk calls the browser classlib leaves out, which the build sends to Flagon. */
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
        console.info("jdkgaps: rint and round give " + Math.rint(2.5) + " " + Math.rint(-0.3)
                + " " + Math.rint(3.5) + " " + Math.round(-2.5) + " "
                + Math.round(0.49999999999999994) + " " + Math.round(-2.5f));
        double zero = Double.parseDouble(arguments.length > 99 ? "1" : "0");
        console.info("jdkgaps: negated zeros are " + -zero + " " + -(float) zero);
        console.info("jdkgaps: a replacement with an unmatched group gives "
                + Pattern.compile("%(\\d+\\$)?[\\d\\.]*[df]")
                        .matcher("%d and %2$d").replaceAll("%$1s"));

        console.info("jdkgaps: the sql day is " + java.sql.Date.valueOf("2026-01-02"));
        console.info("jdkgaps: uptime is at least 0ms "
                + (ManagementFactory.getRuntimeMXBean().getUptime() >= 0));

        Callable<Object> wrapped = Executors.callable(() -> { });
        console.info("jdkgaps: a wrapped runnable answers " + wrapped.call());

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

        URL url = new URL("http://localhost/nothing");
        console.info("jdkgaps: a connection through a named proxy opens "
                + (url.openConnection(Proxy.NO_PROXY) != null));
        console.info("jdkgaps: a library's annotation reads "
                + NamedPlugin.class.getAnnotation(Named.class).value());

        // zlib reports a call with nothing to do as an error the jdk turns into zero bytes
        Deflater idle = new Deflater();
        byte[] out = new byte[16];
        console.info("jdkgaps: with nothing to take a deflater writes its header, "
                + idle.deflate(out) + " bytes, then " + idle.deflate(out)
                + ", and an inflater reads " + new Inflater().inflate(out));

        // netty's leak detector links its records between two references to nothing
        console.info("jdkgaps: references to nothing read "
                + new WeakReference<Object>(null).get() + " and "
                + new PhantomReference<Object>(null, new ReferenceQueue<>()).get());

        // a netty event loop waits on an empty selector and is woken from another thread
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
}
