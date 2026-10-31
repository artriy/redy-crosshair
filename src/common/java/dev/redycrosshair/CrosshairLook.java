package dev.redycrosshair;

public record CrosshairLook(int crosshairArgb, boolean brackets, int bracketArgb, boolean solid) {
    public static final CrosshairLook VANILLA = new CrosshairLook(-1, false, -1, false);
}
