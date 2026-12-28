package dev.redycrosshair.mixin;

import dev.redycrosshair.RedyCrosshairTargeting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
abstract class PlayerMixin {
    @Inject(method = "attack", at = @At("HEAD"))
    private void redycrosshair$beforeAttack(Entity target, CallbackInfo ci) {
        if ((Object)this instanceof LocalPlayer player) {
            RedyCrosshairTargeting.beforeAttack(player, target);
        }
    }
}
