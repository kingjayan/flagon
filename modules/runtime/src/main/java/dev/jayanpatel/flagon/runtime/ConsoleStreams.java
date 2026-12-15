package dev.jayanpatel.flagon.runtime;

import dev.jayanpatel.flagon.platform.ConsoleSink;

import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

public final class ConsoleStreams {
    private static PrintStream previousOut;
    private static PrintStream previousErr;
    private static LineStream out;
    private static LineStream err;

    private ConsoleStreams() {
    }

    public static void install(ConsoleSink console) {
        if (console == null) {
            throw new IllegalArgumentException("console must not be null");
        }
        if (previousOut != null) {
            return;
        }
        previousOut = System.out;
        previousErr = System.err;
        out = new LineStream(console, false);
        err = new LineStream(console, true);
        System.setOut(new PrintStream(out, true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(err, true, StandardCharsets.UTF_8));
    }

    public static void restore() {
        if (previousOut == null) {
            return;
        }
        System.out.flush();
        System.err.flush();
        System.setOut(previousOut);
        System.setErr(previousErr);

        out.drain();
        err.drain();
        previousOut = null;
        previousErr = null;
        out = null;
        err = null;
    }

    private static final class LineStream extends OutputStream {
        private static final int MAX_LINE = 8192;

        private final ConsoleSink console;
        private final boolean asError;
        private byte[] pending = new byte[128];
        private int length;

        LineStream(ConsoleSink console, boolean asError) {
            this.console = console;
            this.asError = asError;
        }

        @Override
        public void write(int value) {
            byte b = (byte) value;
            if (b == '\n') {
                emit();
            } else if (b != '\r') {
                makeRoom();
                pending[length++] = b;
            }
        }

        @Override
        public void write(byte[] bytes, int offset, int count) {
            int end = offset + count;
            int run = offset;
            for (int i = offset; i < end; i++) {
                byte b = bytes[i];
                if (b == '\n' || b == '\r') {
                    append(bytes, run, i);
                    if (b == '\n') {
                        emit();
                    }
                    run = i + 1;
                }
            }
            append(bytes, run, end);
        }

        private void append(byte[] bytes, int from, int to) {
            while (from < to) {
                makeRoom();
                int copied = Math.min(to - from, pending.length - length);
                System.arraycopy(bytes, from, pending, length, copied);
                length += copied;
                from += copied;
            }
        }

        private void makeRoom() {
            if (length < pending.length) {
                return;
            }
            if (length >= MAX_LINE) {
                emit();
            } else {
                pending = Arrays.copyOf(pending, pending.length * 2);
            }
        }

        void drain() {
            emit();
        }

        private void emit() {
            if (length == 0) {
                return;
            }
            String line = new String(pending, 0, length, StandardCharsets.UTF_8);
            length = 0;
            if (asError) {
                console.error(line, null);
            } else {
                console.info(line);
            }
        }
    }
}
