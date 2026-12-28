package dev.redycrosshair;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public final class MinecraftCrosshairCanvas implements CrosshairCanvas, AutoCloseable {
    private static final MinecraftCrosshairCanvas INSTANCE = new MinecraftCrosshairCanvas();
    private static final ResourceLocation CROSSHAIR = ResourceLocation.fromNamespaceAndPath("minecraft", "hud/crosshair");
    private static final ResourceLocation BRACKETS = ResourceLocation.fromNamespaceAndPath("redycrosshair", "crosshair_indicator");
    private static final ResourceLocation PIXEL = ResourceLocation.fromNamespaceAndPath("redycrosshair", "crosshair_pixel");
    private GuiGraphics graphics;
    private boolean hud;
    private float red;
    private float green;
    private float blue;
    private float alpha;

    private MinecraftCrosshairCanvas() {
    }

    public static MinecraftCrosshairCanvas begin(GuiGraphics graphics, boolean hud) {
        graphics.flush();
        float[] color = RenderSystem.getShaderColor();
        INSTANCE.red = color[0];
        INSTANCE.green = color[1];
        INSTANCE.blue = color[2];
        INSTANCE.alpha = color[3];
        INSTANCE.hud = hud;
        INSTANCE.graphics = graphics;
        return INSTANCE;
    }

    @Override
    public void close() {
        this.graphics = null;
        RenderSystem.setShaderColor(this.red, this.green, this.blue, this.alpha);
        if (this.hud) {
            RenderSystem.enableBlend();
            invertBlend();
        } else {
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
        }
    }

    private static void invertBlend() {
        RenderSystem.blendFuncSeparate(
            GlStateManager.SourceFactor.ONE_MINUS_DST_COLOR,
            GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR,
            GlStateManager.SourceFactor.ONE,
            GlStateManager.DestFactor.ZERO
        );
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
        RenderSystem.enableBlend();
        if (solid) {
            RenderSystem.defaultBlendFunc();
        } else {
            invertBlend();
        }
        RenderSystem.setShaderColor(
            ((argb >>> 16) & 255) / 255.0F,
            ((argb >>> 8) & 255) / 255.0F,
            (argb & 255) / 255.0F,
            (argb >>> 24) / 255.0F
        );
        this.graphics.blitSprite(sprite, x, y, width, height);
    }

    @Override
    public void text(Component text, int centerX, int y) {
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.defaultBlendFunc();
        this.graphics.drawCenteredString(Minecraft.getInstance().font, text, centerX, y, 0xFFFFFFFF);
    }
}
