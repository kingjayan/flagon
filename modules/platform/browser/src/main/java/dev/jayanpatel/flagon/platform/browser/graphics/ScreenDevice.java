package dev.jayanpatel.flagon.platform.browser.graphics;

import dev.jayanpatel.flagon.platform.graphics.GraphicsDevice;

// a device that draws into an offscreen back buffer and shows it on present
public interface ScreenDevice extends GraphicsDevice {
    void resizeScreen();

    void presentScreen();
}
