package org.example.arcade;

import org.lwjgl.LWJGLException;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.openal.AL;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.DisplayMode;
import org.lwjgl.opengl.GL11;

public abstract class Game {
    private static final int RATE = 60;

    protected final String name;
    protected final Tones tones = new Tones();
    protected final Sparks sparks = new Sparks();
    protected int best;

    private boolean paused;

    protected Game(String name) {
        this.name = name;
    }

    protected abstract void start();

    protected abstract void step();

    protected abstract void draw();

    protected void pressed(int key) {
    }

    // in display pixels from the top left
    protected void clicked(float x, float y) {
    }

    protected final void record(int score) {
        if (score > best) {
            best = score;
            Best.save(name, score);
        }
    }

    public final void run(String[] arguments) throws LWJGLException {
        int limit = frameLimit(arguments);
        Display.setDisplayMode(new DisplayMode(Screen.WIDTH, Screen.HEIGHT));
        Display.setTitle(name);
        Display.create();
        Keyboard.create();
        Mouse.create();
        AL.create();
        GL11.glViewport(0, 0, Screen.WIDTH, Screen.HEIGHT);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        best = Best.read(name);
        start();
        System.out.println(name + ": ready, best " + best);

        int frame = 0;
        while (Display.isCreated() && !Display.isCloseRequested() && frame < limit) {
            boolean watching = Display.isActive() && Display.isVisible();
            if (paused == watching) {
                paused = !watching;
                System.out.println(name + (paused ? ": paused" : ": resumed"));
            }
            if (!readInput()) {
                break;
            }
            if (!paused) {
                step();
                sparks.step();
            }
            draw();
            if (paused) {
                Screen.dim();
            }
            Display.update();
            Display.sync(RATE);
            frame++;
        }

        System.out.println(name + ": " + frame + " frames");
        tones.release();
        AL.destroy();
        if (Display.isCreated()) {
            Display.destroy();
        }
    }

    private boolean readInput() {
        while (Keyboard.next()) {
            if (!Keyboard.getEventKeyState()) {
                continue;
            }
            if (Keyboard.getEventKey() == Keyboard.KEY_ESCAPE) {
                return false;
            }
            if (!paused) {
                pressed(Keyboard.getEventKey());
            }
        }
        while (Mouse.next()) {
            if (!paused && Mouse.getEventButton() == 0 && Mouse.getEventButtonState()) {
                clicked(Mouse.getEventX(), Screen.HEIGHT - 1 - Mouse.getEventY());
            }
        }
        return true;
    }

    private static int frameLimit(String[] arguments) {
        for (int at = 0; at + 1 < arguments.length; at++) {
            if (arguments[at].equals("--frames")) {
                return Integer.parseInt(arguments[at + 1]);
            }
        }
        return Integer.MAX_VALUE;
    }
}
