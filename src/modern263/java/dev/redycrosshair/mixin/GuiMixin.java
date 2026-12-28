package dev.redycrosshair.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.redycrosshair.CrosshairRenderer;
import dev.redycrosshair.MinecraftCrosshairCanvas;
import dev.redycrosshair.RedyCrosshairConfig;
import dev.redycrosshair.TrueCenter;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin(Hud.class)
abstract class GuiMixin {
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
    private void redycrosshair$drawCrosshair(
        GuiGraphicsExtractor graphics,
        RenderPipeline pipeline,
        Identifier sprite,
        int x,
        int y,
        int width,
        int height,
        Operation<Void> original
    ) {
        if (!RedyCrosshairConfig.enabled()) {
            original.call(graphics, pipeline, sprite, x, y, width, height);
            return;
        }
        boolean trueCenter = RedyCrosshairConfig.shouldUseTrueCenter();
        if (trueCenter) {
            graphics.pose().pushMatrix();
        }
        try (var canvas = MinecraftCrosshairCanvas.begin(graphics)) {
            if (trueCenter) {
                var window = this.minecraft.getWindow();
                int guiScale = window.getGuiScale();
                graphics.pose().translate(
                    TrueCenter.offset(window.getWidth(), guiScale, x, width),
                    TrueCenter.offset(window.getHeight(), guiScale, y, height)
                );
            }
            CrosshairRenderer.hud(canvas, this.minecraft, x, y, width);
        } finally {
            if (trueCenter) {
                graphics.pose().popMatrix();
            }
        }
    }

    @ModifyExpressionValue(
        method = "extractCrosshair",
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
