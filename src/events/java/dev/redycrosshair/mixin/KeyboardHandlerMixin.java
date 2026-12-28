package dev.redycrosshair.mixin;

import dev.redycrosshair.RedyCrosshairTargeting;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
abstract class KeyboardHandlerMixin {
    @Shadow @Final private Minecraft minecraft;

    @Inject(method = "keyPress", at = @At("HEAD"))
    private void redycrosshair$keyPressed(long window, int action, KeyEvent event, CallbackInfo ci) {
        if (window == this.minecraft.getWindow().handle()) {
            RedyCrosshairTargeting.keyEvent(this.minecraft, event.key(), action);
        }
    }
}
