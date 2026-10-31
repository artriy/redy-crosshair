package dev.redycrosshair;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Properties;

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
    private static final boolean[] partOn = new boolean[Part.values().length];
    private static final int[] partRgb = new int[Part.values().length];
    private static boolean disableBlending = DEFAULT_DISABLE_BLENDING;
    private static boolean disableBlendingOnlyWhileRedy = DEFAULT_DISABLE_BLENDING_ONLY_WHILE_REDY;
    private static boolean trueCenter = DEFAULT_TRUE_CENTER;

    public enum Part {
        CROSSHAIR("tintCrosshair", "crosshairColor", true, DEFAULT_RGB),
        BRACKETS("showBrackets", "bracketsColor", false, DEFAULT_RGB),
        CRIT_CROSSHAIR("critTintCrosshair", "critCrosshairColor", true, DEFAULT_CRIT_RGB),
        CRIT_BRACKETS("critShowBrackets", "critBracketsColor", false, DEFAULT_CRIT_RGB);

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

        public static Part of(boolean critical, boolean brackets) {
            return values()[(critical ? 2 : 0) + (brackets ? 1 : 0)];
        }

        public boolean critical() {
            return this == CRIT_CROSSHAIR || this == CRIT_BRACKETS;
        }

        public boolean brackets() {
            return this == BRACKETS || this == CRIT_BRACKETS;
        }

        public boolean defaultOn() {
            return this.defaultOn;
        }

        public int defaultRgb() {
            return this.defaultRgb;
        }
    }

    static {
        for (Part part : Part.values()) {
            partOn[part.ordinal()] = part.defaultOn;
            partRgb[part.ordinal()] = part.defaultRgb;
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

    public static int hudArgb(boolean criticalHit, boolean brackets) {
        Part part = Part.of(criticalHit && critColorEnabled, brackets);
        return partOn(part) ? 0xFF000000 | partRgb(part) : OFF;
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
        boolean[] legacyOn = {!brackets || coloredBrackets && !cornersOnly, brackets, !brackets || !cornersOnly, brackets};
        int[] legacyRgb = {rgb, coloredBrackets ? rgb : 0xFFFFFF, critRgb, critRgb};
        for (Part part : Part.values()) {
            int index = part.ordinal();
            partOn[index] = parseBoolean(properties.getProperty(part.onKey), legacyOn[index]);
            partRgb[index] = parseHex(properties.getProperty(part.colorKey), legacyRgb[index]);
        }
    }

    public static void save() {
        Properties properties = new Properties();
        properties.setProperty("enabled", Boolean.toString(enabled));
        properties.setProperty("critColorEnabled", Boolean.toString(critColorEnabled));
        for (Part part : Part.values()) {
            properties.setProperty(part.onKey, Boolean.toString(partOn(part)));
            properties.setProperty(part.colorKey, String.format(Locale.ROOT, "#%06X", partRgb(part)));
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
