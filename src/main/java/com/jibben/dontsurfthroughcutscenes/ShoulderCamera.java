package com.jibben.dontsurfthroughcutscenes;

import com.github.exopandora.shouldersurfing.api.client.IShoulderSurfing;
import com.github.exopandora.shouldersurfing.api.client.Perspective;

final class ShoulderCamera implements PerspectiveLock.Camera {
    @Override
    public Runnable captureRestoreAction() {
        var surfing = IShoulderSurfing.getInstance();
        // Leave temporary first person under Shoulder Surfing's control. Its
        // render tick can resume the underlying view once our lock is gone.
        Perspective saved = Perspective.current();
        return () -> {
            if (Perspective.current() != saved) surfing.changePerspective(saved);
        };
    }

    @Override
    public void ensureFirstPerson() {
        if (Perspective.current() != Perspective.FIRST_PERSON) {
            IShoulderSurfing.getInstance().changePerspective(Perspective.FIRST_PERSON);
        }
    }
}
