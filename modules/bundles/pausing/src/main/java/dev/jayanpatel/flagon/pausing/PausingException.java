package dev.jayanpatel.flagon.pausing;

final class PausingException extends RuntimeException {
    @Override
    public Throwable fillInStackTrace() {
        try {
            Thread.sleep(0);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
        return this;
    }
}
