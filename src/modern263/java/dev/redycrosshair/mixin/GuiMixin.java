package dev.redycrosshair.mixin;

import com.mojang.blaze3d.platform.Window;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.redycrosshair.RedyCrosshairConfig;
import dev.redycrosshair.RedyCrosshairTargeting;
import dev.redycrosshair.TrueCenter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

@Mixin(Hud.class)
abstract class GuiMixin {
    private static final Identifier REDYCROSSHAIR_INDICATOR = Identifier.fromNamespaceAndPath(
        "redycrosshair",
        "crosshair_indicator"
    );

    @Shadow @Final private Minecraft minecraft;

    @WrapOperation(
        method = "extractCrosshair",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V",
            ordinal = 0
        ),
        require = 0
    )
    private void redycrosshair$tintAttackableTarget(
        GuiGraphicsExtractor graphics,
        RenderPipeline pipeline,
        Identifier sprite,
        int x,
        int y,
        int width,
        int height,
        Operation<Void> original
    ) {
        boolean trueCenter = RedyCrosshairConfig.shouldUseTrueCenter();
        if (trueCenter) {
            Window window = this.minecraft.getWindow();
            int guiScale = window.getGuiScale();
            graphics.pose().pushMatrix();
            graphics.pose().translate(
                TrueCenter.offset(window.getWidth(), guiScale, x, width),
                TrueCenter.offset(window.getHeight(), guiScale, y, height)
            );
        }
        Entity target = RedyCrosshairTargeting.attackableTarget(this.minecraft);
        boolean redyActive = target != null;
        boolean criticalHit = redyActive
            && RedyCrosshairConfig.critColorEnabled()
            && !this.minecraft.player.getMainHandItem().has(DataComponents.PIERCING_WEAPON)
            && !this.minecraft.player.cannotAttackWithItem(this.minecraft.player.getMainHandItem(), 0)
            && RedyCrosshairTargeting.canCriticalHit(this.minecraft, target);
        int crosshairArgb = redyActive ? RedyCrosshairConfig.hudArgb(criticalHit, false) : RedyCrosshairConfig.OFF;
        int bracketsArgb = redyActive ? RedyCrosshairConfig.hudArgb(criticalHit, true) : RedyCrosshairConfig.OFF;
        RenderPipeline selectedPipeline = RedyCrosshairConfig.shouldDisableBlending(redyActive)
            ? RenderPipelines.GUI_TEXTURED
            : pipeline;
        if (crosshairArgb == RedyCrosshairConfig.OFF) {
            original.call(graphics, selectedPipeline, sprite, x, y, width, height);
        } else {
            graphics.blitSprite(selectedPipeline, sprite, x, y, width, height, crosshairArgb);
        }
        if (bracketsArgb != RedyCrosshairConfig.OFF) {
            graphics.blitSprite(selectedPipeline, REDYCROSSHAIR_INDICATOR, x + (width - 15) / 2, y + (height - 15) / 2, 15, 15, bracketsArgb);
        }
        if (trueCenter) {
            graphics.pose().popMatrix();
        }
    }

}
