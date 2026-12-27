package dev.redycrosshair;

import dev.redycrosshair.RedyCrosshairConfig.Part;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Locale;

import static dev.redycrosshair.RedyCrosshairConfig.*;

enum SettingsControl {
    MASTER_OFF("master.off", 827, 66, 62, 36),
    MASTER_ON("master.on", 889, 66, 62, 36),
    CLOSE("close", 970, 64, 40, 40),
    TARGET_CROSSHAIR(Part.CROSSHAIR),
    TARGET_BRACKETS(Part.BRACKETS),
    CRITICAL_OFF("critical.off", 890, 354, 56, 34),
    CRITICAL_ON("critical.on", 946, 354, 56, 34),
    CRITICAL_CROSSHAIR(Part.CRIT_CROSSHAIR),
    CRITICAL_BRACKETS(Part.CRIT_BRACKETS),
    NEVER("solid.never", 650, 594, 112, 38),
    ON_TARGET("solid.on_target", 762, 594, 112, 38),
    ALWAYS("solid.always", 874, 594, 112, 38),
    DEFAULT("position.default", 650, 660, 168, 38),
    TRUE_CENTER("position.true_center", 818, 660, 168, 38),
    RESET("reset", 865, 537, 91, 38),
    BACK("gui.back", 969, 537, 38, 38),
    WHEEL("color_wheel", 220, 594, 104, 104),
    OFF("off", 0, -1),
    RED("color.red", 1, 0xFF0000),
    ORANGE("color.orange", 2, 0xFFAA00),
    YELLOW("color.yellow", 3, 0xFFFF55),
    GREEN("color.green", 4, 0x55FF55),
    AQUA("color.aqua", 5, 0x55FFFF),
    BLUE("color.blue", 6, 0x0080FF),
    PINK("color.pink", 7, 0xFF55FF),
    WHITE("color.white", 8, 0xFFFFFF),
    BRIGHTNESS("brightness", 496, 657, 200, 38),
    FORMAT("format", 795, 657, 50, 38),
    VALUE("hex", 851, 657, 135, 38),
    DONE("gui.done", 898, 746, 104, 40);

    static final SettingsControl[] ALL = values();
    static final SettingsControl[] PRESETS = {OFF, RED, ORANGE, YELLOW, GREEN, AQUA, BLUE, PINK, WHITE};
    final String key;
    final int x;
    final int y;
    final int width;
    final int height;
    final Part part;
    final int rgb;

    SettingsControl(String key, int x, int y, int width, int height) {
        this(key, x, y, width, height, null, -1);
    }

    SettingsControl(Part part) {
        this("part." + part.name().toLowerCase(Locale.ROOT), part.critical() ? 758 : 348,
            part.brackets() ? 483 : 427, 228, 38, part, -1);
    }

    SettingsControl(String key, int index, int rgb) {
        this(key, 497 + (int)Math.round(index * 56.5), 599, 34, 34, null, rgb);
    }

    SettingsControl(String key, int x, int y, int width, int height, Part part, int rgb) {
        this.key = key.startsWith("gui.") ? key : "redycrosshair." + key;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.part = part;
        this.rgb = rgb;
    }

    MutableComponent label() {
        return Component.translatable(key);
    }

    boolean visible(boolean picking) {
        return switch (this) {
            case NEVER, ON_TARGET, ALWAYS, DEFAULT, TRUE_CENTER -> !picking;
            case MASTER_OFF, MASTER_ON, CLOSE, CRITICAL_OFF, CRITICAL_ON, DONE -> true;
            default -> part != null || picking;
        };
    }

    boolean available() {
        return enabled() || this == MASTER_ON || this == MASTER_OFF || this == DONE || this == CLOSE;
    }

    boolean selected(SettingsControl editing) {
        return switch (this) {
            case MASTER_OFF -> !enabled();
            case MASTER_ON -> enabled();
            case CRITICAL_OFF -> !critColorEnabled();
            case CRITICAL_ON -> critColorEnabled();
            case NEVER -> !disableBlending();
            case ON_TARGET -> disableBlending() && disableBlendingOnlyWhileRedy();
            case ALWAYS -> disableBlending() && !disableBlendingOnlyWhileRedy();
            case DEFAULT -> !trueCenter();
            case TRUE_CENTER -> trueCenter();
            case OFF -> editing != null && !partOn(editing.part);
            default -> this == editing || rgb >= 0 && editing != null && partOn(editing.part) && partRgb(editing.part) == rgb;
        };
    }

    static MutableComponent colorName(Part part) {
        if (!partOn(part)) {
            return OFF.label();
        }
        for (SettingsControl preset : PRESETS) {
            if (preset.rgb == partRgb(part)) {
                return preset.label();
            }
        }
        return Component.translatable("redycrosshair.custom");
    }
}
