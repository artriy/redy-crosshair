package dev.redycrosshair.mixin;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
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
        boolean disableBlending = RedyCrosshairConfig.shouldDisableBlending(redyActive);
        if (redyActive || disableBlending) {
            graphics.flush();
        }
        if (disableBlending) {
            RenderSystem.defaultBlendFunc();
        }
        if (crosshairArgb != RedyCrosshairConfig.OFF) {
            setShaderColor(crosshairArgb);
        }
        original.call(graphics, renderType, sprite, x, y, width, height);
        if (redyActive || disableBlending) {
            graphics.flush();
        }
        if (crosshairArgb != RedyCrosshairConfig.OFF) {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
        if (bracketsArgb != RedyCrosshairConfig.OFF) {
            setShaderColor(bracketsArgb);
            graphics.blitSprite(renderType, REDYCROSSHAIR_INDICATOR, x + (width - 15) / 2, y + (height - 15) / 2, 15, 15);
            graphics.flush();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
        if (disableBlending) {
            RenderSystem.blendFuncSeparate(
                GlStateManager.SourceFactor.ONE_MINUS_DST_COLOR,
                GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR,
                GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO
            );
        }
        if (trueCenter) {
            graphics.pose().popPose();
        }
    }

    private static void setShaderColor(int argb) {
        RenderSystem.setShaderColor(((argb >> 16) & 0xFF) / 255.0F, ((argb >> 8) & 0xFF) / 255.0F, (argb & 0xFF) / 255.0F, 1.0F);
    }

}
