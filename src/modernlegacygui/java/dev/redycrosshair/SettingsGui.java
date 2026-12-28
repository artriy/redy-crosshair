package dev.redycrosshair;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;

abstract class SettingsGui extends SettingsInput {
    protected abstract SettingsPanel preparePanel(int mouseX, int mouseY);

    protected void returnTo(Screen parent) {
        ScreenBridge.set(this.minecraft, parent);
    }

    protected static void show(AbstractWidget widget, boolean visible) {
        widget.visible = visible;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (minecraft.level == null || RedyCrosshairConfig.Option.SCENE.get() != 4) {
            super.extractBackground(graphics, mouseX, mouseY, partialTick);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        SettingsPanel panel = preparePanel(mouseX, mouseY);
        if (panel.hovered != null) {
            graphics.requestCursor(panel.hovered == SettingsControl.VALUE ? CursorTypes.IBEAM : CursorTypes.POINTING_HAND);
        }
        panel.texture.draw(graphics, panel.left, panel.top, panel.width, panel.height);
        for (int i = 0; i < panel.previews.length; i++) {
            RedyCrosshairPreview.drawCrosshair(graphics, panel.previewX(i), panel.previewY, panel.spriteSize, panel.previews[i]);
        }
    }
}
