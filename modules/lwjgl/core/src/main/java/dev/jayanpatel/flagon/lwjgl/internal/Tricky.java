package dev.jayanpatel.flagon.lwjgl.internal;

import java.nio.ByteBuffer;

// tt_check_trickyness: old cjk fonts that need their bytecode to look right
final class Tricky {
    private static final String[] NAMES = {
        "cpop", "DFGirl-W6-WIN-BF", "DFGothic-EB", "DFGyoSho-Lt", "DFHei", "DFHSGothic-W5",
        "DFHSMincho-W3", "DFHSMincho-W7", "DFKaiSho-SB", "DFKaiShu", "DFKai-SB", "DFMing", "DLC",
        "HuaTianKaiTi?", "HuaTianSongTi?", "Ming(for ISO10646)", "MingLiU", "MingMedium",
        "PMingLiU", "MingLi43",
    };
    private static final String[] TAGS = {"cvt ", "fpgm", "prep"};

    // checksum and length of cvt, fpgm and prep per face
    private static final long[][] IDS = {
        {0x05BCF058L, 0x000002E4, 0x28233BF1L, 0x000087C4, 0xA344A1EAL, 0x000001E1},
        {0x05BCF058L, 0x000002E4, 0x28233BF1L, 0x000087C4, 0xA344A1EBL, 0x000001E1},
        {0x12C3EBB2L, 0x00000350, 0xB680EE64L, 0x000087A7, 0xCE939563L, 0x00000758},
        {0x11E5EAD4L, 0x00000350, 0xCE5956E9L, 0x0000BC85, 0x8272F416L, 0x00000045},
        {0x1257EB46L, 0x00000350, 0xF699D160L, 0x0000715F, 0xD222F568L, 0x000003BC},
        {0x1262EB4EL, 0x00000350, 0xE86A5D64L, 0x00007940, 0x7850F729L, 0x000005FF},
        {0x122DEB0AL, 0x00000350, 0x3D16328AL, 0x0000859B, 0xA93FC33BL, 0x000002CB},
        {0x125FEB26L, 0x00000350, 0xA5ACC982L, 0x00007EE1, 0x90999196L, 0x0000041F},
        {0x11E5EAD4L, 0x00000350, 0x5A30CA3BL, 0x00009063, 0x13A42602L, 0x0000007E},
        {0x11E5EAD4L, 0x00000350, 0xA6E78C01L, 0x00008998, 0x13A42602L, 0x0000007E},
        {0x11E5EAD4L, 0x00000360, 0x9DB282B2L, 0x0000C06E, 0x53E6D7CAL, 0x00000082},
        {0x1243EB18L, 0x00000350, 0xBA0A8C30L, 0x000074AD, 0xF3D83409L, 0x0000037B},
        {0x07DCF546L, 0x00000308, 0x40FE7C90L, 0x00008E2A, 0x608174B5L, 0x0000007A},
        {0xEB891238L, 0x00000308, 0xD2E4DCD4L, 0x0000676F, 0x8EA5F293L, 0x000003B8},
        {0xFFFBFFFCL, 0x00000008, 0x9C9E48B8L, 0x0000BEA2, 0x70020112L, 0x00000008},
        {0xFFFBFFFCL, 0x00000008, 0x0A5A0483L, 0x00017C39, 0x70020112L, 0x00000008},
        {0x00000000L, 0x00000000, 0x40C92555L, 0x000000E5, 0xA39B58E3L, 0x0000117C},
        {0x00000000L, 0x00000000, 0x33C41652L, 0x000000E5, 0x26D6C52AL, 0x00000F6A},
        {0x00000000L, 0x00000000, 0x6DB1651DL, 0x0000019D, 0x6C6E4B03L, 0x00002492},
        {0x00000000L, 0x00000000, 0x40C92555L, 0x000000E5, 0xDE51FAD0L, 0x0000117C},
        {0x00000000L, 0x00000000, 0x85E47664L, 0x000000E5, 0xA6C62831L, 0x00001CAA},
        {0x00000000L, 0x00000000, 0x2D891CFDL, 0x0000019D, 0xA0604633L, 0x00001DE8},
        {0x00000000L, 0x00000000, 0x40AA774CL, 0x000001CB, 0x9B5CAA96L, 0x00001F9A},
        {0x00000000L, 0x00000000, 0x0D3DE9CBL, 0x00000141, 0xD4127766L, 0x00002280},
        {0x00000000L, 0x00000000, 0x4A692698L, 0x000001F0, 0x340D4346L, 0x00001FCA},
        {0x00000000L, 0x00000000, 0xCD34C604L, 0x00000166, 0x6CF31046L, 0x000022B0},
        {0x00000000L, 0x00000000, 0x5DA75315L, 0x0000019D, 0x40745A5FL, 0x000022E0},
        {0x00000000L, 0x00000000, 0xF055FC48L, 0x000001C2, 0x3900DED3L, 0x00001E18},
        {0x00170003L, 0x00000060, 0xDBB4306EL, 0x000058AA, 0xD643482AL, 0x00000035},
        {0x1269EB58L, 0x00000350, 0x5CD5957AL, 0x00006A4E, 0xF758323AL, 0x00000380},
        {0x122FEB0BL, 0x00000350, 0x7F10919AL, 0x000070A9, 0x7CD7E7B7L, 0x0000025C},
    };

