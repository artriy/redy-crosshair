package dev.redycrosshair;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;

abstract class SettingsGui extends SettingsInput {
    protected abstract SettingsPanel preparePanel(int mouseX, int mouseY);

    protected void returnTo(Screen parent) {
        this.minecraft.setScreen(parent);
    }

    protected static void show(AbstractWidget widget, boolean visible) {
        widget.visible = visible;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (minecraft.level == null || RedyCrosshairConfig.Option.SCENE.get() != 4) {
            super.renderBackground(graphics, mouseX, mouseY, partialTick);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        SettingsPanel panel = preparePanel(mouseX, mouseY);
        panel.texture.draw(graphics, panel.left, panel.top, panel.width, panel.height);
        for (int i = 0; i < panel.previews.length; i++) {
            RedyCrosshairPreview.drawCrosshair(graphics, panel.previewX(i), panel.previewY, panel.spriteSize, panel.previews[i]);
        }
    }
}
