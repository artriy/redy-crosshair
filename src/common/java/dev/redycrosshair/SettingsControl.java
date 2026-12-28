package dev.redycrosshair;

import com.mojang.blaze3d.platform.InputConstants;
import dev.redycrosshair.RedyCrosshairConfig.Option;
import dev.redycrosshair.RedyCrosshairConfig.Part;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Locale;

import static dev.redycrosshair.RedyCrosshairConfig.*;
import static dev.redycrosshair.SettingsControl.Page.*;

enum SettingsControl {
    SCENERY(Option.SCENE, null, 627, 66, 181, 36),
    MASTER_OFF("master.off", 827, 66, 62, 36),
    MASTER_ON("master.on", 889, 66, 62, 36),
    CLOSE("close", 970, 64, 40, 40),
    TAB_COLORS(COLORS), TAB_STYLE(STYLE), TAB_TARGETS(TARGETS), TAB_COMBAT(COMBAT), TAB_SETUP(SETUP),
    TARGET_CROSSHAIR(Part.CROSSHAIR, COLORS, 0, 0),
    TARGET_BRACKETS(Part.BRACKETS, COLORS, 0, 1),
    CRITICAL_OFF("critical.off", COLORS, 890, 354, 56, 34),
    CRITICAL_ON("critical.on", COLORS, 946, 354, 56, 34),
    CRITICAL_CROSSHAIR(Part.CRIT_CROSSHAIR, COLORS, 1, 0),
    CRITICAL_BRACKETS(Part.CRIT_BRACKETS, COLORS, 1, 1),
    NEVER("solid.never", COLORS, 650, 594, 112, 38),
    ON_TARGET("solid.on_target", COLORS, 762, 594, 112, 38),
    ALWAYS("solid.always", COLORS, 874, 594, 112, 38),
    DEFAULT("position.default", COLORS, 650, 660, 168, 38),
    TRUE_CENTER("position.true_center", COLORS, 818, 660, 168, 38),
    NORMAL_COLOR(Part.NORMAL, STYLE, 0, 0),
    OUTLINE(Option.OUTLINE, STYLE, 0, 1),
    SCALE(Option.SCALE, STYLE, 1, 0),
    OPACITY(Option.OPACITY, STYLE, 1, 1),
    BRACKET_SIZE(Option.BRACKET_SIZE, STYLE, 217, 647, 224, 40),
    GAP(Option.GAP, STYLE, 488, 647, 224, 40),
    BRACKET_OPACITY(Option.BRACKET_OPACITY, STYLE, 759, 647, 224, 40),
    TARGET_MODE(Option.TARGETS, TARGETS, 0, 0),
    IGNORE_TEAM(Option.IGNORE_TEAM, TARGETS, 0, 1),
    SHIELD_OFF("shield.off", TARGETS, 890, 354, 56, 34),
    SHIELD_ON("shield.on", TARGETS, 946, 354, 56, 34),
    SHIELD_CROSSHAIR(Part.SHIELD_CROSSHAIR, TARGETS, 1, 0),
    SHIELD_BRACKETS(Part.SHIELD_BRACKETS, TARGETS, 1, 1),
    IGNORE_PETS(Option.IGNORE_PETS, TARGETS, 874, 594, 112, 38),
    IGNORE_STANDS(Option.IGNORE_STANDS, TARGETS, 874, 660, 112, 38),
    INDICATOR(Option.INDICATOR, COMBAT, 0, 0),
    READY_COLOR(Part.READY, COMBAT, 0, 1),
    COACH(Option.COACH, COMBAT, 1, 0),
    SPRINT_CUE(Option.SPRINT_CUE, COMBAT, 1, 1),
    MATCH_COLOR(Option.MATCH_COLOR, COMBAT, 0, 2),
    SOLID_INDICATOR(Option.SOLID_INDICATOR, COMBAT, 0, 3),
    INDICATOR_OPACITY(Option.INDICATOR_OPACITY, COMBAT, 1, 2),
    RANGED(Option.RANGED, COMBAT, 1, 3),
    SMART_VISIBILITY(Option.SMART_VISIBILITY, SETUP, 0, 0),
    IDLE_OPACITY(Option.IDLE_OPACITY, SETUP, 0, 1),
    HIDE_CONTAINERS(Option.HIDE_CONTAINERS, SETUP, 1, 0),
    TOGGLE_KEY(Option.TOGGLE_KEY, SETUP, 1, 1),
    COPY("copy", SETUP, 214, 652, 372, 44),
    PASTE("paste", SETUP, 614, 652, 372, 44),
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

