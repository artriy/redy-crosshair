package dev.redycrosshair;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.EnumSet;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Properties;
import java.util.zip.CRC32;

public final class RedyCrosshairConfig {
    public static final boolean DEFAULT_ENABLED = true;
    public static final int DEFAULT_RGB = 0xFF0000;
    public static final boolean DEFAULT_CRIT_COLOR_ENABLED = false;
    public static final int DEFAULT_CRIT_RGB = 0x0080FF;
    public static final boolean DEFAULT_DISABLE_BLENDING = true;
    public static final boolean DEFAULT_DISABLE_BLENDING_ONLY_WHILE_REDY = true;
    public static final boolean DEFAULT_TRUE_CENTER = false;
    public static final int OFF = 0;
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("redycrosshair.properties");
    private static boolean enabled = DEFAULT_ENABLED;
    private static boolean critColorEnabled = DEFAULT_CRIT_COLOR_ENABLED;
    private static final Part[] PARTS = Part.values();
    private static final Option[] OPTIONS = Option.values();
    private static final boolean[] partOn = new boolean[PARTS.length];
    private static final int[] partRgb = new int[PARTS.length];
    private static final int[] optionValues = new int[OPTIONS.length];
    private static final String PRESET_PREFIX = "REDY1:";
    private static final EnumSet<Option> PRESET_OPTIONS = EnumSet.complementOf(EnumSet.of(Option.TOGGLE_KEY, Option.SCENE));
    private static final int PRESET_BYTES = 1 + PARTS.length * Integer.BYTES + PRESET_OPTIONS.size() + Integer.BYTES;
    private static boolean disableBlending = DEFAULT_DISABLE_BLENDING;
    private static boolean disableBlendingOnlyWhileRedy = DEFAULT_DISABLE_BLENDING_ONLY_WHILE_REDY;
    private static boolean trueCenter = DEFAULT_TRUE_CENTER;

    public enum Part {
        CROSSHAIR("tintCrosshair", "crosshairColor", true, DEFAULT_RGB),
        BRACKETS("showBrackets", "bracketsColor", false, DEFAULT_RGB),
        CRIT_CROSSHAIR("critTintCrosshair", "critCrosshairColor", true, DEFAULT_CRIT_RGB),
        CRIT_BRACKETS("critShowBrackets", "critBracketsColor", false, DEFAULT_CRIT_RGB),
        NORMAL("tintNormal", "normalColor", false, 0xFFFFFF),
        SHIELD_CROSSHAIR("shieldTintCrosshair", "shieldCrosshairColor", true, 0xFFAA00),
        SHIELD_BRACKETS("shieldShowBrackets", "shieldBracketsColor", false, 0xFFAA00),
        READY("tintReady", "readyColor", false, 0x55FF55);

        private final String onKey;
        private final String colorKey;
        private final boolean defaultOn;
        private final int defaultRgb;

        Part(String onKey, String colorKey, boolean defaultOn, int defaultRgb) {
            this.onKey = onKey;
            this.colorKey = colorKey;
            this.defaultOn = defaultOn;
            this.defaultRgb = defaultRgb;
        }

        public boolean critical() {
            return this == CRIT_CROSSHAIR || this == CRIT_BRACKETS;
        }

        public boolean shield() {
            return this == SHIELD_CROSSHAIR || this == SHIELD_BRACKETS;
        }

        public boolean brackets() {
            return this == BRACKETS || this == CRIT_BRACKETS || this == SHIELD_BRACKETS;
        }

        public boolean defaultOn() {
            return this.defaultOn;
        }

        public int defaultRgb() {
            return this.defaultRgb;
        }
    }

    public enum Option {
        SHIELD("shield"),
        SCALE("scale", 50, 200, 100),
        OPACITY("opacity", 0, 100, 100),
        OUTLINE("outline"),
        BRACKET_SIZE("bracketSize", 50, 200, 100),
        GAP("gap", -1, 8, 0),
        BRACKET_OPACITY("bracketOpacity", 0, 100, 100),
        TARGETS("targets", 0, 3, 0),
        IGNORE_TEAM("ignoreTeam"),
        IGNORE_PETS("ignorePets"),
        IGNORE_STANDS("ignoreStands"),
        INDICATOR("indicator", 0, 4, 0),
        MATCH_COLOR("matchColor"),
        SOLID_INDICATOR("solidIndicator"),
        INDICATOR_OPACITY("indicatorOpacity", 0, 100, 100),
        COACH("coach"),
        SPRINT_CUE("sprintCue"),
        RANGED("ranged"),
        SMART_VISIBILITY("smartVisibility"),
        IDLE_OPACITY("idleOpacity", 0, 100, 40),
        HIDE_CONTAINERS("hideContainers"),
        TOGGLE_KEY("toggleKey", -1, 348, -1),
        SCENE("scene", 0, 4, 0);

        private final String key;
        public final int min;
        public final int max;
        public final int defaultValue;

        Option(String key) {
            this(key, 0, 1, 0);
        }

        Option(String key, int min, int max, int defaultValue) {
            this.key = key;
            this.min = min;
            this.max = max;
            this.defaultValue = defaultValue;
        }

