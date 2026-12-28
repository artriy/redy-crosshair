package dev.redycrosshair;

import java.awt.image.BufferedImage;

import static dev.redycrosshair.CrosshairLook.*;
import static dev.redycrosshair.SettingsControl.Page;

final class SettingsPanel {
    static final int WIDTH = 880;
    static final int HEIGHT = 776;
    static final int ORIGIN_X = 160;
    static final int ORIGIN_Y = 36;
    final int left;
    final int top;
    final int width;
    final int height;
    private final int baseSize;
    int spriteSize;
    int previewY;
    final CrosshairLook[] previews = new CrosshairLook[3];
    final SettingsTexture texture;
    final BufferedImage image;
    SettingsControl hovered;
    SettingsControl focused;
    Page page;
    boolean binding;
    String status;

    SettingsPanel(int screenWidth, int screenHeight, double guiScale) {
        double scale = Math.min(2.0 / guiScale, Math.min(screenWidth / 928.0, screenHeight / 848.0));
        width = (int)Math.round(WIDTH * scale);
        height = (int)Math.round(HEIGHT * scale);
        left = (screenWidth - width) / 2;
        top = (screenHeight - height) / 2;
        baseSize = (int)Math.round(60 * scale);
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
        previews[0] = page == Page.COMBAT ? RECHARGING : NORMAL;
        previews[1] = TARGET;
        previews[2] = switch (page) {
            case TARGETS -> BLOCKING;
            case COMBAT -> READY;
            default -> CRITICAL;
        };
        spriteSize = CrosshairRenderer.previewSize(baseSize, y(289) - y(235), previews);
        previewY = y(235) - spriteSize / 2;
    }
}
