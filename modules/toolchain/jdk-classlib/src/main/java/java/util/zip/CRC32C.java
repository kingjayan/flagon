package java.util.zip;

public final class CRC32C implements Checksum {
    private static final int[] TABLE = new int[256];

    static {
        for (int at = 0; at < 256; at++) {
            int crc = at;
            for (int bit = 0; bit < 8; bit++) {
                crc = (crc & 1) != 0 ? crc >>> 1 ^ 0x82F63B78 : crc >>> 1;
            }
            TABLE[at] = crc;
        }
    }

    private int crc = 0xFFFFFFFF;

    public CRC32C() {
    }

    @Override
    public void update(int b) {
        crc = crc >>> 8 ^ TABLE[(crc ^ b) & 0xFF];
    }

    @Override
    public void update(byte[] bytes, int offset, int length) {
        if (offset < 0 || length < 0 || offset > bytes.length - length) {
            throw new ArrayIndexOutOfBoundsException();
        }
        int value = crc;
        for (int at = offset; at < offset + length; at++) {
            value = value >>> 8 ^ TABLE[(value ^ bytes[at]) & 0xFF];
        }
        crc = value;
    }

    @Override
    public void reset() {
        crc = 0xFFFFFFFF;
    }

    @Override
    public long getValue() {
        return ~crc & 0xFFFFFFFFL;
    }
}
