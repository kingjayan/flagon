package dev.jayanpatel.flagon.platform;

import dev.jayanpatel.flagon.platform.audio.AudioDevice;
import dev.jayanpatel.flagon.platform.display.DisplaySurface;
import dev.jayanpatel.flagon.platform.fs.FileStore;
import dev.jayanpatel.flagon.platform.graphics.Drawing;
import dev.jayanpatel.flagon.platform.graphics.WebGpu;
import dev.jayanpatel.flagon.platform.net.Fetch;
import dev.jayanpatel.flagon.platform.net.Network;
import dev.jayanpatel.flagon.platform.workers.Workers;

public interface Platform {
    String name();

    Clock clock();

    ConsoleSink console();

    RuntimeHost host();

    FileStore files();

    AudioDevice audio();

    Network network();

    default Fetch fetch() {
        return Fetch.unavailable(name() + " cannot send http requests for java.net.http");
    }

    default Drawing drawing() {
        return Drawing.unavailable(name() + " has no 2d canvas for java.awt");
    }

    default Workers workers() {
        return Workers.unavailable(name() + " cannot start bundle workers");
    }

    // the webgpu device vulkan runs on, or null
    default WebGpu webgpu() {
        return null;
    }

    boolean hasDisplay();

    DisplaySurface display(int width, int height, String title);
}
