package dev.redycrosshair;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class MinecraftCrosshairCanvas implements CrosshairCanvas, AutoCloseable {
    private static final MinecraftCrosshairCanvas INSTANCE = new MinecraftCrosshairCanvas();
    private static final Identifier CROSSHAIR = Identifier.fromNamespaceAndPath("minecraft", "hud/crosshair");
    private static final Identifier BRACKETS = Identifier.fromNamespaceAndPath("redycrosshair", "crosshair_indicator");
    private static final Identifier PIXEL = Identifier.fromNamespaceAndPath("redycrosshair", "crosshair_pixel");
    private GuiGraphicsExtractor graphics;

    private MinecraftCrosshairCanvas() {
    }

    public static MinecraftCrosshairCanvas begin(GuiGraphicsExtractor graphics) {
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

    private void blit(Identifier sprite, int x, int y, int width, int height, int argb, boolean solid) {
        RenderPipeline pipeline = solid ? RenderPipelines.GUI_TEXTURED : RenderPipelines.CROSSHAIR;
        this.graphics.blitSprite(pipeline, sprite, x, y, width, height, argb);
    }

    @Override
    public void text(Component text, int centerX, int y) {
        this.graphics.centeredText(Minecraft.getInstance().font, text, centerX, y, 0xFFFFFFFF);
    }
}
