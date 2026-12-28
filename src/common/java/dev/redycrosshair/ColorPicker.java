package dev.redycrosshair;

import java.util.Locale;

import static dev.redycrosshair.RedyCrosshairConfig.*;

final class ColorPicker {
    final SettingsControl field;
    float hue;
    float saturation;
    float brightness;
    boolean rgbMode;
    boolean valid = true;

    ColorPicker(SettingsControl field) {
        this.field = field;
        load(partRgb(field.part));
    }

    private void load(int rgb) {
        float[] hsv = ColorMath.rgbToHsv(rgb);
        hue = hsv[0];
        saturation = hsv[1];
        brightness = hsv[2];
    }

    void choose(boolean on, int rgb) {
        load(rgb);
        apply(on, rgb);
    }

    void wheel(double x, double y) {
        hue = (float)(Math.atan2(y, x) / (Math.PI * 2));
        saturation = (float)Math.min(1, Math.hypot(x, y));
        commitHsv();
    }

    void commitHsv() {
        hue -= (float)Math.floor(hue);
        saturation = Math.clamp(saturation, 0, 1);
        brightness = Math.clamp(brightness, 0, 1);
        apply(true, ColorMath.hsvToRgb(hue, saturation, brightness));
    }

    private void apply(boolean on, int rgb) {
        if (field.part.critical()) {
            setCritColorEnabled(true);
        } else if (field.part.shield()) {
            Option.SHIELD.set(1);
        }
        setPart(field.part, on, rgb);
        valid = true;
    }

    void edit(String value) {
        Integer color = rgbMode ? parseRgb(value) : parseHex(value);
        valid = color != null;
        if (valid) {
            choose(true, color);
        }
    }

    String value() {
        int rgb = partRgb(field.part);
        return rgbMode ? (rgb >> 16) + "," + (rgb >> 8 & 255) + "," + (rgb & 255) : hex(rgb);
    }

    static String hex(int rgb) {
        return String.format(Locale.ROOT, "#%06X", rgb);
    }

    private static Integer parseRgb(String text) {
        String[] channels = text.split(",", -1);
        if (channels.length != 3) {
            return null;
        }
        int rgb = 0;
        for (String channel : channels) {
            String digits = channel.trim();
            if (digits.isEmpty() || digits.length() > 3) {
                return null;
            }
            int value = 0;
            for (int i = 0; i < digits.length(); i++) {
                int digit = digits.charAt(i) - '0';
                if (digit < 0 || digit > 9) {
                    return null;
                }
                value = value * 10 + digit;
            }
            if (value > 255) {
                return null;
            }
            rgb = (rgb << 8) | value;
        }
        return rgb;
    }
}
