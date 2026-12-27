package dev.redycrosshair.smoke;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

final class SmokeInput {
    private SmokeInput() {
    }

    static Screen current(Minecraft client) {
        return client.screen;
    }

    static boolean hasOverlay(Minecraft client) {
        return client.getOverlay() != null;
    }

    static void open(Minecraft client, Screen screen) {
        client.setScreen(screen);
    }

    static void resize(Minecraft client) {
        client.resizeDisplay();
    }

    static boolean visible(AbstractWidget widget) {
        return widget.visible;
    }

    static boolean press(Screen screen, int key) {
        return screen.keyPressed(key, 0, 0);
    }

    static boolean type(Screen screen, char character) {
        return screen.charTyped(character, 0);
    }

    static boolean down(Screen screen, double x, double y) {
        return screen.mouseClicked(x, y, InputConstants.MOUSE_BUTTON_LEFT);
    }

    static boolean drag(Screen screen, double x, double y, double dx) {
        return screen.mouseDragged(x, y, InputConstants.MOUSE_BUTTON_LEFT, dx, 0);
    }

    static void release(Screen screen, double x, double y) {
        screen.mouseReleased(x, y, InputConstants.MOUSE_BUTTON_LEFT);
    }

    static void grab(Minecraft client, String name, Consumer<Component> callback) {
        Screenshot.grab(client.gameDirectory, name, client.getMainRenderTarget(), callback);
    }
}
