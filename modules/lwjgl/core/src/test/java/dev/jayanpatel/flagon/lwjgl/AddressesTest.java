package dev.jayanpatel.flagon.lwjgl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.jayanpatel.flagon.lwjgl.internal.Addresses;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class AddressesTest {

    private static ByteBuffer bytes(int size) {
        return ByteBuffer.allocateDirect(size).order(ByteOrder.nativeOrder());
    }

    @Test
    void keepsBufAddr() {
        ByteBuffer buffer = bytes(16);

        assertEquals(Addresses.of(buffer), Addresses.of(buffer));
    }

    @Test
    void splitsBufAddrs() {
        assertNotEquals(Addresses.of(bytes(16)), Addresses.of(bytes(16)));
    }

    @Test
    void rejectsNullBuf() {
        assertEquals(Addresses.NULL, Addresses.of(null));
    }

    @Test
    void offsetsByPos() {
        ByteBuffer buffer = bytes(16);
        long start = Addresses.of(buffer);
        buffer.position(4);

        assertEquals(start + 4, Addresses.of(buffer));
    }

    @Test
    void offsetsByElem() {
        IntBuffer buffer = bytes(16).asIntBuffer();

        assertEquals(Addresses.of(buffer, 0) + 8, Addresses.of(buffer, 2));
    }

    @Test
    void resolvesAddr() {
        ByteBuffer buffer = bytes(4);
        buffer.put(0, (byte) 7);

        assertEquals((byte) 7, Addresses.bytes(Addresses.of(buffer), 4).get(0));
    }

    @Test
    void resolvesOffsetAddr() {
        ByteBuffer buffer = bytes(8);
        buffer.put(5, (byte) 9);

        assertEquals((byte) 9, Addresses.bytes(Addresses.of(buffer, 4), 4).get(1));
    }

    @Test
    void rejectsPastEnd() {
        long address = Addresses.of(bytes(4));

        assertThrows(IllegalArgumentException.class, () -> Addresses.bytes(address, 8));
    }

    @Test
    void rejectsUnknownAddr() {
        assertFalse(Addresses.isKnown(0xDEAD_BEEFL << 32));
        assertThrows(IllegalArgumentException.class,
                () -> Addresses.bytes(0xDEAD_BEEFL << 32, 4));
    }

    @Test
    void rejectsNullAddr() {
        assertThrows(NullPointerException.class, () -> Addresses.bytes(Addresses.NULL, 4));
    }

    @Test
    void dropsUnheldBuf() {
        ByteBuffer buffer = bytes(4);
        long address = Addresses.of(buffer);
        assertTrue(Addresses.isKnown(address));

        buffer = null;
        for (int tries = 0; tries < 50 && Addresses.isKnown(address); tries++) {
            System.gc();
        }

        assertFalse(Addresses.isKnown(address));
    }

    @Test
    void reusesFreedSlot() {
        long first = Addresses.of(bytes(4));
        for (int tries = 0; tries < 50 && Addresses.isKnown(first); tries++) {
            System.gc();
        }
        assertFalse(Addresses.isKnown(first));

        ByteBuffer next = bytes(4);
        long second = Addresses.of(next);

        assertNotEquals(first, second);
        assertTrue(Addresses.isKnown(second));
    }

    @Test
    void resetsViewsToMark() {
        ByteBuffer root = bytes(16);
        int mark = Addresses.mark();
        ByteBuffer own = bytes(4);
        long address = Addresses.of(own);
        ByteBuffer view = Addresses.slice(root, 8, 4);
        long viewAddress = Addresses.of(view);

        Addresses.reset(mark);

        assertTrue(Addresses.isKnown(address));
        assertEquals(address, Addresses.of(own));
        assertEquals(Addresses.of(root) + 8, viewAddress);
        assertNotEquals(viewAddress, Addresses.of(view));
    }

    @Test
    void keepsSlot() {
        ByteBuffer buffer = bytes(16);
        buffer.position(4);
        buffer.limit(12);

        Addresses.bytes(Addresses.of(buffer, 8), 4);

        assertEquals(4, buffer.position());
        assertEquals(12, buffer.limit());
    }

    @Test
    void readsPastLimit() {
        ByteBuffer buffer = bytes(8);
        buffer.put(6, (byte) 3);
        buffer.limit(2);

        assertEquals((byte) 3, Addresses.bytes(Addresses.of(buffer, 6), 2).get(0));
    }

    @Test
    void resolvesAllBufs() {
        List<ByteBuffer> buffers = new ArrayList<>();
        List<Long> addresses = new ArrayList<>();
        for (int at = 0; at < 16; at++) {
            ByteBuffer buffer = bytes(4);
            buffers.add(buffer);
            addresses.add(Addresses.of(buffer));
        }

        for (int round = 0; round < 3; round++) {
            for (int at = 0; at < buffers.size(); at++) {
                assertEquals(addresses.get(at), Addresses.of(buffers.get(at)));
            }
        }
    }

    @Test
    void separatesChurnedBufs() {
        List<ByteBuffer> kept = new ArrayList<>();
        Set<Long> addresses = new HashSet<>();
        for (int at = 0; at < 500; at++) {
            ByteBuffer buffer = bytes(4);
            assertTrue(addresses.add(Addresses.of(buffer)));
            if (at % 2 == 0) {
                kept.add(buffer);
            }
            Addresses.of(bytes(4));
        }
        System.gc();

        for (ByteBuffer buffer : kept) {
            assertTrue(Addresses.isKnown(Addresses.of(buffer)));
        }
    }
}
