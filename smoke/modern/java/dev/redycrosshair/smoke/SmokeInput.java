package dev.redycrosshair.smoke;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

final class SmokeInput {
    private static final MouseButtonInfo LEFT = new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0);

    private SmokeInput() {
    }

    static Screen current(Minecraft client) {
        return client.gui == null ? null : client.gui.screen();
    }

    static boolean hasOverlay(Minecraft client) {
        return client.gui.overlay() != null;
    }

    static void open(Minecraft client, Screen screen) {
        client.gui.setScreen(screen);
    }

    static void resize(Minecraft client) {
        client.resizeGui();
    }

    static boolean visible(AbstractWidget widget) {
        return SmokeWidgets.isVisible(widget);
    }

    static boolean press(Screen screen, int key) {
        return screen.keyPressed(SmokeWidgets.keyEvent(key));
    }

    static boolean type(Screen screen, char character) {
        return screen.charTyped(new CharacterEvent(character));
    }

    static boolean down(Screen screen, double x, double y) {
        return screen.mouseClicked(new MouseButtonEvent(x, y, LEFT), false);
    }

    static boolean drag(Screen screen, double x, double y, double dx) {
        return screen.mouseDragged(new MouseButtonEvent(x, y, LEFT), dx, 0);
    }

    static void release(Screen screen, double x, double y) {
        screen.mouseReleased(new MouseButtonEvent(x, y, LEFT));
    }

    static void grab(Minecraft client, String name, Consumer<Component> callback) {
        Screenshot.grab(client.gameDirectory, name, client.gameRenderer.mainRenderTarget(), 1, callback);
    }
}
