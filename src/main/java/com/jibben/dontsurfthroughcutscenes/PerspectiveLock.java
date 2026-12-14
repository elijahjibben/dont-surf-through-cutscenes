package com.jibben.dontsurfthroughcutscenes;

/** One snapshot covers any overlapping sequence of selection and spectator mode. */
final class PerspectiveLock {
    interface Camera {
        Runnable captureRestoreAction();
        void ensureFirstPerson();
    }

    private final Camera camera;
    private boolean selecting;
    private Runnable restore;

    PerspectiveLock(Camera camera) {
        this.camera = camera;
    }

    boolean active() {
        return restore != null;
    }

    void beginSelection() {
        selecting = true;
        lock();
    }

    void endSelection() {
        // Wait for the next tick to sample spectator mode before restoring.
        selecting = false;
    }

    void tick(boolean spectator) {
        if (selecting || spectator) {
            lock();
        } else {
            release();
        }
    }

    private void lock() {
        if (!active()) restore = camera.captureRestoreAction();
        camera.ensureFirstPerson();
    }

    void release() {
        selecting = false;
        Runnable action = restore;
        restore = null;
        if (action != null) action.run();
    }
}
