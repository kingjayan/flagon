package org.lwjgl.system;

// a page has no operating system; linux on x64 asks the least of callers
public enum Platform {
    FREEBSD("FreeBSD"),
    LINUX("Linux"),
    MACOSX("macOS"),
    WINDOWS("Windows");

    public enum Architecture {
        X64(true),
        X86(false),
        ARM64(true),
        ARM32(false),
        PPC64LE(true),
        RISCV64(true);

        private final boolean is64Bit;

        Architecture(boolean is64Bit) {
            this.is64Bit = is64Bit;
        }

        public boolean is32Bit() {
            return !is64Bit;
        }

        public boolean is64Bit() {
            return is64Bit;
        }
    }

    private final String name;

    Platform(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public static int getJavaVersion() {
        return Runtime.version().feature();
    }

    public static Platform get() {
        return LINUX;
    }

    public static Architecture getArchitecture() {
        return Architecture.X64;
    }

    public static String mapLibraryNameBundled(String name) {
        return name;
    }
}