    enum Page { COLORS, STYLE, TARGETS, COMBAT, SETUP }

    static final SettingsControl[] ALL = values();
    static final SettingsControl[] PRESETS = {OFF, RED, ORANGE, YELLOW, GREEN, AQUA, BLUE, PINK, WHITE};
    static final SettingsControl[] TABS = {TAB_COLORS, TAB_STYLE, TAB_TARGETS, TAB_COMBAT, TAB_SETUP};
    final String key;
    final Page page;
    final int x;
    final int y;
    final int width;
    final int height;
    final Part part;
    final Option option;
    final int rgb;

    SettingsControl(Page page) {
        this("tab." + page.name().toLowerCase(Locale.ROOT), page, 198 + page.ordinal() * 161, 123, 160, 43);
    }

    SettingsControl(String key, int x, int y, int width, int height) {
        this(key, null, x, y, width, height);
    }

    SettingsControl(String key, Page page, int x, int y, int width, int height) {
        this(key, page, x, y, width, height, null, null, -1);
    }

    SettingsControl(Part part, Page page, int column, int row) {
        this("part." + part.name().toLowerCase(Locale.ROOT), page, 348 + column * 410, 427 + row * 56, 228, 38, part, null, -1);
    }

    SettingsControl(Option option, Page page, int column, int row) {
        this(option, page, (option.max == 1 || option == Option.TOGGLE_KEY ? 464 : 366) + column * 410,
            427 + row * 56 + (row >= 2 ? 61 : 0), option.max == 1 || option == Option.TOGGLE_KEY ? 112 : 210, 38);
    }

    SettingsControl(Option option, Page page, int x, int y, int width, int height) {
        this("setting." + option.name().toLowerCase(Locale.ROOT), page, x, y, width, height, null, option, -1);
    }

    SettingsControl(String key, int index, int rgb) {
        this(key, null, 497 + (int)Math.round(index * 56.5), 599, 34, 34, null, null, rgb);
    }

    SettingsControl(String key, Page page, int x, int y, int width, int height, Part part, Option option, int rgb) {
        this.key = key.startsWith("gui.") ? key : "redycrosshair." + key;
        this.page = page;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.part = part;
        this.option = option;
        this.rgb = rgb;
    }

    MutableComponent label() {
        return Component.translatable(key);
    }

    boolean tab() {
        return ordinal() >= TAB_COLORS.ordinal() && ordinal() <= TAB_SETUP.ordinal();
    }

    boolean slider() {
        return option != null && (option.max >= 100 && this != TOGGLE_KEY || this == GAP);
    }

    MutableComponent valueLabel() {
        int value = option.get();
        if (this == TOGGLE_KEY) {
            return value < 0 ? Component.translatable("redycrosshair.unbound") : InputConstants.UNKNOWN.getType().getOrCreate(value).getDisplayName().copy();
        }
        if (slider()) {
            return Component.literal(value + (this == GAP ? " px" : "%"));
        }
        if (option.max == 1) {
            return (option.on() ? MASTER_ON : MASTER_OFF).label();
        }
        return Component.translatable(key + "." + value);
    }

    boolean visible(Page current, boolean picking) {
        if (tab()) {
            return true;
        }
        if (page != null) {
            return page == current && (!picking || y < 535);
        }
        return switch (this) {
            case SCENERY, MASTER_OFF, MASTER_ON, CLOSE, DONE -> true;
            default -> picking;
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
            case SHIELD_OFF -> !Option.SHIELD.on();
            case SHIELD_ON -> Option.SHIELD.on();
            case NEVER -> !disableBlending();
            case ON_TARGET -> disableBlending() && disableBlendingOnlyWhileRedy();
            case ALWAYS -> disableBlending() && !disableBlendingOnlyWhileRedy();
            case DEFAULT -> !trueCenter();
            case TRUE_CENTER -> trueCenter();
            case OFF -> editing != null && !partOn(editing.part);
            default -> this == editing || rgb >= 0 && editing != null && partOn(editing.part) && partRgb(editing.part) == rgb;
        };
    }

    boolean inherits() {
        return part.critical() && !critColorEnabled() || part.shield() && !Option.SHIELD.on();
    }

    static MutableComponent colorName(Part part) {
        if (!partOn(part)) {
            return part == Part.NORMAL ? Component.translatable("redycrosshair.resource_pack") : OFF.label();
        }
        for (SettingsControl preset : PRESETS) {
            if (preset.rgb == partRgb(part)) {
                return preset.label();
            }
        }
        return Component.translatable("redycrosshair.custom");
    }
}
