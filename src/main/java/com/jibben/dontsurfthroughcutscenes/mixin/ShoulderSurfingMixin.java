package com.jibben.dontsurfthroughcutscenes.mixin;

import com.jibben.dontsurfthroughcutscenes.DontSurfThroughCutscenes;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.github.exopandora.shouldersurfing.client.ShoulderSurfing", remap = false)
abstract class ShoulderSurfingMixin {
    // Shoulder Surfing can change views from its own keybinds or during render.
    // Allow the initial switch to first person, then hold it until release.
    @Inject(method = {
            "togglePerspective()V",
            "changePerspective(Lcom/github/exopandora/shouldersurfing/api/client/Perspective;Z)V"
    }, at = @At("HEAD"), cancellable = true, require = 0)
    private void dstc$holdFirstPerson(CallbackInfo ci) {
        if (DontSurfThroughCutscenes.isLocked()
                && MinecraftClient.getInstance().options.getPerspective().isFirstPerson()) {
            ci.cancel();
        }
    }
}
