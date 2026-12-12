package org.example.arcade;

import java.util.Random;

public final class Sparks {
    private static final int MAX = 512;

    private final float[] x = new float[MAX];
    private final float[] y = new float[MAX];
    private final float[] dx = new float[MAX];
    private final float[] dy = new float[MAX];
    private final float[] life = new float[MAX];
    private final float[] red = new float[MAX];
    private final float[] green = new float[MAX];
    private final float[] blue = new float[MAX];
    private final Random random = new Random();
    private int next;

    public void burst(float atX, float atY, int count, float speed, float r, float g, float b) {
        for (int made = 0; made < count; made++) {
            int at = next;
            next = (next + 1) % MAX;
            double angle = random.nextDouble() * Math.PI * 2.0;
            float pace = speed * (0.3f + random.nextFloat() * 0.7f);
            x[at] = atX;
            y[at] = atY;
            dx[at] = (float) Math.cos(angle) * pace;
            dy[at] = (float) Math.sin(angle) * pace;
            life[at] = 0.6f + random.nextFloat() * 0.4f;
            red[at] = r;
            green[at] = g;
            blue[at] = b;
        }
    }

    public void step() {
        for (int at = 0; at < MAX; at++) {
            if (life[at] <= 0.0f) {
                continue;
            }
            x[at] += dx[at];
            y[at] += dy[at];
            dx[at] *= 0.94f;
            dy[at] *= 0.94f;
            life[at] -= 0.025f;
        }
    }

    public void draw() {
        for (int at = 0; at < MAX; at++) {
            if (life[at] <= 0.0f) {
                continue;
            }
            float size = 1.0f + 2.0f * life[at];
            Screen.color(red[at], green[at], blue[at], life[at]);
            Screen.rect(x[at] - size / 2.0f, y[at] - size / 2.0f, size, size);
        }
    }
}
