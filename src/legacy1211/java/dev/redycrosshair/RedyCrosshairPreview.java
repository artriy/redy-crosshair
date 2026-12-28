package dev.redycrosshair;

import net.minecraft.client.gui.GuiGraphics;

final class RedyCrosshairPreview {
    private RedyCrosshairPreview() {
    }

    static void drawCrosshair(GuiGraphics graphics, int x, int y, int size, CrosshairLook look) {
        try (var canvas = MinecraftCrosshairCanvas.begin(graphics, false)) {
            CrosshairRenderer.preview(canvas, x, y, size, look);
        }
    }
}
