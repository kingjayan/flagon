package javax.sound.sampled;

public class AudioFormat {

    public static class Encoding {

        public static final Encoding PCM_SIGNED = new Encoding("PCM_SIGNED");
        public static final Encoding PCM_UNSIGNED = new Encoding("PCM_UNSIGNED");
        public static final Encoding PCM_FLOAT = new Encoding("PCM_FLOAT");

        private final String name;

        public Encoding(String name) {
            this.name = name;
        }

        @Override
        public final boolean equals(Object other) {
            return other instanceof Encoding that && name.equals(that.name);
        }

        @Override
        public final int hashCode() {
            return name.hashCode();
        }

        @Override
        public final String toString() {
            return name;
        }
    }

    private final float sampleRate;
    private final int sampleSizeInBits;
    private final int channels;
    private final boolean signed;
    private final boolean bigEndian;

    public AudioFormat(float sampleRate, int sampleSizeInBits, int channels, boolean signed,
                       boolean bigEndian) {
        this.sampleRate = sampleRate;
        this.sampleSizeInBits = sampleSizeInBits;
        this.channels = channels;
        this.signed = signed;
        this.bigEndian = bigEndian;
    }

    public float getSampleRate() {
        return sampleRate;
    }

    public int getSampleSizeInBits() {
        return sampleSizeInBits;
    }

    public int getChannels() {
        return channels;
    }

    public int getFrameSize() {
        return channels * ((sampleSizeInBits + 7) / 8);
    }

    public float getFrameRate() {
        return sampleRate;
    }

    public boolean isBigEndian() {
        return bigEndian;
    }

    public Encoding getEncoding() {
        return signed ? Encoding.PCM_SIGNED : Encoding.PCM_UNSIGNED;
    }

    public boolean isSigned() {
        return signed;
    }

    @Override
    public String toString() {
        return sampleRate + " Hz, " + sampleSizeInBits + " bit, " + channels + " channels";
    }
}
