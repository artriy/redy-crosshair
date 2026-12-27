package dev.redycrosshair.smoke;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.input.KeyEvent;

final class SmokeWidgets {
    private SmokeWidgets() {
    }

    static KeyEvent keyEvent(int key) {
        return new KeyEvent(key, 0, 0);
    }

    static boolean isVisible(AbstractWidget widget) {
        return widget.visible;
    }
}
