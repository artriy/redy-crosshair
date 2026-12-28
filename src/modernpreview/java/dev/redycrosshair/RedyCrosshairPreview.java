package dev.redycrosshair;

import net.minecraft.client.gui.GuiGraphicsExtractor;

final class RedyCrosshairPreview {
    private RedyCrosshairPreview() {
    }

    static void drawCrosshair(GuiGraphicsExtractor graphics, int x, int y, int size, CrosshairLook look) {
        graphics.nextStratum();
        try (var canvas = MinecraftCrosshairCanvas.begin(graphics)) {
            CrosshairRenderer.preview(canvas, x, y, size, look);
        }
    }
}
