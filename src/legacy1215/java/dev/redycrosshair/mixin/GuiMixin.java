package dev.redycrosshair.mixin;

import dev.redycrosshair.RedyCrosshairConfig;
import dev.redycrosshair.RedyCrosshairTargeting;
import dev.redycrosshair.TrueCenter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import java.util.function.Function;

@Mixin(Gui.class)
abstract class GuiMixin {
    private static final ResourceLocation REDYCROSSHAIR_INDICATOR = ResourceLocation.fromNamespaceAndPath(
        "redycrosshair",
        "crosshair_indicator"
    );

    @Shadow @Final private Minecraft minecraft;

    @WrapOperation(
        method = "renderCrosshair",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Ljava/util/function/Function;Lnet/minecraft/resources/ResourceLocation;IIII)V",
            ordinal = 0
        ),
        require = 0
    )
    private void redycrosshair$tintAttackableTarget(
        GuiGraphics graphics,
        Function<ResourceLocation, RenderType> renderType,
        ResourceLocation sprite,
        int x,
        int y,
        int width,
        int height,
        Operation<Void> original
    ) {
        boolean trueCenter = RedyCrosshairConfig.shouldUseTrueCenter();
        if (trueCenter) {
            var window = this.minecraft.getWindow();
            int guiScale = (int)window.getGuiScale();
            graphics.pose().pushPose();
            graphics.pose().translate(
                TrueCenter.offset(window.getWidth(), guiScale, x, width),
                TrueCenter.offset(window.getHeight(), guiScale, y, height), 0.0F
            );
        }
        Entity target = RedyCrosshairTargeting.attackableTarget(this.minecraft);
        boolean redyActive = target != null;
        boolean criticalHit = redyActive
            && RedyCrosshairConfig.critColorEnabled()
            && RedyCrosshairTargeting.canCriticalHit(this.minecraft, target);
        int crosshairArgb = redyActive ? RedyCrosshairConfig.hudArgb(criticalHit, false) : RedyCrosshairConfig.OFF;
        int bracketsArgb = redyActive ? RedyCrosshairConfig.hudArgb(criticalHit, true) : RedyCrosshairConfig.OFF;
        Function<ResourceLocation, RenderType> selectedRenderType = RedyCrosshairConfig.shouldDisableBlending(redyActive)
            ? RenderType::guiTextured
            : renderType;
        if (crosshairArgb == RedyCrosshairConfig.OFF) {
            original.call(graphics, selectedRenderType, sprite, x, y, width, height);
        } else {
            graphics.blitSprite(selectedRenderType, sprite, x, y, width, height, crosshairArgb);
        }
        if (bracketsArgb != RedyCrosshairConfig.OFF) {
            graphics.blitSprite(selectedRenderType, REDYCROSSHAIR_INDICATOR, x + (width - 15) / 2, y + (height - 15) / 2, 15, 15, bracketsArgb);
        }
        if (trueCenter) {
            graphics.pose().popPose();
        }
    }

}
