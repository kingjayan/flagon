package dev.jayanpatel.flagon.platform.display;

import dev.jayanpatel.flagon.platform.graphics.GraphicsDevice;
import dev.jayanpatel.flagon.platform.input.InputSource;

public interface DisplaySurface {
    int width();

    int height();

    void setTitle(String title);

    void setSize(int width, int height);

    boolean isFullscreen();

    boolean setFullscreen(boolean fullscreen);

    boolean isFocused();

    boolean isVisible();

    boolean isCloseRequested();

    void requestClose();

    GraphicsDevice graphics();

    InputSource input();

    void present();

    // returns when the next frame is due, showing the last one again
    default void waitForFrame() {
        present();
    }

    void destroy();
}