    private Tricky() {
    }

    static boolean check(String family, ByteBuffer data, int[][] tables) {
        return family != null && named(family) || identified(data, tables);
    }

    private static boolean named(String family) {
        String name = family;
        if (name.length() > 7 && name.charAt(6) == '+') {
            boolean tagged = true;
            for (int at = 0; at < 6; at++) {
                tagged &= name.charAt(at) >= 'A' && name.charAt(at) <= 'Z';
            }
            if (tagged) {
                name = name.substring(7);
            }
        }
        for (String trick : NAMES) {
            if (name.contains(trick)) {
                return true;
            }
        }
        return false;
    }

    // tables holds tag, offset, length per directory entry
    private static boolean identified(ByteBuffer data, int[][] tables) {
        int[] matched = new int[IDS.length];
        boolean[] present = new boolean[3];
        for (int[] table : tables) {
            int kind = -1;
            for (int at = 0; at < 3; at++) {
                if (table[0] == tag(TAGS[at])) {
                    kind = at;
                }
            }
            if (kind < 0) {
                continue;
            }
            present[kind] = true;
            long checksum = -1;
            for (int face = 0; face < IDS.length; face++) {
                if (Integer.toUnsignedLong(table[2]) == IDS[face][2 * kind + 1]) {
                    if (checksum < 0) {
                        checksum = checksum(data, table[1], table[2]);
                    }
                    if (IDS[face][2 * kind] == checksum) {
                        matched[face]++;
                    }
                    if (matched[face] == 3) {
                        return true;
                    }
                }
            }
        }
        for (int face = 0; face < IDS.length; face++) {
            for (int kind = 0; kind < 3; kind++) {
                if (!present[kind] && IDS[face][2 * kind + 1] == 0) {
                    matched[face]++;
                }
            }
            if (matched[face] == 3) {
                return true;
            }
        }
        return false;
    }

    private static long checksum(ByteBuffer data, int at, int length) {
        if (at < 0 || length < 0 || at + (long) length > data.limit()) {
            return 0;
        }
        int sum = 0;
        int cursor = at;
        int left = length;
        for (; left > 3; left -= 4, cursor += 4) {
            sum += data.getInt(cursor);
        }
        for (int shift = 24; left > 0; left--, shift -= 8) {
            sum += (data.get(cursor++) & 0xFF) << shift;
        }
        return Integer.toUnsignedLong(sum);
    }

    static int tag(String name) {
        return name.charAt(0) << 24 | name.charAt(1) << 16 | name.charAt(2) << 8 | name.charAt(3);
    }
}
