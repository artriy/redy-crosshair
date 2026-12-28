package dev.redycrosshair;

import net.minecraft.network.chat.Component;

public interface CrosshairCanvas {
    void sprite(boolean brackets, int x, int y, int size, int argb, boolean solid);

    void rect(int x, int y, int width, int height, int argb, boolean solid);

    void text(Component text, int centerX, int y);
}
