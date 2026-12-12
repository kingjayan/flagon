package org.example.arcade;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public final class Best {
    private static final File HOME = new File("/flagon");

    private Best() {
    }

    public static int read(String game) {
        File saved = file(game);
        if (!saved.isFile()) {
            return 0;
        }
        try (InputStream in = new FileInputStream(saved)) {
            byte[] read = new byte[16];
            int count = in.read(read);
            return count <= 0 ? 0
                    : Integer.parseInt(new String(read, 0, count, StandardCharsets.UTF_8).trim());
        } catch (IOException | NumberFormatException unreadable) {
            return 0;
        }
    }

    public static void save(String game, int score) {
        if (!HOME.isDirectory() && !HOME.mkdir()) {
            System.out.println(game + ": nowhere to save a best score");
            return;
        }
        try (OutputStream out = new FileOutputStream(file(game))) {
            out.write(Integer.toString(score).getBytes(StandardCharsets.UTF_8));
            System.out.println(game + ": saved best " + score);
        } catch (IOException failed) {
            System.out.println(game + ": could not save a best score: " + failed.getMessage());
        }
    }

    private static File file(String game) {
        return new File(HOME, game + "-best.txt");
    }
}
