package com.jibben.dontsurfthroughcutscenes;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.CameraType;
import net.minecraft.world.level.GameType;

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
                while (client.options.keyTogglePerspective.consumeClick()) {}
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.gameMode == null) return;
            lock.tick(client.gameMode.getPlayerMode() == GameType.SPECTATOR);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> lock.release());
    }

    private static final class VanillaCamera implements PerspectiveLock.Camera {
        @Override
        public Runnable captureRestoreAction() {
            var options = Minecraft.getInstance().options;
            CameraType saved = options.getCameraType();
            return () -> options.setCameraType(saved);
        }

        @Override
        public void ensureFirstPerson() {
            var options = Minecraft.getInstance().options;
            if (options.getCameraType() != CameraType.FIRST_PERSON) {
                options.setCameraType(CameraType.FIRST_PERSON);
            }
        }
    }
}
