package dev.redycrosshair;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class RedyCrosshairPreview {
    public static final int SPRITE_SIZE = 15;
    private static final Identifier CROSSHAIR = Identifier.fromNamespaceAndPath("minecraft", "hud/crosshair");
    private static final Identifier INDICATOR = Identifier.fromNamespaceAndPath("redycrosshair", "crosshair_indicator");

    private RedyCrosshairPreview() {
    }

    static void drawCrosshair(GuiGraphicsExtractor graphics, int x, int y, int scale, CrosshairLook look) {
        RenderPipeline pipeline = look.solid() ? RenderPipelines.GUI_TEXTURED : RenderPipelines.CROSSHAIR;
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(scale, scale);
        graphics.blitSprite(pipeline, CROSSHAIR, 0, 0, SPRITE_SIZE, SPRITE_SIZE, look.crosshairArgb());
        if (look.brackets()) {
            graphics.blitSprite(pipeline, INDICATOR, 0, 0, SPRITE_SIZE, SPRITE_SIZE, look.bracketArgb());
        }
        graphics.pose().popMatrix();
    }

    static void drawIcon(GuiGraphicsExtractor graphics, int x, int y, boolean brackets, int argb) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, brackets ? INDICATOR : CROSSHAIR, x, y, SPRITE_SIZE, SPRITE_SIZE, argb);
    }
}
