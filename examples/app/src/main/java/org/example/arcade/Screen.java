package org.example.arcade;

import org.lwjgl.opengl.GL11;

import java.util.Random;

public final class Screen {
    public static final int WIDTH = 640;
    public static final int HEIGHT = 360;

    private static final String[] FONT = new String[128];
    private static final Random SHAKE = new Random();

    private static float shake;

    static {
        glyphs("0123456789", "111101101101111", "010110010010111", "111001111100111",
                "111001111001111", "101101111001001", "111100111001111", "111100111101111",
                "111001001001001", "111101111101111", "111101111001111");
        glyphs("ABCDEFGHIJKLM", "010101111101101", "110101110101110", "011100100100011",
                "110101101101110", "111100110100111", "111100110100100", "011100101101011",
                "101101111101101", "111010010010111", "001001001101010", "101101110101101",
                "100100100100111", "101111111101101");
        glyphs("NOPQRSTUVWXYZ", "110101101101101", "010101101101010", "110101110100100",
                "010101101110011", "110101110101101", "011100010001110", "111010010010010",
                "101101101101111", "101101101101010", "101101111111101", "101101010101101",
                "101101010010010", "111001010100111");
        glyphs(" -:!", "000000000000000", "000000111000000", "000010000010000",
                "010010010000010");
    }

    private Screen() {
    }

    private static void glyphs(String names, String... rows) {
        for (int at = 0; at < names.length(); at++) {
            FONT[names.charAt(at)] = rows[at];
        }
    }

    public static void begin(float red, float green, float blue) {
        GL11.glClearColor(red, green, blue, 1.0f);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glLoadIdentity();
        GL11.glOrtho(0.0, WIDTH, HEIGHT, 0.0, -1.0, 1.0);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glLoadIdentity();
        if (shake > 0.1f) {
            float x = (SHAKE.nextFloat() - 0.5f) * shake;
            float y = (SHAKE.nextFloat() - 0.5f) * shake;
            GL11.glTranslatef(x, y, 0.0f);
            shake *= 0.85f;
        } else {
            shake = 0.0f;
        }
        GL11.glBegin(GL11.GL_QUADS);
    }

    public static void end() {
        GL11.glEnd();
    }

    public static void dim() {
        GL11.glBegin(GL11.GL_QUADS);
        color(0.0f, 0.0f, 0.0f, 0.6f);
        rect(-16.0f, -16.0f, WIDTH + 32.0f, HEIGHT + 32.0f);
        GL11.glEnd();
    }

    public static void shake(float pixels) {
        shake = Math.max(shake, pixels);
    }

    public static void color(float red, float green, float blue, float alpha) {
        GL11.glColor4f(red, green, blue, alpha);
    }

    public static void rect(float x, float y, float width, float height) {
        GL11.glVertex2f(x, y);
        GL11.glVertex2f(x, y + height);
        GL11.glVertex2f(x + width, y + height);
        GL11.glVertex2f(x + width, y);
    }

    public static void line(float fromX, float fromY, float toX, float toY, float width) {
        float dx = toX - fromX;
        float dy = toY - fromY;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        if (length < 0.001f) {
            return;
        }
        float nx = -dy / length * width / 2.0f;
        float ny = dx / length * width / 2.0f;
        GL11.glVertex2f(fromX + nx, fromY + ny);
        GL11.glVertex2f(fromX - nx, fromY - ny);
        GL11.glVertex2f(toX - nx, toY - ny);
        GL11.glVertex2f(toX + nx, toY + ny);
    }

    // 3x5 pixel font; size is one font pixel
    public static void text(String words, float x, float y, float size) {
        for (int at = 0; at < words.length(); at++) {
            char letter = Character.toUpperCase(words.charAt(at));
            String rows = letter < FONT.length ? FONT[letter] : null;
            if (rows == null) {
                continue;
            }
            for (int bit = 0; bit < 15; bit++) {
                if (rows.charAt(bit) == '1') {
                    rect(x + at * 4 * size + (bit % 3) * size, y + (bit / 3) * size, size, size);
                }
            }
        }
    }

    public static float textWidth(String words, float size) {
        return words.isEmpty() ? 0.0f : (words.length() * 4 - 1) * size;
    }

    public static void centered(String words, float y, float size) {
        text(words, (WIDTH - textWidth(words, size)) / 2.0f, y, size);
    }
}