        public int get() {
            return optionValues[ordinal()];
        }

        public void set(int value) {
            optionValues[ordinal()] = Math.clamp(value, min, max);
        }

        public boolean on() {
            return get() != 0;
        }

        private int parse(String input) {
            if (input == null) {
                return defaultValue;
            }
            if (max == 1) {
                return parseBoolean(input, defaultValue != 0) ? 1 : 0;
            }
            if (this == TOGGLE_KEY) {
                if (!input.startsWith("key.keyboard.") || input.length() > 64) {
                    return defaultValue;
                }
                try {
                    int key = InputConstants.getKey(input).getValue();
                    return key > 0 && key <= max ? key : defaultValue;
                } catch (IllegalArgumentException malformedName) {
                    return defaultValue;
                }
            }
            try {
                int value = Integer.parseInt(input.trim());
                return value >= min && value <= max ? value : defaultValue;
            } catch (NumberFormatException ignored) {
                return defaultValue;
            }
        }
    }

    static {
        for (Part part : PARTS) {
            setPart(part, part.defaultOn, part.defaultRgb);
        }
        for (Option option : OPTIONS) {
            option.set(option.defaultValue);
        }
        load();
    }

    private RedyCrosshairConfig() {
    }

    public static boolean enabled() {
        return enabled;
    }

    public static void setEnabled(boolean value) {
        enabled = value;
    }

    public static boolean critColorEnabled() {
        return critColorEnabled;
    }

    public static void setCritColorEnabled(boolean value) {
        critColorEnabled = value;
    }

    public static boolean partOn(Part part) {
        return partOn[part.ordinal()];
    }

    public static int partRgb(Part part) {
        return partRgb[part.ordinal()];
    }

    public static void setPart(Part part, boolean on, int rgb) {
        partOn[part.ordinal()] = on;
        partRgb[part.ordinal()] = rgb & 0xFFFFFF;
    }

    public static boolean disableBlending() {
        return disableBlending;
    }

    public static void setDisableBlending(boolean value) {
        disableBlending = value;
    }

    public static boolean disableBlendingOnlyWhileRedy() {
        return disableBlendingOnlyWhileRedy;
    }

    public static void setDisableBlendingOnlyWhileRedy(boolean value) {
        disableBlendingOnlyWhileRedy = value;
    }

    public static boolean shouldDisableBlending(boolean redyActive) {
        return enabled && disableBlending && (!disableBlendingOnlyWhileRedy || redyActive);
    }

    public static boolean trueCenter() {
        return trueCenter;
    }

    public static void setTrueCenter(boolean value) {
        trueCenter = value;
    }

    public static boolean shouldUseTrueCenter() {
        return enabled && trueCenter;
    }

