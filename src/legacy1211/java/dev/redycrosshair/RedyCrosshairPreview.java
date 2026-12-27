package dev.redycrosshair;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;

final class RedyCrosshairPreview {
    private static final ResourceLocation CROSSHAIR = ResourceLocation.fromNamespaceAndPath("minecraft", "hud/crosshair");
    private static final ResourceLocation INDICATOR = ResourceLocation.fromNamespaceAndPath("redycrosshair", "crosshair_indicator");

    private RedyCrosshairPreview() {
    }

    static void drawCrosshair(GuiGraphics graphics, int x, int y, int size, CrosshairLook look) {
        graphics.flush();
        if (look.solid()) {
            RenderSystem.defaultBlendFunc();
        } else {
            RenderSystem.blendFuncSeparate(
                GlStateManager.SourceFactor.ONE_MINUS_DST_COLOR,
                GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR,
                GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO
            );
        }
        try {
            var sprites = Minecraft.getInstance().getGuiSprites();
            drawSprite(graphics, sprites.getSprite(CROSSHAIR), x, y, size, look.crosshairArgb());
            if (look.brackets()) {
                drawSprite(graphics, sprites.getSprite(INDICATOR), x, y, size, look.bracketArgb());
            }
        } finally {
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
        }
    }

    private static void drawSprite(GuiGraphics graphics, TextureAtlasSprite sprite, int x, int y, int size, int argb) {
        graphics.blit(x, y, 0, size, size, sprite,
            ((argb >>> 16) & 0xFF) / 255.0F,
            ((argb >>> 8) & 0xFF) / 255.0F,
            (argb & 0xFF) / 255.0F,
            1.0F
        );
    }
}
