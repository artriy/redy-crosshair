package dev.redycrosshair;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

abstract class SettingsInput extends Screen {
    SettingsInput() {
        super(Component.translatable("redycrosshair.title"));
    }

    protected abstract boolean pickerKey(int key);

    protected abstract boolean pickerPointer(double x, double y, boolean drag, boolean extend, boolean selectAll);

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        return pickerKey(key) || super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        return button == InputConstants.MOUSE_BUTTON_LEFT && pickerPointer(x, y, false, hasShiftDown(), false)
            || super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        return button == InputConstants.MOUSE_BUTTON_LEFT && isDragging() && pickerPointer(x, y, true, true, false)
            || super.mouseDragged(x, y, button, dx, dy);
    }
}
