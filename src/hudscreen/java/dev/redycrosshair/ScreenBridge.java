package dev.redycrosshair;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public final class ScreenBridge {
    private ScreenBridge() {
    }

    public static Screen current(Minecraft minecraft) {
        return minecraft.gui.screen();
    }

    public static void set(Minecraft minecraft, Screen screen) {
        minecraft.gui.setScreen(screen);
    }
}
