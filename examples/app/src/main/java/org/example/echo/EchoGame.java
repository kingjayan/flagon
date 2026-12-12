package org.example.echo;

import org.example.arcade.Game;
import org.example.arcade.Screen;
import org.example.arcade.Tones;
import org.lwjgl.LWJGLException;
import org.lwjgl.input.Keyboard;

import java.util.ArrayList;
import java.util.Random;

public final class EchoGame extends Game {
    private static final float PAD_WIDTH = 150.0f;
    private static final float PAD_HEIGHT = 110.0f;
    private static final float GAP = 14.0f;
    private static final float LEFT = (Screen.WIDTH - PAD_WIDTH * 2.0f - GAP) / 2.0f;
    private static final float TOP = 70.0f;
    private static final float[][] COLORS = {
            {0.3f, 0.85f, 0.45f}, {0.95f, 0.35f, 0.3f}, {0.98f, 0.82f, 0.3f}, {0.35f, 0.6f, 1.0f},
    };
    private static final float[] HERTZ = {415.3f, 311.1f, 247.0f, 207.7f};

    private static final int READY = 0;
    private static final int SHOWING = 1;
    private static final int LISTENING = 2;
    private static final int OVER = 3;

    private final Random random = new Random();
    private final ArrayList<Integer> tune = new ArrayList<>();
    private final float[] light = new float[4];
    private final int[] notes = new int[4];

    private int state = READY;
    private int played;
    private int heard;
    private int wait;
    private int clock;
    private int buzz;
    private int buzzRumble;
    private int winSound;
    private boolean newBest;

    private EchoGame() {
        super("echo");
    }

    public static void main(String[] arguments) throws LWJGLException {
        new EchoGame().run(arguments);
    }

    @Override
    protected void start() {
        for (int pad = 0; pad < 4; pad++) {
            notes[pad] = tones.note(HERTZ[pad], 420, 0.35f);
        }
        buzz = tones.glide(90.0f, 40.0f, 700, 0.35f);
        buzzRumble = tones.rumble(500, 0.4f);
        winSound = tones.glide(500.0f, 1000.0f, 160, 0.15f);
    }

    @Override
    protected void pressed(int key) {
        int pad = switch (key) {
            case Keyboard.KEY_1 -> 0;
            case Keyboard.KEY_2 -> 1;
            case Keyboard.KEY_3 -> 2;
            case Keyboard.KEY_4 -> 3;
            default -> -1;
        };
        if (pad >= 0) {
            choose(pad);
        } else if (key == Keyboard.KEY_SPACE || key == Keyboard.KEY_RETURN) {
            choose(-1);
        }
    }

    @Override
    protected void clicked(float x, float y) {
        for (int pad = 0; pad < 4; pad++) {
            if (x >= padX(pad) && x < padX(pad) + PAD_WIDTH
                    && y >= padY(pad) && y < padY(pad) + PAD_HEIGHT) {
                choose(pad);
                return;
            }
        }
        choose(-1);
    }

    private void choose(int pad) {
        if (state == READY || state == OVER) {
            tune.clear();
            newBest = false;
            grow();
            return;
        }
        if (state != LISTENING || pad < 0) {
            return;
        }
        if (pad != tune.get(heard)) {
            fail();
            return;
        }
        sound(pad);
        sparks.burst(padX(pad) + PAD_WIDTH / 2.0f, padY(pad) + PAD_HEIGHT / 2.0f, 16, 3.0f,
                COLORS[pad][0], COLORS[pad][1], COLORS[pad][2]);
        heard++;
        if (heard == tune.size()) {
            state = SHOWING;
            wait = 50;
            Tones.play(winSound);
            grow();
        }
    }

    private void grow() {
        tune.add(random.nextInt(4));
        state = SHOWING;
        played = 0;
        wait = Math.max(wait, 40);
        System.out.println("echo: round " + tune.size());
    }

