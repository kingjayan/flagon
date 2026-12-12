package org.example.snake;

import org.example.arcade.Game;
import org.example.arcade.Screen;
import org.example.arcade.Tones;
import org.lwjgl.LWJGLException;
import org.lwjgl.input.Keyboard;

import java.util.ArrayDeque;
import java.util.Random;

public final class SnakeGame extends Game {
    private static final int CELL = 16;
    private static final int COLUMNS = Screen.WIDTH / CELL;
    private static final int ROWS = 20;
    private static final int TOP = Screen.HEIGHT - ROWS * CELL;
    private static final int BONUS_FRAMES = 360;

    private static final int READY = 0;
    private static final int PLAYING = 1;
    private static final int OVER = 2;

    private final Random random = new Random();
    private final int[] bodyX = new int[COLUMNS * ROWS];
    private final int[] bodyY = new int[COLUMNS * ROWS];
    private final ArrayDeque<int[]> turns = new ArrayDeque<>();

    private int length;
    private int headingX;
    private int headingY;
    private int appleX;
    private int appleY;
    private int bonusX;
    private int bonusY;
    private int bonusLeft;
    private int eaten;
    private int score;
    private int wait;
    private int clock;
    private int state = READY;
    private boolean newBest;

    private int eatSound;
    private int bonusSound;
    private int crashSound;
    private int crashRumble;

    private SnakeGame() {
        super("snake");
    }

    public static void main(String[] arguments) throws LWJGLException {
        new SnakeGame().run(arguments);
    }

    @Override
    protected void start() {
        eatSound = tones.note(660.0f, 90, 0.3f);
        bonusSound = tones.glide(440.0f, 1320.0f, 220, 0.25f);
        crashSound = tones.glide(320.0f, 60.0f, 500, 0.3f);
        crashRumble = tones.rumble(450, 0.5f);
        reset();
    }

    private void reset() {
        length = 4;
        for (int at = 0; at < length; at++) {
            bodyX[at] = COLUMNS / 4 - at;
            bodyY[at] = ROWS / 2;
        }
        headingX = 1;
        headingY = 0;
        turns.clear();
        score = 0;
        eaten = 0;
        bonusLeft = 0;
        newBest = false;
        placeApple();
    }

    @Override
    protected void pressed(int key) {
        int[] turn = switch (key) {
            case Keyboard.KEY_UP, Keyboard.KEY_W -> new int[] {0, -1};
            case Keyboard.KEY_DOWN, Keyboard.KEY_S -> new int[] {0, 1};
            case Keyboard.KEY_LEFT, Keyboard.KEY_A -> new int[] {-1, 0};
            case Keyboard.KEY_RIGHT, Keyboard.KEY_D -> new int[] {1, 0};
            default -> null;
        };
        if (state == OVER) {
            if (key == Keyboard.KEY_SPACE || key == Keyboard.KEY_RETURN) {
                reset();
                state = READY;
            }
            return;
        }
        if (turn == null) {
            return;
        }
        if (state == READY) {
            state = PLAYING;
            wait = 0;
            System.out.println("snake: start");
        }
        int[] last = turns.isEmpty() ? new int[] {headingX, headingY} : turns.peekLast();
        boolean reverses = turn[0] == -last[0] && turn[1] == -last[1];
        boolean repeats = turn[0] == last[0] && turn[1] == last[1];
        if (!reverses && !repeats && turns.size() < 2) {
            turns.addLast(turn);
        }
    }

    @Override
    protected void step() {
        clock++;
        if (bonusLeft > 0) {
            bonusLeft--;
        }
        if (state != PLAYING || --wait > 0) {
            return;
        }
        wait = Math.max(3, 8 - eaten / 5);
        if (!turns.isEmpty()) {
            int[] turn = turns.pollFirst();
            headingX = turn[0];
            headingY = turn[1];
        }
        int nextX = bodyX[0] + headingX;
        int nextY = bodyY[0] + headingY;
        boolean grows = nextX == appleX && nextY == appleY;
        if (hits(nextX, nextY, grows ? length : length - 1)) {
            crash();
            return;
        }
        System.arraycopy(bodyX, 0, bodyX, 1, length);
        System.arraycopy(bodyY, 0, bodyY, 1, length);
        bodyX[0] = nextX;
        bodyY[0] = nextY;
        if (grows) {
            length++;
            eaten++;
            score += 10;
            Tones.play(eatSound);
            sparks.burst(centerX(nextX), centerY(nextY), 18, 2.5f, 0.95f, 0.35f, 0.3f);
            placeApple();
            if (eaten % 5 == 0) {
                placeBonus();
            }
        }
        if (bonusLeft > 0 && nextX == bonusX && nextY == bonusY) {
            score += 50;
            bonusLeft = 0;
            Tones.play(bonusSound);
            sparks.burst(centerX(nextX), centerY(nextY), 40, 3.5f, 1.0f, 0.82f, 0.3f);
        }
    }

    private boolean hits(int x, int y, int checked) {
        if (x < 0 || y < 0 || x >= COLUMNS || y >= ROWS) {
            return true;
        }
        for (int at = 0; at < checked; at++) {
            if (bodyX[at] == x && bodyY[at] == y) {
                return true;
            }
        }
        return false;
    }

    private void crash() {
        state = OVER;
        Tones.play(crashSound);
        Tones.play(crashRumble);
        Screen.shake(10.0f);
        for (int at = 0; at < length; at += 2) {
            sparks.burst(centerX(bodyX[at]), centerY(bodyY[at]), 6, 2.0f, 0.4f, 0.9f, 0.5f);
        }
        newBest = score > best;
        record(score);
        System.out.println("snake: over, score " + score);
    }

