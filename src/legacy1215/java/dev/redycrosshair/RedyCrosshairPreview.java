package dev.redycrosshair;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Function;

final class RedyCrosshairPreview {
    private static final ResourceLocation CROSSHAIR = ResourceLocation.fromNamespaceAndPath("minecraft", "hud/crosshair");
    private static final ResourceLocation INDICATOR = ResourceLocation.fromNamespaceAndPath("redycrosshair", "crosshair_indicator");

    private RedyCrosshairPreview() {
    }

    static void drawCrosshair(GuiGraphics graphics, int x, int y, int size, CrosshairLook look) {
        graphics.flush();
        Function<ResourceLocation, RenderType> renderType = look.solid() ? RenderType::guiTextured : RenderType::crosshair;
        graphics.blitSprite(renderType, CROSSHAIR, x, y, size, size, look.crosshairArgb());
        if (look.brackets()) {
            graphics.blitSprite(renderType, INDICATOR, x, y, size, size, look.bracketArgb());
        }
    }
}