    private void fail() {
        state = OVER;
        Tones.play(buzz);
        Tones.play(buzzRumble);
        Screen.shake(12.0f);
        java.util.Arrays.fill(light, 1.0f);
        int reached = tune.size() - 1;
        newBest = reached > best;
        record(reached);
        System.out.println("echo: over at round " + tune.size());
    }

    private void sound(int pad) {
        light[pad] = 1.0f;
        Tones.play(notes[pad]);
    }

    @Override
    protected void step() {
        clock++;
        for (int pad = 0; pad < 4; pad++) {
            light[pad] = Math.max(0.0f, light[pad] - 0.05f);
        }
        if (state != SHOWING || --wait > 0) {
            return;
        }
        if (played < tune.size()) {
            sound(tune.get(played));
            played++;
            wait = Math.max(12, 34 - tune.size() * 2);
        } else {
            state = LISTENING;
            heard = 0;
        }
    }

    @Override
    protected void draw() {
        Screen.begin(0.05f, 0.05f, 0.07f);
        for (int pad = 0; pad < 4; pad++) {
            drawPad(pad);
        }
        sparks.draw();
        drawHud();
        Screen.end();
    }

    private void drawPad(int pad) {
        float[] color = COLORS[pad];
        float glow = 0.28f + 0.72f * light[pad];
        if (state == OVER && pad != (tune.isEmpty() ? -1 : tune.get(heard))) {
            glow *= 0.6f;
        }
        float lift = light[pad] * 3.0f;
        float x = padX(pad) - lift;
        float y = padY(pad) - lift;
        Screen.color(color[0] * glow, color[1] * glow, color[2] * glow, 1.0f);
        Screen.rect(x, y, PAD_WIDTH + lift * 2.0f, PAD_HEIGHT + lift * 2.0f);
        Screen.color(1.0f, 1.0f, 1.0f, 0.08f + 0.25f * light[pad]);
        Screen.rect(x, y, PAD_WIDTH + lift * 2.0f, 4.0f);
        Screen.color(0.0f, 0.0f, 0.0f, 0.35f);
        Screen.text(Integer.toString(pad + 1), x + 10.0f, y + 10.0f, 3.0f);
    }

    private void drawHud() {
        Screen.color(0.95f, 0.95f, 0.9f, 1.0f);
        Screen.text("ECHO", 12.0f, 14.0f, 3.0f);
        String kept = "BEST " + Math.max(best, tune.isEmpty() ? 0 : tune.size() - 1);
        Screen.color(0.6f, 0.65f, 0.7f, 1.0f);
        Screen.text(kept, Screen.WIDTH - 12.0f - Screen.textWidth(kept, 2.0f), 16.0f, 2.0f);

        String line;
        if (state == READY) {
            line = "CLICK OR PRESS SPACE TO START";
        } else if (state == OVER) {
            line = (newBest ? "NEW BEST! " : "GAME OVER - ") + "ROUND " + tune.size();
        } else if (state == SHOWING) {
            line = "LISTEN - ROUND " + tune.size();
        } else {
            line = "YOUR TURN - " + (tune.size() - heard) + " LEFT";
        }
        boolean waiting = state == READY || state == OVER;
        float blink = waiting && (clock / 30) % 2 == 1 ? 0.55f : 1.0f;
        Screen.color(0.95f, 0.95f, 0.9f, blink);
        Screen.centered(line, TOP + PAD_HEIGHT * 2.0f + GAP + 28.0f, 2.0f);
        if (state == OVER) {
            Screen.color(0.6f, 0.65f, 0.7f, 1.0f);
            Screen.centered("SPACE TO PLAY AGAIN", TOP + PAD_HEIGHT * 2.0f + GAP + 50.0f, 2.0f);
        }
    }

    private static float padX(int pad) {
        return LEFT + (pad % 2) * (PAD_WIDTH + GAP);
    }

    private static float padY(int pad) {
        return TOP + (pad / 2) * (PAD_HEIGHT + GAP);
    }
}
