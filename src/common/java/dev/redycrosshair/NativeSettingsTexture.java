package dev.redycrosshair;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureManager;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.BitSet;

abstract class NativeSettingsTexture {
    private static final BitSet ACTIVE_SLOTS = new BitSet();
    final TextureManager manager = Minecraft.getInstance().getTextureManager();
    private int slot = -1;

    final String acquirePath() {
        slot = ACTIVE_SLOTS.nextClearBit(0);
        ACTIVE_SLOTS.set(slot);
        return "settings/" + slot;
    }

    final void close() {
        if (slot >= 0) {
            release();
            ACTIVE_SLOTS.clear(slot);
            slot = -1;
        }
    }

    abstract void release();

    static void copyPixels(BufferedImage image, NativeImage target, PixelWriter writer) {
        int[] pixels = ((DataBufferInt)image.getRaster().getDataBuffer()).getData();
        int index = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                writer.set(target, x, y, pixels[index++]);
            }
        }
    }

    @FunctionalInterface
    interface PixelWriter {
        void set(NativeImage target, int x, int y, int argb);
    }
}
