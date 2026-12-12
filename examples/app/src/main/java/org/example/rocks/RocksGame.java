package org.example.rocks;

import org.example.arcade.Game;
import org.example.arcade.Screen;
import org.example.arcade.Tones;
import org.lwjgl.LWJGLException;
import org.lwjgl.input.Keyboard;

import java.util.ArrayList;
import java.util.Random;

public final class RocksGame extends Game {
    private static final float TURN = 0.075f;
    private static final float THRUST = 0.12f;
    private static final float DRAG = 0.99f;
    private static final float SHIP_RADIUS = 9.0f;
    private static final float SHOT_SPEED = 7.0f;
    private static final int SHOT_LIFE = 55;
    private static final int SHOT_GAP = 8;
    private static final int MAX_SHOTS = 6;
    private static final int LIVES = 3;
    private static final int SAFE_FRAMES = 150;
    private static final float[] RADII = {0.0f, 11.0f, 21.0f, 38.0f};
    private static final int[] POINTS = {0, 100, 50, 20};

    private static final int READY = 0;
    private static final int PLAYING = 1;
    private static final int OVER = 2;

    private final Random random = new Random();
    private final ArrayList<Rock> rocks = new ArrayList<>();
    private final ArrayList<float[]> shots = new ArrayList<>();
    private final float[] stars = new float[120];

    private float shipX;
    private float shipY;
    private float shipDx;
    private float shipDy;
    private float angle;
    private boolean thrusting;
    private int reload;
    private int safe;
    private int respawn;
    private int lives;
    private int score;
    private int wave;
    private int waveBanner;
    private int clock;
    private int state = READY;
    private boolean newBest;

    private int shotSound;
    private int smallBang;
    private int bigBang;
    private int crashSound;
    private int waveSound;

    private static final class Rock {
        float x;
        float y;
        float dx;
        float dy;
        float spin;
        float turn;
        int size;
        float[] shape;
    }

    private RocksGame() {
        super("rocks");
    }

    public static void main(String[] arguments) throws LWJGLException {
        new RocksGame().run(arguments);
    }

    @Override
    protected void start() {
        shotSound = tones.glide(1200.0f, 300.0f, 90, 0.18f);
        smallBang = tones.rumble(260, 0.45f);
        bigBang = tones.rumble(600, 0.7f);
        crashSound = tones.glide(400.0f, 50.0f, 700, 0.3f);
        waveSound = tones.glide(300.0f, 900.0f, 300, 0.2f);
        for (int at = 0; at < stars.length; at += 3) {
            stars[at] = random.nextFloat() * Screen.WIDTH;
            stars[at + 1] = random.nextFloat() * Screen.HEIGHT;
            stars[at + 2] = random.nextFloat();
        }
        reset();
        spawnWave(4);
    }

    private void reset() {
        lives = LIVES;
        score = 0;
        wave = 0;
        newBest = false;
        rocks.clear();
        shots.clear();
        placeShip();
    }

    private void placeShip() {
        shipX = Screen.WIDTH / 2.0f;
        shipY = Screen.HEIGHT / 2.0f;
        shipDx = 0.0f;
        shipDy = 0.0f;
        angle = (float) -Math.PI / 2.0f;
        safe = SAFE_FRAMES;
    }

    private void spawnWave(int count) {
        for (int made = 0; made < count; made++) {
            float x;
            float y;
            do {
                x = random.nextFloat() * Screen.WIDTH;
                y = random.nextFloat() * Screen.HEIGHT;
            } while (Math.hypot(x - shipX, y - shipY) < 140.0);
            rocks.add(rock(x, y, 3));
        }
    }

    private Rock rock(float x, float y, int size) {
        Rock made = new Rock();
        made.x = x;
        made.y = y;
        double heading = random.nextDouble() * Math.PI * 2.0;
        float pace = (0.5f + random.nextFloat()) * (1.6f - size * 0.3f) * (1.0f + wave * 0.08f);
        made.dx = (float) Math.cos(heading) * pace;
        made.dy = (float) Math.sin(heading) * pace;
        made.turn = (random.nextFloat() - 0.5f) * 0.05f;
        made.size = size;
        made.shape = new float[11];
        for (int corner = 0; corner < made.shape.length; corner++) {
            made.shape[corner] = RADII[size] * (0.72f + random.nextFloat() * 0.38f);
        }
        return made;
    }

    @Override
    protected void pressed(int key) {
        if (state == READY && key == Keyboard.KEY_SPACE) {
            state = PLAYING;
            reset();
            nextWave();
            System.out.println("rocks: start");
        } else if (state == OVER && (key == Keyboard.KEY_SPACE || key == Keyboard.KEY_RETURN)) {
            state = READY;
            reset();
            spawnWave(4);
        }
    }

