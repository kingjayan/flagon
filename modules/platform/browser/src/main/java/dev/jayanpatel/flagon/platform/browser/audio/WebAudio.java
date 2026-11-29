package dev.jayanpatel.flagon.platform.browser.audio;

import org.teavm.jso.JSBody;

final class WebAudio {
    private WebAudio() {
    }

    @JSBody(script = "return typeof AudioContext !== 'undefined';")
    static native boolean isAvailable();
}
