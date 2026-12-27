package dev.redycrosshair;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

abstract class SettingsInput extends Screen {
    SettingsInput() {
        super(Component.translatable("redycrosshair.title"));
    }

    protected abstract boolean pickerKey(int key);

    protected abstract boolean pickerPointer(double x, double y, boolean drag, boolean extend, boolean selectAll);

    @Override
    public boolean keyPressed(KeyEvent event) {
        return pickerKey(event.key()) || super.keyPressed(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return event.button() == InputConstants.MOUSE_BUTTON_LEFT && pickerPointer(event.x(), event.y(), false, event.hasShiftDown(), doubleClick)
            || super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        return event.button() == InputConstants.MOUSE_BUTTON_LEFT && isDragging() && pickerPointer(event.x(), event.y(), true, true, false)
            || super.mouseDragged(event, dx, dy);
    }
}
