package dev.redycrosshair;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

final class RedyCrosshairPreview {
    private static final Identifier CROSSHAIR = Identifier.fromNamespaceAndPath("minecraft", "hud/crosshair");
    private static final Identifier INDICATOR = Identifier.fromNamespaceAndPath("redycrosshair", "crosshair_indicator");

    private RedyCrosshairPreview() {
    }

    static void drawCrosshair(GuiGraphicsExtractor graphics, int x, int y, int size, CrosshairLook look) {
        graphics.nextStratum();
        RenderPipeline pipeline = look.solid() ? RenderPipelines.GUI_TEXTURED : RenderPipelines.CROSSHAIR;
        graphics.blitSprite(pipeline, CROSSHAIR, x, y, size, size, look.crosshairArgb());
        if (look.brackets()) {
            graphics.blitSprite(pipeline, INDICATOR, x, y, size, size, look.bracketArgb());
        }
    }
}
