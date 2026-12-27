package dev.redycrosshair;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.awt.image.BufferedImage;

final class SettingsTexture extends NativeSettingsTexture {
    private final DynamicTexture texture;
    private final ResourceLocation id;

    SettingsTexture(int pixelWidth, int pixelHeight) {
        texture = new DynamicTexture(pixelWidth, pixelHeight, false);
        id = ResourceLocation.fromNamespaceAndPath("redycrosshair", acquirePath());
        manager.register(id, texture);
    }

    void upload(BufferedImage image) {
        copyPixels(image, texture.getPixels(), (target, x, y, argb) -> {
            int abgr = (argb & 0xFF00FF00) | ((argb & 0xFF) << 16) | ((argb >>> 16) & 0xFF);
            target.setPixelRGBA(x, y, abgr);
        });
        texture.upload();
    }

    void draw(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        try {
            graphics.blit(id, x, y, 0.0F, 0.0F, width, height, width, height);
        } finally {
            RenderSystem.disableBlend();
        }
    }

    @Override
    void release() {
        manager.release(id);
    }
}