    @Override
    protected void step() {
        clock++;
        moveRocks();
        if (state != PLAYING) {
            return;
        }
        if (waveBanner > 0) {
            waveBanner--;
        }
        if (respawn > 0) {
            if (--respawn == 0) {
                placeShip();
            }
        } else {
            steer();
        }
        moveShots();
        if (rocks.isEmpty() && waveBanner == 0) {
            nextWave();
        }
    }

    private void nextWave() {
        wave++;
        waveBanner = 100;
        spawnWave(3 + wave);
        Tones.play(waveSound);
        System.out.println("rocks: wave " + wave);
    }

    private void steer() {
        if (Keyboard.isKeyDown(Keyboard.KEY_LEFT) || Keyboard.isKeyDown(Keyboard.KEY_A)) {
            angle -= TURN;
        }
        if (Keyboard.isKeyDown(Keyboard.KEY_RIGHT) || Keyboard.isKeyDown(Keyboard.KEY_D)) {
            angle += TURN;
        }
        thrusting = Keyboard.isKeyDown(Keyboard.KEY_UP) || Keyboard.isKeyDown(Keyboard.KEY_W);
        if (thrusting) {
            shipDx += (float) Math.cos(angle) * THRUST;
            shipDy += (float) Math.sin(angle) * THRUST;
            if (clock % 2 == 0) {
                sparks.burst(shipX - (float) Math.cos(angle) * 10.0f,
                        shipY - (float) Math.sin(angle) * 10.0f, 1, 1.5f, 1.0f, 0.6f, 0.2f);
            }
        }
        shipDx *= DRAG;
        shipDy *= DRAG;
        shipX = wrap(shipX + shipDx, Screen.WIDTH);
        shipY = wrap(shipY + shipDy, Screen.HEIGHT);
        if (safe > 0) {
            safe--;
        }
        if (reload > 0) {
            reload--;
        }
        if (Keyboard.isKeyDown(Keyboard.KEY_SPACE) && reload == 0 && shots.size() < MAX_SHOTS) {
            float cos = (float) Math.cos(angle);
            float sin = (float) Math.sin(angle);
            shots.add(new float[] {shipX + cos * 12.0f, shipY + sin * 12.0f,
                    cos * SHOT_SPEED + shipDx, sin * SHOT_SPEED + shipDy, SHOT_LIFE});
            reload = SHOT_GAP;
            Tones.play(shotSound);
        }
        if (safe == 0) {
            for (Rock rock : rocks) {
                double reach = RADII[rock.size] * 0.8f + SHIP_RADIUS;
                if (Math.hypot(rock.x - shipX, rock.y - shipY) < reach) {
                    crash();
                    return;
                }
            }
        }
    }

    private void moveRocks() {
        for (Rock rock : rocks) {
            rock.x = wrap(rock.x + rock.dx, Screen.WIDTH);
            rock.y = wrap(rock.y + rock.dy, Screen.HEIGHT);
            rock.spin += rock.turn;
        }
    }

    private void moveShots() {
        for (int at = shots.size() - 1; at >= 0; at--) {
            float[] shot = shots.get(at);
            shot[0] = wrap(shot[0] + shot[2], Screen.WIDTH);
            shot[1] = wrap(shot[1] + shot[3], Screen.HEIGHT);
            if (--shot[4] <= 0 || hitRock(shot[0], shot[1])) {
                shots.remove(at);
            }
        }
    }

    private boolean hitRock(float x, float y) {
        for (int at = 0; at < rocks.size(); at++) {
            Rock rock = rocks.get(at);
            if (Math.hypot(rock.x - x, rock.y - y) > RADII[rock.size]) {
                continue;
            }
            rocks.remove(at);
            score += POINTS[rock.size];
            Tones.play(rock.size == 3 ? bigBang : smallBang);
            Screen.shake(rock.size * 2.0f);
            sparks.burst(rock.x, rock.y, 10 + rock.size * 8, 1.5f + rock.size, 0.85f, 0.8f, 0.7f);
            if (rock.size > 1) {
                rocks.add(rock(rock.x, rock.y, rock.size - 1));
                rocks.add(rock(rock.x, rock.y, rock.size - 1));
            }
            return true;
        }
        return false;
    }

    private void crash() {
        lives--;
        Tones.play(crashSound);
        Tones.play(bigBang);
        Screen.shake(14.0f);
        sparks.burst(shipX, shipY, 70, 4.5f, 1.0f, 0.75f, 0.35f);
        thrusting = false;
        System.out.println("rocks: ship lost, " + lives + " left");
        if (lives > 0) {
            respawn = 90;
            shipX = -100.0f;
            return;
        }
        state = OVER;
        shipX = -100.0f;
        newBest = score > best;
        record(score);
        System.out.println("rocks: over, score " + score);
    }

    private static float wrap(float value, float limit) {
        if (value < 0.0f) {
            return value + limit;
        }
        return value >= limit ? value - limit : value;
    }

