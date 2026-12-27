package dev.redycrosshair;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.awt.image.BufferedImage;

final class SettingsTexture extends NativeSettingsTexture {
    private final DynamicTexture texture;
    private final Identifier id;

    SettingsTexture(int pixelWidth, int pixelHeight) {
        texture = new DynamicTexture("Redy Crosshair settings", pixelWidth, pixelHeight, false);
        id = Identifier.fromNamespaceAndPath("redycrosshair", acquirePath());
        manager.register(id, texture);
    }

    void upload(BufferedImage image) {
        copyPixels(image, texture.getPixels(), NativeImage::setPixel);
        texture.upload();
    }

    void draw(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        graphics.blit(id, x, y, x + width, y + height, 0.0F, 1.0F, 0.0F, 1.0F);
    }

    @Override
    void release() {
        manager.release(id);
    }
}
