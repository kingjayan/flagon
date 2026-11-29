package dev.jayanpatel.flagon.platform.input;

public final class KeyEvent {
    public static final char NO_CHARACTER = '\0';

    private final int key;
    private final char character;
    private final boolean pressed;
    private final boolean repeat;
    private final long nanos;

    public KeyEvent(int key, char character, boolean pressed, boolean repeat, long nanos) {
        this.key = key;
        this.character = character;
        this.pressed = pressed;
        this.repeat = repeat;
        this.nanos = nanos;
    }

    public int key() {
        return key;
    }

    public char character() {
        return character;
    }

    public boolean isPressed() {
        return pressed;
    }

    public boolean isRepeat() {
        return repeat;
    }

    public long nanos() {
        return nanos;
    }
}
