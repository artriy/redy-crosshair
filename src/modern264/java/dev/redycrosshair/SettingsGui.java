package dev.redycrosshair;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class SettingsGui {
    private SettingsGui() {
    }

    static void setVisible(AbstractWidget widget, boolean visible) {
        widget.setVisible(visible);
    }

    abstract static class Panel extends Screen {
        Panel(Component title) {
            super(title);
        }

        @Override
        public final void extractRenderState(GuiGraphicsExtractor graphics) {
            extractPanel(graphics);
            super.extractRenderState(graphics);
        }

        protected abstract void extractPanel(GuiGraphicsExtractor graphics);
    }

    abstract static class Button extends AbstractButton {
        Button(int x, int y, int width, int height, Component message) {
            super(x, y, width, height, message);
        }
    }

    abstract static class Widget extends AbstractWidget {
        Widget(int x, int y, int width, int height, Component message) {
            super(x, y, width, height, message);
        }
    }
}
