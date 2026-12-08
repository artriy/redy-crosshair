package dev.redycrosshair.smoke;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.input.KeyEvent;

final class SmokeWidgets {
    private SmokeWidgets() {
    }

    static KeyEvent enterKey() {
        return new KeyEvent(InputConstants.KEY_RETURN, 13, 0, false);
    }

    static boolean isVisible(AbstractWidget widget) {
        return widget.isVisible();
    }
}