    public static void load() {
        if (!Files.isRegularFile(PATH)) {
            return;
        }
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(PATH)) {
            properties.load(reader);
            enabled = parseBoolean(properties.getProperty("enabled"), DEFAULT_ENABLED);
            critColorEnabled = parseBoolean(
                properties.getProperty("critColorEnabled"),
                DEFAULT_CRIT_COLOR_ENABLED
            );
            loadParts(properties);
            disableBlending = parseBoolean(properties.getProperty("disableBlending"), DEFAULT_DISABLE_BLENDING);
            disableBlendingOnlyWhileRedy = parseBoolean(
                properties.getProperty("disableBlendingOnlyWhileRedy"),
                DEFAULT_DISABLE_BLENDING_ONLY_WHILE_REDY
            );
            trueCenter = parseBoolean(properties.getProperty("trueCenter"), DEFAULT_TRUE_CENTER);
            for (Option option : OPTIONS) {
                optionValues[option.ordinal()] = option.parse(properties.getProperty(option.key));
            }
        } catch (IOException | IllegalArgumentException exception) {
            System.err.println("[Redy Crosshair] Could not read " + PATH + ": " + exception.getMessage());
        }
    }

    private static void loadParts(Properties properties) {
        boolean brackets = parseBoolean(properties.getProperty("useIndicatorStyle"), false);
        boolean coloredBrackets = parseBoolean(properties.getProperty("indicatorCustomColor"), false);
        boolean cornersOnly = parseBoolean(properties.getProperty("indicatorCornersOnly"), false);
        int rgb = parseHex(properties.getProperty("color"), DEFAULT_RGB);
        int critRgb = parseHex(properties.getProperty("critColor"), DEFAULT_CRIT_RGB);
        boolean legacy = properties.containsKey("useIndicatorStyle") || properties.containsKey("indicatorCustomColor")
            || properties.containsKey("indicatorCornersOnly") || properties.containsKey("color") || properties.containsKey("critColor");
        for (Part part : PARTS) {
            boolean on = switch (part) {
                case CROSSHAIR -> !brackets || coloredBrackets && !cornersOnly;
                case CRIT_CROSSHAIR -> !brackets || !cornersOnly;
                case BRACKETS, CRIT_BRACKETS -> brackets;
                default -> part.defaultOn;
            };
            int color = switch (part) {
                case CROSSHAIR -> rgb;
                case BRACKETS -> legacy && !coloredBrackets ? 0xFFFFFF : rgb;
                case CRIT_CROSSHAIR, CRIT_BRACKETS -> critRgb;
                default -> part.defaultRgb;
            };
            setPart(part, parseBoolean(properties.getProperty(part.onKey), on), parseHex(properties.getProperty(part.colorKey), color));
        }
    }

    public static void save() {
        Properties properties = new Properties();
        properties.setProperty("enabled", Boolean.toString(enabled));
        properties.setProperty("critColorEnabled", Boolean.toString(critColorEnabled));
        for (Part part : PARTS) {
            properties.setProperty(part.onKey, Boolean.toString(partOn(part)));
            properties.setProperty(part.colorKey, String.format(Locale.ROOT, "#%06X", partRgb(part)));
        }
        for (Option option : OPTIONS) {
            if (option == Option.TOGGLE_KEY) {
                properties.setProperty(option.key, option.get() == -1 ? InputConstants.UNKNOWN.getName()
                    : InputConstants.UNKNOWN.getType().getOrCreate(option.get()).getName());
            } else {
                properties.setProperty(option.key, option.max == 1 ? Boolean.toString(option.on()) : Integer.toString(option.get()));
            }
        }
        properties.setProperty("disableBlending", Boolean.toString(disableBlending));
        properties.setProperty("disableBlendingOnlyWhileRedy", Boolean.toString(disableBlendingOnlyWhileRedy));
        properties.setProperty("trueCenter", Boolean.toString(trueCenter));
        Path temporary = PATH.resolveSibling(PATH.getFileName() + ".tmp");
        try {
            Files.createDirectories(PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(temporary)) {
                properties.store(writer, "Redy Crosshair configuration");
            }
            Files.move(temporary, PATH, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            System.err.println("[Redy Crosshair] Could not write " + PATH + ": " + exception.getMessage());
        }
    }

    public static String exportPreset() {
        ByteBuffer data = ByteBuffer.allocate(PRESET_BYTES);
        int flags = (critColorEnabled ? 1 : 0) | (disableBlending ? 2 : 0)
            | (disableBlendingOnlyWhileRedy ? 4 : 0) | (trueCenter ? 8 : 0);
        data.put((byte)flags);
        for (Part part : PARTS) {
            data.putInt((partOn(part) ? 0x01000000 : 0) | partRgb(part));
        }
        for (Option option : PRESET_OPTIONS) {
            data.put((byte)(option.get() - option.min));
        }
        data.putInt(checksum(data.array()));
        return PRESET_PREFIX + HexFormat.of().formatHex(data.array());
    }

    public static boolean importPreset(String input) {
        if (input == null || input.length() > 256) {
            return false;
        }
        String code = input.strip();
        int start = PRESET_PREFIX.length();
        if (code.length() != start + PRESET_BYTES * 2 || !code.startsWith(PRESET_PREFIX)) {
            return false;
        }
        ByteBuffer data;
        try {
            data = ByteBuffer.wrap(HexFormat.of().parseHex(code, start, code.length()));
        } catch (IllegalArgumentException invalidHex) {
            return false;
        }
        if (data.getInt(PRESET_BYTES - Integer.BYTES) != checksum(data.array())) {
            return false;
        }
        int flags = data.get() & 255;
        if (flags > 15) {
            return false;
        }
        int offset = data.position();
        for (Part part : PARTS) {
            if ((data.get(offset) & 255) > 1) {
                return false;
            }
            offset += Integer.BYTES;
        }
        for (Option option : PRESET_OPTIONS) {
            if ((data.get(offset++) & 255) > option.max - option.min) {
                return false;
            }
        }
        critColorEnabled = (flags & 1) != 0;
        disableBlending = (flags & 2) != 0;
        disableBlendingOnlyWhileRedy = (flags & 4) != 0;
        trueCenter = (flags & 8) != 0;
        for (Part part : PARTS) {
            int value = data.getInt();
            setPart(part, (value & 0x01000000) != 0, value);
        }
        for (Option option : PRESET_OPTIONS) {
            option.set(option.min + (data.get() & 255));
        }
        return true;
    }

    private static int checksum(byte[] data) {
        CRC32 crc = new CRC32();
        crc.update(data, 0, data.length - Integer.BYTES);
        return (int)crc.getValue();
    }

    public static Integer parseHex(String input) {
        if (input == null) {
            return null;
        }
        String value = input.trim();
        if (value.startsWith("#")) {
            value = value.substring(1);
        }
        if (value.length() != 6 || Character.digit(value.charAt(0), 16) < 0) {
            return null;
        }
        try {
            return Integer.parseInt(value, 16);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static int parseHex(String input, int fallback) {
        Integer parsed = parseHex(input);
        return parsed == null ? fallback : parsed;
    }

    private static boolean parseBoolean(String input, boolean fallback) {
        if (input == null) {
            return fallback;
        }
        if ("true".equalsIgnoreCase(input.trim())) {
            return true;
        }
        if ("false".equalsIgnoreCase(input.trim())) {
            return false;
        }
        return fallback;
    }
}
