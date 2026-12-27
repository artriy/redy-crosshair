package dev.redycrosshair;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

import java.awt.image.BufferedImage;

final class SettingsTexture extends NativeSettingsTexture {
    private final NativeImage pixels;
    private final Identifier id;
    private TextureResources texture;

    SettingsTexture(int pixelWidth, int pixelHeight) {
        pixels = new NativeImage(pixelWidth, pixelHeight, false);
        id = Identifier.fromNamespaceAndPath("redycrosshair", acquirePath());
    }

    void upload(BufferedImage image) {
        copyPixels(image, pixels, NativeImage::setPixel);
        if (texture == null) {
            texture = TextureResources.from2dImage(() -> "Redy Crosshair settings", pixels);
            manager.registerProvider(id, new ExternalTextureProvider(texture));
        } else {
            pixels.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), texture.texture());
        }
    }

    void draw(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        graphics.blit(id, x, y, x + width, y + height, 0.0F, 1.0F, 0.0F, 1.0F);
    }

    @Override
    void release() {
        if (texture != null) {
            manager.release(id);
            texture.close();
        }
        pixels.close();
    }
}
