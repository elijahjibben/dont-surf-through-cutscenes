package com.jibben.dontsurfthroughcutscenes;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.world.GameMode;

public final class DontSurfThroughCutscenes implements ClientModInitializer {
    private static PerspectiveLock lock;

    public static boolean isLocked() {
        return lock != null && lock.active();
    }

    @Override
    public void onInitializeClient() {
        FabricLoader loader = FabricLoader.getInstance();
        lock = new PerspectiveLock(loader.isModLoaded("shouldersurfing")
                ? new ShoulderCamera() : new VanillaCamera());

        // All client entrypoints (including Wynntils' event bus) are ready here.
        if (loader.isModLoaded("wynntils")) {
            ClientLifecycleEvents.CLIENT_STARTED.register(client -> WynntilsSelection.register(lock));
        }

        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            if (isLocked()) {
                // Discard queued presses before vanilla can cycle or persist a new view.
                while (client.options.togglePerspectiveKey.wasPressed()) {}
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.interactionManager == null) return;
            lock.tick(client.interactionManager.getCurrentGameMode() == GameMode.SPECTATOR);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> lock.release());
    }

    private static final class VanillaCamera implements PerspectiveLock.Camera {
        @Override
        public Runnable captureRestoreAction() {
            var options = MinecraftClient.getInstance().options;
            Perspective saved = options.getPerspective();
            return () -> options.setPerspective(saved);
        }

        @Override
        public void ensureFirstPerson() {
            var options = MinecraftClient.getInstance().options;
            if (options.getPerspective() != Perspective.FIRST_PERSON) {
                options.setPerspective(Perspective.FIRST_PERSON);
            }
        }
    }
}
