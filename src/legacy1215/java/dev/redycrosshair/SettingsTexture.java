package dev.redycrosshair;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.awt.image.BufferedImage;

final class SettingsTexture extends NativeSettingsTexture {
    private final DynamicTexture texture;
    private final ResourceLocation id;

    SettingsTexture(int pixelWidth, int pixelHeight) {
        texture = new DynamicTexture("Redy Crosshair settings", pixelWidth, pixelHeight, false);
        id = ResourceLocation.fromNamespaceAndPath("redycrosshair", acquirePath());
        manager.register(id, texture);
    }

    void upload(BufferedImage image) {
        copyPixels(image, texture.getPixels(), NativeImage::setPixel);
        texture.upload();
    }

    void draw(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.blit(RenderType::guiTextured, id, x, y, 0.0F, 0.0F, width, height, width, height);
    }

    @Override
    void release() {
        manager.release(id);
    }
}
