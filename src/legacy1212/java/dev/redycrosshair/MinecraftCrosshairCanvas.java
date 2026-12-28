package dev.redycrosshair;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Function;

public final class MinecraftCrosshairCanvas implements CrosshairCanvas, AutoCloseable {
    private static final MinecraftCrosshairCanvas INSTANCE = new MinecraftCrosshairCanvas();
    private static final ResourceLocation CROSSHAIR = ResourceLocation.fromNamespaceAndPath("minecraft", "hud/crosshair");
    private static final ResourceLocation BRACKETS = ResourceLocation.fromNamespaceAndPath("redycrosshair", "crosshair_indicator");
    private static final ResourceLocation PIXEL = ResourceLocation.fromNamespaceAndPath("redycrosshair", "crosshair_pixel");
    private GuiGraphics graphics;

    private MinecraftCrosshairCanvas() {
    }

    public static MinecraftCrosshairCanvas begin(GuiGraphics graphics) {
        INSTANCE.graphics = graphics;
        return INSTANCE;
    }

    @Override
    public void close() {
        this.graphics = null;
    }

    @Override
    public void sprite(boolean brackets, int x, int y, int size, int argb, boolean solid) {
        blit(brackets ? BRACKETS : CROSSHAIR, x, y, size, size, argb, solid);
    }

    @Override
    public void rect(int x, int y, int width, int height, int argb, boolean solid) {
        blit(PIXEL, x, y, width, height, argb, solid);
    }

    private void blit(ResourceLocation sprite, int x, int y, int width, int height, int argb, boolean solid) {
        Function<ResourceLocation, RenderType> renderType = solid ? RenderType::guiTextured : RenderType::crosshair;
        this.graphics.blitSprite(renderType, sprite, x, y, width, height, argb);
    }

    @Override
    public void text(Component text, int centerX, int y) {
        this.graphics.drawCenteredString(Minecraft.getInstance().font, text, centerX, y, 0xFFFFFFFF);
    }
}
