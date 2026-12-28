package dev.redycrosshair.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.redycrosshair.CrosshairRenderer;
import dev.redycrosshair.MinecraftCrosshairCanvas;
import dev.redycrosshair.RedyCrosshairConfig;
import dev.redycrosshair.TrueCenter;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

import java.util.function.Function;

@Mixin(Gui.class)
abstract class GuiMixin {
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
    private void redycrosshair$drawCrosshair(
        GuiGraphics graphics,
        Function<ResourceLocation, RenderType> renderType,
        ResourceLocation sprite,
        int x,
        int y,
        int width,
        int height,
        Operation<Void> original
    ) {
        if (!RedyCrosshairConfig.enabled()) {
            original.call(graphics, renderType, sprite, x, y, width, height);
            return;
        }
        boolean trueCenter = RedyCrosshairConfig.shouldUseTrueCenter();
        if (trueCenter) {
            graphics.pose().pushPose();
        }
        try (var canvas = MinecraftCrosshairCanvas.begin(graphics)) {
            if (trueCenter) {
                var window = this.minecraft.getWindow();
                int guiScale = (int)window.getGuiScale();
                graphics.pose().translate(
                    TrueCenter.offset(window.getWidth(), guiScale, x, width),
                    TrueCenter.offset(window.getHeight(), guiScale, y, height), 0.0F
                );
            }
            CrosshairRenderer.hud(canvas, this.minecraft, x, y, width);
        } finally {
            if (trueCenter) {
                graphics.pose().popPose();
            }
        }
    }

    @ModifyExpressionValue(
        method = "renderCrosshair",
        slice = @Slice(from = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/Options;attackIndicator()Lnet/minecraft/client/OptionInstance;"
        )),
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;", ordinal = 0),
        require = 0
    )
    private Object redycrosshair$attackIndicator(Object status) {
        return status == AttackIndicatorStatus.CROSSHAIR && CrosshairRenderer.replaceIndicator(this.minecraft)
            ? AttackIndicatorStatus.OFF
            : status;
    }
}
