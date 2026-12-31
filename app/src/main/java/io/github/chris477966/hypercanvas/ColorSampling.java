package io.github.chris477966.hypercanvas;

/** Owned by the renderer thread. At most one outstanding copy per scene. */
final class ColorSampling {
    private int attempts;
    private long next;
    private boolean pending, done;

    boolean start(long now, boolean home) {
        if (done || pending || attempts >= 3) return false;
        if (!home) { next = 0; return false; }
        if (next == 0) next = now + 250;
        if (now < next) return false;
        attempts++;
        pending = true;
        return true;
    }

    void finish(long now, boolean success) {
        pending = false;
        done = success;
        next = now + 500;
    }
}