    @Override
    protected void draw() {
        Screen.begin(0.02f, 0.02f, 0.05f);
        for (int at = 0; at < stars.length; at += 3) {
            float twinkle = 0.25f + 0.35f * stars[at + 2]
                    + 0.15f * (float) Math.sin(clock * 0.05 + at);
            Screen.color(0.8f, 0.85f, 1.0f, twinkle);
            Screen.rect(stars[at], stars[at + 1], 1.5f, 1.5f);
        }
        for (Rock rock : rocks) {
            drawRock(rock);
        }
        Screen.color(1.0f, 0.95f, 0.7f, 1.0f);
        for (float[] shot : shots) {
            Screen.rect(shot[0] - 1.5f, shot[1] - 1.5f, 3.0f, 3.0f);
        }
        if (state == PLAYING && respawn == 0 && (safe == 0 || (clock / 5) % 2 == 0)) {
            drawShip(shipX, shipY, angle, 1.0f, thrusting);
        }
        sparks.draw();
        drawHud();
        Screen.end();
    }

    private void drawRock(Rock rock) {
        int corners = rock.shape.length;
        Screen.color(0.75f, 0.72f, 0.68f, 1.0f);
        for (int corner = 0; corner < corners; corner++) {
            int next = (corner + 1) % corners;
            double from = rock.spin + corner * Math.PI * 2.0 / corners;
            double to = rock.spin + next * Math.PI * 2.0 / corners;
            Screen.line(rock.x + (float) Math.cos(from) * rock.shape[corner],
                    rock.y + (float) Math.sin(from) * rock.shape[corner],
                    rock.x + (float) Math.cos(to) * rock.shape[next],
                    rock.y + (float) Math.sin(to) * rock.shape[next], 2.0f);
        }
    }

    private void drawShip(float x, float y, float facing, float scale, boolean flame) {
        float[] points = {12.0f, 0.0f, -8.0f, 7.0f, -4.0f, 0.0f, -8.0f, -7.0f};
        float cos = (float) Math.cos(facing) * scale;
        float sin = (float) Math.sin(facing) * scale;
        Screen.color(0.55f, 0.9f, 1.0f, 1.0f);
        for (int at = 0; at < points.length; at += 2) {
            int next = (at + 2) % points.length;
            Screen.line(x + points[at] * cos - points[at + 1] * sin,
                    y + points[at] * sin + points[at + 1] * cos,
                    x + points[next] * cos - points[next + 1] * sin,
                    y + points[next] * sin + points[next + 1] * cos, 2.0f);
        }
        if (flame && clock % 4 < 2) {
            float tail = -14.0f - random.nextFloat() * 4.0f;
            Screen.color(1.0f, 0.6f, 0.2f, 1.0f);
            Screen.line(x - 5.0f * cos - 3.0f * sin, y - 5.0f * sin + 3.0f * cos,
                    x + tail * cos, y + tail * sin, 2.0f);
            Screen.line(x - 5.0f * cos + 3.0f * sin, y - 5.0f * sin - 3.0f * cos,
                    x + tail * cos, y + tail * sin, 2.0f);
        }
    }

    private void drawHud() {
        Screen.color(0.95f, 0.95f, 0.9f, 1.0f);
        Screen.text(Integer.toString(score), 12.0f, 12.0f, 3.0f);
        for (int life = 0; life < lives && state != READY; life++) {
            drawShip(Screen.WIDTH - 20.0f - life * 20.0f, 22.0f, (float) -Math.PI / 2.0f, 0.7f,
                    false);
        }
        String kept = "BEST " + Math.max(best, score);
        Screen.color(0.6f, 0.65f, 0.7f, 1.0f);
        Screen.centered(kept, 14.0f, 2.0f);

        if (state == READY) {
            Screen.color(0.95f, 0.95f, 0.9f, 1.0f);
            Screen.centered("ROCKS", 120.0f, 8.0f);
            Screen.color(0.6f, 0.65f, 0.7f, (clock / 30) % 2 == 0 ? 1.0f : 0.5f);
            Screen.centered("SPACE TO START", 190.0f, 2.0f);
            Screen.color(0.6f, 0.65f, 0.7f, 1.0f);
            Screen.centered("ARROWS TO FLY - SPACE TO FIRE", 215.0f, 2.0f);
        } else if (state == OVER) {
            Screen.color(0.95f, 0.95f, 0.9f, 1.0f);
            Screen.centered(newBest ? "NEW BEST!" : "GAME OVER", 140.0f, 5.0f);
            Screen.color(0.6f, 0.65f, 0.7f, (clock / 30) % 2 == 0 ? 1.0f : 0.5f);
            Screen.centered("SPACE TO PLAY AGAIN", 190.0f, 2.0f);
        } else if (waveBanner > 0 && (waveBanner > 30 || (clock / 4) % 2 == 0)) {
            Screen.color(0.55f, 0.9f, 1.0f, 1.0f);
            Screen.centered("WAVE " + wave, 150.0f, 5.0f);
        }
    }
}
