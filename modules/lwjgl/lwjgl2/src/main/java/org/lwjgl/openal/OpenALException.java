package org.lwjgl.openal;

import org.lwjgl.LWJGLException;

public class OpenALException extends RuntimeException {
    public OpenALException(String message) {
        super(message);
    }

    public OpenALException(LWJGLException cause) {
        super(cause);
    }
}