    private void placeApple() {
        int[] free = freeCell();
        appleX = free[0];
        appleY = free[1];
    }

    private void placeBonus() {
        int[] free = freeCell();
        bonusX = free[0];
        bonusY = free[1];
        bonusLeft = BONUS_FRAMES;
    }

    private int[] freeCell() {
        while (true) {
            int x = random.nextInt(COLUMNS);
            int y = random.nextInt(ROWS);
            if (!hits(x, y, length) && !(x == appleX && y == appleY)) {
                return new int[] {x, y};
            }
        }
    }

    @Override
    protected void draw() {
        Screen.begin(0.04f, 0.06f, 0.07f);
        drawField();
        drawApple();
        drawSnake();
        sparks.draw();
        drawHud();
        Screen.end();
    }

    private void drawField() {
        for (int y = 0; y < ROWS; y++) {
            for (int x = (y % 2); x < COLUMNS; x += 2) {
                Screen.color(1.0f, 1.0f, 1.0f, 0.025f);
                Screen.rect(x * CELL, TOP + y * CELL, CELL, CELL);
            }
        }
        Screen.color(1.0f, 1.0f, 1.0f, 0.12f);
        Screen.rect(0, TOP - 1, Screen.WIDTH, 1);
    }

    private void drawApple() {
        float pulse = 1.0f + 0.12f * (float) Math.sin(clock * 0.15);
        float size = (CELL - 4) * pulse;
        Screen.color(0.95f, 0.3f, 0.28f, 1.0f);
        Screen.rect(centerX(appleX) - size / 2.0f, centerY(appleY) - size / 2.0f, size, size);
        Screen.color(0.4f, 0.8f, 0.35f, 1.0f);
        Screen.rect(centerX(appleX), centerY(appleY) - size / 2.0f - 3.0f, 3.0f, 3.0f);
        if (bonusLeft > 0 && (bonusLeft > 90 || (clock / 6) % 2 == 0)) {
            float glint = 0.75f + 0.25f * (float) Math.sin(clock * 0.3);
            Screen.color(1.0f, 0.82f * glint, 0.3f, 1.0f);
            Screen.rect(bonusX * CELL + 3, TOP + bonusY * CELL + 3, CELL - 6, CELL - 6);
        }
    }

    private void drawSnake() {
        for (int at = length - 1; at >= 0; at--) {
            float shade = 1.0f - 0.55f * at / length;
            Screen.color(0.3f * shade, 0.9f * shade, 0.55f * shade, 1.0f);
            float x = bodyX[at] * CELL;
            float y = TOP + bodyY[at] * CELL;
            Screen.rect(x + 2, y + 2, CELL - 4, CELL - 4);
            if (at > 0) {
                float between = Math.min(x, bodyX[at - 1] * CELL);
                float above = Math.min(y, TOP + bodyY[at - 1] * CELL);
                boolean across = bodyY[at] == bodyY[at - 1];
                Screen.rect(across ? between + CELL / 2.0f : x + 2,
                        across ? y + 2 : above + CELL / 2.0f,
                        across ? CELL : CELL - 4, across ? CELL - 4 : CELL);
            }
        }
        float eyeX = centerX(bodyX[0]) + headingX * 3.0f;
        float eyeY = centerY(bodyY[0]) + headingY * 3.0f;
        float apartX = headingY * 3.5f;
        float apartY = headingX * 3.5f;
        Screen.color(0.04f, 0.06f, 0.07f, 1.0f);
        Screen.rect(eyeX + apartX - 1.5f, eyeY + apartY - 1.5f, 3.0f, 3.0f);
        Screen.rect(eyeX - apartX - 1.5f, eyeY - apartY - 1.5f, 3.0f, 3.0f);
    }

    private void drawHud() {
        Screen.color(0.4f, 0.9f, 0.55f, 1.0f);
        Screen.text("SNAKE", 12.0f, 14.0f, 2.0f);
        Screen.color(0.95f, 0.95f, 0.9f, 1.0f);
        String scored = Integer.toString(score);
        Screen.text(scored, (Screen.WIDTH - Screen.textWidth(scored, 3.0f)) / 2.0f, 11.0f, 3.0f);
        String kept = "BEST " + Math.max(best, score);
        Screen.color(0.6f, 0.65f, 0.7f, 1.0f);
        Screen.text(kept, Screen.WIDTH - 12.0f - Screen.textWidth(kept, 2.0f), 14.0f, 2.0f);

        if (state == READY) {
            banner("ARROWS OR WASD TO START", null);
        } else if (state == OVER) {
            banner(newBest ? "NEW BEST!" : "GAME OVER", "SPACE TO PLAY AGAIN");
        }
    }

    private void banner(String title, String hint) {
        Screen.color(0.0f, 0.0f, 0.0f, 0.55f);
        Screen.rect(0, TOP + 110, Screen.WIDTH, hint == null ? 44 : 80);
        Screen.color(0.95f, 0.95f, 0.9f, 1.0f);
        Screen.centered(title, TOP + 122, 4.0f);
        if (hint != null) {
            Screen.color(0.6f, 0.65f, 0.7f, (clock / 30) % 2 == 0 ? 1.0f : 0.5f);
            Screen.centered(hint, TOP + 158, 2.0f);
        }
    }

    private static float centerX(int column) {
        return column * CELL + CELL / 2.0f;
    }

    private static float centerY(int row) {
        return TOP + row * CELL + CELL / 2.0f;
    }
}
