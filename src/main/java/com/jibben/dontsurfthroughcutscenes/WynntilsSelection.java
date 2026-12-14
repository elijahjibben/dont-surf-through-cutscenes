package com.jibben.dontsurfthroughcutscenes;

import com.wynntils.core.WynntilsMod;
import com.wynntils.models.worlds.event.WorldStateEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;

public final class WynntilsSelection {
    private final PerspectiveLock lock;

    WynntilsSelection(PerspectiveLock lock) {
        this.lock = lock;
    }

    static void register(PerspectiveLock lock) {
        WynntilsMod.registerEventListener(new WynntilsSelection(lock));
    }

    // Capture before CharacterSelectionUtilitiesFeature can force first person.
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onWorldStateChange(WorldStateEvent event) {
        switch (event.getNewState()) {
            case CHARACTER_SELECTION -> lock.beginSelection();
            case WORLD, HUB -> lock.endSelection();
            default -> { /* Keep the snapshot through intermediate loading states. */ }
        }
    }
}
