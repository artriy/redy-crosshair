package dev.redycrosshair;

public final class TrueCenter {
    private TrueCenter() {
    }

    public static float offset(int framebufferSize, int guiScale, int guiStart, int guiSize) {
        int centeredStart = (framebufferSize - guiSize * guiScale) / 2;
        return (float)(centeredStart - guiStart * guiScale) / guiScale;
    }
}
