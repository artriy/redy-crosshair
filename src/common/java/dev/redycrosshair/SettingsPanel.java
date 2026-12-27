package dev.redycrosshair;

import java.awt.image.BufferedImage;

import static dev.redycrosshair.RedyCrosshairConfig.*;

final class SettingsPanel {
    static final int WIDTH = 880;
    static final int HEIGHT = 776;
    static final int ORIGIN_X = 160;
    static final int ORIGIN_Y = 36;
    final int left;
    final int top;
    final int width;
    final int height;
    final int spriteSize;
    final int previewY;
    final CrosshairLook[] previews = new CrosshairLook[3];
    final SettingsTexture texture;
    final BufferedImage image;
    SettingsControl hovered;
    SettingsControl focused;

    SettingsPanel(int screenWidth, int screenHeight, double guiScale) {
        double scale = Math.min(2.0 / guiScale, Math.min(screenWidth / 928.0, screenHeight / 848.0));
        width = (int)Math.round(WIDTH * scale);
        height = (int)Math.round(HEIGHT * scale);
        left = (screenWidth - width) / 2;
        top = (screenHeight - height) / 2;
        spriteSize = (int)Math.round(60 * scale);
        previewY = y(218) - spriteSize / 2;
        image = new BufferedImage((int)Math.round(width * guiScale), (int)Math.round(height * guiScale), BufferedImage.TYPE_INT_ARGB);
        texture = new SettingsTexture(image.getWidth(), image.getHeight());
    }

    int x(int designX) {
        return left + Math.round((designX - ORIGIN_X) * width / (float)WIDTH);
    }

    int y(int designY) {
        return top + Math.round((designY - ORIGIN_Y) * height / (float)HEIGHT);
    }

    int previewX(int index) {
        return x(328 + index * 272) - spriteSize / 2;
    }

    void refreshPreviews() {
        previews[0] = shouldDisableBlending(false) ? new CrosshairLook(-1, false, -1, true) : CrosshairLook.VANILLA;
        previews[1] = enabled() ? look(false) : CrosshairLook.VANILLA;
        previews[2] = enabled() && critColorEnabled() ? look(true) : previews[1];
    }

    private static CrosshairLook look(boolean critical) {
        int center = hudArgb(critical, false);
        int brackets = hudArgb(critical, true);
        return new CrosshairLook(center == OFF ? -1 : center, brackets != OFF, brackets, shouldDisableBlending(true));
    }
}
