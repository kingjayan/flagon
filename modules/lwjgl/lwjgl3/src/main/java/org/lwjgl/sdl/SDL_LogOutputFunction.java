package org.lwjgl.sdl;

import org.lwjgl.system.Callback;

public abstract class SDL_LogOutputFunction extends Callback implements SDL_LogOutputFunctionI {

    protected SDL_LogOutputFunction() {
    }

    public static SDL_LogOutputFunction create(SDL_LogOutputFunctionI delegate) {
        return delegate instanceof SDL_LogOutputFunction already ? already
                : new SDL_LogOutputFunction() {
                    @Override
                    public void invoke(long userdata, int category, int priority,
                                       long message) {
                        delegate.invoke(userdata, category, priority, message);
                    }
                };
    }
}
