package com.jibben.dontsurfthroughcutscenes;

import com.wynntils.models.worlds.event.WorldStateEvent;
import com.wynntils.models.worlds.type.WorldState;
import net.neoforged.bus.api.BusBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.*;

class PerspectiveLockTest implements PerspectiveLock.Camera {
    enum View { FIRST, BACK, FRONT, SHOULDER }

    private View view = View.SHOULDER;
    private int captures;
    private int restores;
    private final PerspectiveLock lock = new PerspectiveLock(this);

    @Override
    public Runnable captureRestoreAction() {
        captures++;
        View saved = view;
        return () -> {
            assertFalse(lock.active());
            restores++;
            view = saved;
        };
    }

    @Override
    public void ensureFirstPerson() {
        view = View.FIRST;
    }

    @ParameterizedTest
    @EnumSource(View.class)
    void selectionPreservesEachViewWithEitherWynntilsSetting(View original) {
        for (boolean block : new boolean[]{true, false}) {
            view = original;
            var bus = BusBuilder.builder().build();
            if (block) {
                // Simulate the normal-priority handler registering before DSTC.
                bus.addListener(WorldStateEvent.class, event -> {
                    if (event.getNewState() == WorldState.CHARACTER_SELECTION) view = View.FIRST;
                });
            }
            bus.register(new WynntilsSelection(lock));
            bus.post(change(WorldState.WORLD, WorldState.CHARACTER_SELECTION));
            assertEquals(View.FIRST, view);
            bus.post(change(WorldState.CHARACTER_SELECTION, WorldState.CHARACTER_SELECTION));
            bus.post(change(WorldState.CHARACTER_SELECTION, WorldState.INTERIM));
            view = View.FRONT; // Another mod attempted a camera change
            lock.tick(false);
            assertEquals(View.FIRST, view);
            bus.post(change(WorldState.INTERIM, WorldState.WORLD));
            lock.tick(false);
            assertEquals(original, view);
        }
        assertEquals(2, captures);
        assertEquals(2, restores);
    }

    private static WorldStateEvent change(WorldState from, WorldState to) {
        return new WorldStateEvent(to, from, "", false);
    }

    @Test
    void selectionToSpectatorHasNoIntermediateRestore() {
        lock.beginSelection();
        lock.endSelection();
        lock.tick(true);
        assertEquals(View.FIRST, view);
        assertEquals(0, restores);
        lock.tick(false);
        assertEquals(View.SHOULDER, view);
        assertEquals(1, captures);
    }

    @Test
    void spectatorToSelectionKeepsSnapshot() {
        lock.tick(true);
        lock.beginSelection();
        lock.tick(false);
        assertEquals(View.FIRST, view);
        lock.endSelection();
        lock.tick(false);
        assertEquals(View.SHOULDER, view);
        assertEquals(1, restores);
    }

    @Test
    void standaloneCutscenesRespectManualChanges() {
        for (View original : View.values()) {
            view = original;
            lock.tick(false);
            lock.tick(true);
            lock.tick(true);
            assertEquals(View.FIRST, view);
            lock.tick(false);
            assertEquals(original, view);
        }
        assertEquals(View.values().length, restores);
    }

    @Test
    void disconnectClearsBothReasonsAndRestoresOnlyOnce() {
        lock.beginSelection();
        lock.tick(true);
        lock.release();
        lock.release();
        assertEquals(View.SHOULDER, view);
        assertEquals(1, restores);
        view = View.FIRST;
        lock.tick(false);
        assertFalse(lock.active());
        assertEquals(View.FIRST, view);
    }
}
