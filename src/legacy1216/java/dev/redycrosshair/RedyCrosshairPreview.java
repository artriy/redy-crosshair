package dev.redycrosshair;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.ResourceLocation;

final class RedyCrosshairPreview {
    private static final ResourceLocation CROSSHAIR = ResourceLocation.fromNamespaceAndPath("minecraft", "hud/crosshair");
    private static final ResourceLocation INDICATOR = ResourceLocation.fromNamespaceAndPath("redycrosshair", "crosshair_indicator");

    private RedyCrosshairPreview() {
    }

    static void drawCrosshair(GuiGraphics graphics, int x, int y, int size, CrosshairLook look) {
        graphics.nextStratum();
        RenderPipeline pipeline = look.solid() ? RenderPipelines.GUI_TEXTURED : RenderPipelines.CROSSHAIR;
        graphics.blitSprite(pipeline, CROSSHAIR, x, y, size, size, look.crosshairArgb());
        if (look.brackets()) {
            graphics.blitSprite(pipeline, INDICATOR, x, y, size, size, look.bracketArgb());
        }
    }
}
