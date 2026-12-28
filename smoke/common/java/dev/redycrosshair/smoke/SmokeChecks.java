package dev.redycrosshair.smoke;

import com.mojang.blaze3d.platform.InputConstants;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Properties;

public final class SmokeChecks {
    private SmokeChecks() {
    }

    public static Context verify(String guiClassName, String minecraftVersion) {
        FabricLoader loader = FabricLoader.getInstance();
        String outerVersion = loader.getModContainer("redycrosshair")
            .orElseThrow(() -> new IllegalStateException("Universal outer mod was not resolved"))
            .getMetadata().getVersion().getFriendlyString();
        String implementationVersion = loader.getModContainer("redycrosshair_impl")
            .orElseThrow(() -> new IllegalStateException("Nested implementation was not resolved"))
            .getMetadata().getVersion().getFriendlyString();
        String expectedOuterVersion = requiredProperty("redycrosshair.expectedVersion");
        String expectedImplementationVersion = requiredProperty("redycrosshair.expectedImplVersion");
        if (!expectedOuterVersion.equals(outerVersion) || !expectedImplementationVersion.equals(implementationVersion)) {
            throw new IllegalStateException("Wrong Redy Crosshair candidates: outer=" + outerVersion + ", impl=" + implementationVersion);
        }

        try {
            requireMixin(Class.forName(guiClassName));
            requireMixin(Class.forName("net.minecraft.client.gui.screens.options.OptionsScreen"));
            Class.forName("dev.redycrosshair.RedyCrosshairIconButton");
            Class.forName("dev.redycrosshair.RedyCrosshairTargeting");
            requireConfig(Class.forName("dev.redycrosshair.RedyCrosshairConfig"), loader);
            return new Context(requireModMenuBridge(loader), outerVersion, implementationVersion, minecraftVersion);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Expected " + minecraftVersion + " runtime contract is missing", exception);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not read original configuration", exception);
        }
    }

    private static void requireConfig(Class<?> config, FabricLoader loader) throws ReflectiveOperationException, IOException {
        Path path = loader.getConfigDir().resolve("redycrosshair.properties");
        boolean existing = Files.isRegularFile(path);
        if (!existing) {
            config.getMethod("save").invoke(null);
        }
        String original = Files.readString(path);
        try {
            if (existing) {
                writeConfig(loader, "");
                config.getMethod("load").invoke(null);
            }
            requirePartConfig(config, loader);
            requireLegacyColorMigration(config, loader);
            requireDefaultBlending(config);
            requireEnabledConfig(config, loader);
            requireTrueCenter(config, loader);
            requireMalformedConfigRecovery(config, loader);
            requirePresets(config, loader);
        } finally {
            writeConfig(loader, original);
            config.getMethod("load").invoke(null);
        }
    }

    private static void requirePartConfig(Class<?> config, FabricLoader loader) throws ReflectiveOperationException {
        Parts parts = new Parts(config);
        boolean critEnabled = (boolean)config.getMethod("critColorEnabled").invoke(null);
        if (critEnabled || !parts.is("CROSSHAIR", true, 0xFF0000) || !parts.is("BRACKETS", false, 0xFF0000)
            || !parts.is("CRIT_CROSSHAIR", true, 0x0080FF) || !parts.is("CRIT_BRACKETS", false, 0x0080FF)
            || !parts.is("NORMAL", false, 0xFFFFFF) || !parts.is("READY", false, 0x55FF55)
            || !parts.is("SHIELD_CROSSHAIR", true, 0xFFAA00) || !parts.is("SHIELD_BRACKETS", false, 0xFFAA00)) {
            throw new IllegalStateException("Wrong default part colors");
        }
        config.getMethod("setCritColorEnabled", boolean.class).invoke(null, true);
        parts.set("BRACKETS", true, 0x00FF00);
        parts.set("CRIT_CROSSHAIR", false, 0x0080FF);
        parts.set("CRIT_BRACKETS", true, 0x123456);
        if (!parts.is("CROSSHAIR", true, 0xFF0000) || !parts.is("BRACKETS", true, 0x00FF00)
            || !parts.is("CRIT_CROSSHAIR", false, 0x0080FF) || !parts.is("CRIT_BRACKETS", true, 0x123456)) {
            throw new IllegalStateException("Editing one part changed another part");
        }
        config.getMethod("save").invoke(null);
        Properties properties = loadProperties(loader);
        if (!"true".equals(properties.getProperty("critColorEnabled"))
            || !"true".equals(properties.getProperty("showBrackets")) || !"#00FF00".equals(properties.getProperty("bracketsColor"))
            || !"false".equals(properties.getProperty("critTintCrosshair"))
            || !"#123456".equals(properties.getProperty("critBracketsColor"))) {
            throw new IllegalStateException("Part colors were not persisted: " + properties);
        }
        parts.reset();
        config.getMethod("setCritColorEnabled", boolean.class).invoke(null, false);
        config.getMethod("load").invoke(null);
        if (!(boolean)config.getMethod("critColorEnabled").invoke(null) || !parts.is("BRACKETS", true, 0x00FF00)
            || !parts.is("CRIT_CROSSHAIR", false, 0x0080FF) || !parts.is("CRIT_BRACKETS", true, 0x123456)) {
            throw new IllegalStateException("Part colors were not loaded");
        }
        parts.reset();
        config.getMethod("setCritColorEnabled", boolean.class).invoke(null, false);
        config.getMethod("save").invoke(null);
    }

    private static void requireLegacyColorMigration(Class<?> config, FabricLoader loader) throws ReflectiveOperationException {
        Parts parts = new Parts(config);
        writeConfig(loader, "useIndicatorStyle=true\nindicatorCustomColor=true\nindicatorCornersOnly=true\ncolor=#00FF00\ncritColor=#123456\n");
        config.getMethod("load").invoke(null);
        if (!parts.is("CROSSHAIR", false, 0x00FF00) || !parts.is("BRACKETS", true, 0x00FF00)
            || !parts.is("CRIT_CROSSHAIR", false, 0x123456) || !parts.is("CRIT_BRACKETS", true, 0x123456)) {
            throw new IllegalStateException("Colored corners-only brackets were not migrated");
        }
        writeConfig(loader, "useIndicatorStyle=true\nindicatorCustomColor=false\ncolor=#00FF00\n");
        config.getMethod("load").invoke(null);
        if (!parts.is("CROSSHAIR", false, 0x00FF00) || !parts.is("BRACKETS", true, 0xFFFFFF)
            || !parts.is("CRIT_CROSSHAIR", true, 0x0080FF) || !parts.is("CRIT_BRACKETS", true, 0x0080FF)) {
            throw new IllegalStateException("Uncolored brackets were not migrated");
        }
        writeConfig(loader, """
            useIndicatorStyle=true
            indicatorCustomColor=true
            color=#123456
            showBrackets=false
            crosshairColor=#FF00FF
            critTintCrosshair=false
            critBracketsColor=#00FFFF
            """);
        config.getMethod("load").invoke(null);
        if (!parts.is("CROSSHAIR", true, 0xFF00FF) || !parts.is("BRACKETS", false, 0x123456)
            || !parts.is("CRIT_CROSSHAIR", false, 0x0080FF) || !parts.is("CRIT_BRACKETS", true, 0x00FFFF)
            || !parts.is("NORMAL", false, 0xFFFFFF) || !parts.is("SHIELD_CROSSHAIR", true, 0xFFAA00)
            || !parts.is("SHIELD_BRACKETS", false, 0xFFAA00) || !parts.is("READY", false, 0x55FF55)
            || option("SHIELD") != 0 || option("SCALE") != 100 || option("INDICATOR") != 0 || option("TOGGLE_KEY") != -1) {
            throw new IllegalStateException("Per-part settings did not override legacy settings independently");
        }
        parts.reset();
        config.getMethod("save").invoke(null);
    }

    private static void writeConfig(FabricLoader loader, String contents) {
        try {
            Files.writeString(loader.getConfigDir().resolve("redycrosshair.properties"), contents);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not write configuration fixture", exception);
        }
    }

    private record Parts(Class<?> config, Class<?> part) {
        private Parts(Class<?> config) throws ClassNotFoundException {
            this(config, Class.forName("dev.redycrosshair.RedyCrosshairConfig$Part"));
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        private Object part(String name) {
            return Enum.valueOf((Class)this.part, name);
        }

        private boolean is(String name, boolean on, int rgb) throws ReflectiveOperationException {
            return (boolean)this.config.getMethod("partOn", this.part).invoke(null, part(name)) == on
                && (int)this.config.getMethod("partRgb", this.part).invoke(null, part(name)) == rgb;
        }

        private void set(String name, boolean on, int rgb) throws ReflectiveOperationException {
            this.config.getMethod("setPart", this.part, boolean.class, int.class).invoke(null, part(name), on, rgb);
        }

        private void reset() throws ReflectiveOperationException {
            set("CROSSHAIR", true, 0xFF0000);
            set("BRACKETS", false, 0xFF0000);
            set("CRIT_CROSSHAIR", true, 0x0080FF);
            set("CRIT_BRACKETS", false, 0x0080FF);
        }
    }

    private static void requireDefaultBlending(Class<?> config) throws ReflectiveOperationException {
        boolean disabled = (boolean)config.getMethod("disableBlending").invoke(null);
        boolean onlyWhileRedy = (boolean)config.getMethod("disableBlendingOnlyWhileRedy").invoke(null);
        boolean disabledNormally = (boolean)config.getMethod("shouldDisableBlending", boolean.class).invoke(null, false);
        boolean disabledWhileRedy = (boolean)config.getMethod("shouldDisableBlending", boolean.class).invoke(null, true);
        if (!disabled || !onlyWhileRedy || disabledNormally || !disabledWhileRedy) {
            throw new IllegalStateException("Wrong default blending behavior");
        }
    }

    private static void requireEnabledConfig(Class<?> config, FabricLoader loader) throws ReflectiveOperationException {
        if (!(boolean)config.getMethod("enabled").invoke(null)) {
            throw new IllegalStateException("Redy Crosshair should be enabled by default");
        }
        config.getMethod("setEnabled", boolean.class).invoke(null, false);
        if ((boolean)config.getMethod("shouldDisableBlending", boolean.class).invoke(null, true)) {
            throw new IllegalStateException("Disabled Redy Crosshair still changes blending");
        }
        config.getMethod("save").invoke(null);
        config.getMethod("setEnabled", boolean.class).invoke(null, true);
        config.getMethod("load").invoke(null);
        if ((boolean)config.getMethod("enabled").invoke(null)) {
            throw new IllegalStateException("Disabled state was not loaded");
        }
        Properties properties = loadProperties(loader);
        if (!"false".equals(properties.getProperty("enabled"))) {
            throw new IllegalStateException("Disabled state was not persisted");
        }
        config.getMethod("setEnabled", boolean.class).invoke(null, true);
        config.getMethod("save").invoke(null);
    }

    private static void requireTrueCenter(Class<?> config, FabricLoader loader) throws ReflectiveOperationException {
        if ((boolean)config.getMethod("trueCenter").invoke(null)
            || (boolean)config.getMethod("shouldUseTrueCenter").invoke(null)) {
            throw new IllegalStateException("True center should be off by default");
        }
        config.getMethod("setTrueCenter", boolean.class).invoke(null, true);
        config.getMethod("setEnabled", boolean.class).invoke(null, false);
        if ((boolean)config.getMethod("shouldUseTrueCenter").invoke(null)) {
            throw new IllegalStateException("Disabled Redy Crosshair still moves the crosshair");
        }
        config.getMethod("setEnabled", boolean.class).invoke(null, true);
        config.getMethod("save").invoke(null);
        config.getMethod("setTrueCenter", boolean.class).invoke(null, false);
        config.getMethod("load").invoke(null);
        if (!(boolean)config.getMethod("shouldUseTrueCenter").invoke(null)
            || !"true".equals(loadProperties(loader).getProperty("trueCenter"))) {
            throw new IllegalStateException("True center was not persisted");
        }
        config.getMethod("setTrueCenter", boolean.class).invoke(null, false);
        config.getMethod("save").invoke(null);

        Method offset = Class.forName("dev.redycrosshair.TrueCenter")
            .getMethod("offset", int.class, int.class, int.class, int.class);
        float[][] cases = {
            {1920, 4, 232, 15, 0.5F},
            {1920, 3, 312, 15, 1.0F / 3.0F},
            {1366, 2, 334, 15, 0.0F},
            {480, 2, 112, 15, 0.5F}
        };
        for (float[] fixture : cases) {
            float shift = (float)offset.invoke(null, (int)fixture[0], (int)fixture[1], (int)fixture[2], (int)fixture[3]);
            if (Math.abs(shift - fixture[4]) > 1.0E-6F) {
                throw new IllegalStateException("Wrong true-center shift " + shift + " for " + Arrays.toString(fixture));
            }
        }
    }

    private static void requireMalformedConfigRecovery(Class<?> config, FabricLoader loader) throws ReflectiveOperationException {
        writeConfig(loader, """
            scale=201
            gap=-2
            idleOpacity=abc
            targets=9999999999999999999
            shield=maybe
            toggleKey=349
            shieldCrosshairColor=#ZZZZZZ
            opacity=65
            ranged=true
            """);
        config.getMethod("load").invoke(null);
        if (option("SCALE") != 100 || option("GAP") != 0 || option("IDLE_OPACITY") != 40
            || option("TARGETS") != 0 || option("SHIELD") != 0 || option("TOGGLE_KEY") != -1
            || !new Parts(config).is("SHIELD_CROSSHAIR", true, 0xFFAA00)
            || option("OPACITY") != 65 || option("RANGED") != 1) {
            throw new IllegalStateException("Malformed fields did not fall back independently");
        }
        writeConfig(loader, "opacity=22\ncolor=" + '\\' + "u12");
        config.getMethod("load").invoke(null);
        config.getMethod("save").invoke(null);
        if (!"65".equals(loadProperties(loader).getProperty("opacity")) || option("RANGED") != 1) {
            throw new IllegalStateException("Unreadable configuration partially replaced active settings");
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object optionValue(String name) throws ClassNotFoundException {
        return Enum.valueOf((Class)Class.forName("dev.redycrosshair.RedyCrosshairConfig$Option"), name);
    }

    private static int option(String name) throws ReflectiveOperationException {
        Object option = optionValue(name);
        return (int)option.getClass().getMethod("get").invoke(option);
    }

    private static void setOption(String name, int value) throws ReflectiveOperationException {
        Object option = optionValue(name);
        option.getClass().getMethod("set", int.class).invoke(option, value);
    }

    private static void requirePresets(Class<?> config, FabricLoader loader) throws ReflectiveOperationException {
        Method copy = config.getMethod("exportPreset");
        Method paste = config.getMethod("importPreset", String.class);
        writeConfig(loader, """
            enabled=true
            critColorEnabled=true
            disableBlending=false
            disableBlendingOnlyWhileRedy=false
            trueCenter=true
            tintCrosshair=false
            crosshairColor=#123456
            showBrackets=true
            bracketsColor=#090A0B
            critTintCrosshair=false
            critCrosshairColor=#AA00BB
            critShowBrackets=true
            critBracketsColor=#F0F0F0
            tintNormal=true
            normalColor=#000000
            shieldTintCrosshair=false
            shieldCrosshairColor=#112233
            shieldShowBrackets=true
            shieldBracketsColor=#EE3399
            tintReady=true
            readyColor=#FFFFFF
            shield=true
            scale=200
            opacity=0
            outline=true
            bracketSize=50
            gap=-1
            bracketOpacity=76
            targets=3
            ignoreTeam=true
            ignorePets=true
            ignoreStands=true
            indicator=4
            matchColor=true
            solidIndicator=true
            indicatorOpacity=14
            coach=true
            sprintCue=true
            ranged=true
            smartVisibility=true
            idleOpacity=7
            hideContainers=true
            toggleKey=key.keyboard.p
            scene=3
            """);
        Properties expected = loadProperties(loader);
        config.getMethod("load").invoke(null);
        String code = (String)copy.invoke(null);
        config.getMethod("save").invoke(null);
        if (!loadProperties(loader).entrySet().containsAll(expected.entrySet())) {
            throw new IllegalStateException("Saving lost configured colors or options");
        }
        config.getMethod("setEnabled", boolean.class).invoke(null, false);
        setOption("TOGGLE_KEY", InputConstants.KEY_G);
        setOption("SCENE", 4);
        if (!code.equals(copy.invoke(null))) {
            throw new IllegalStateException("Preset included the master switch, toggle key or preview scene");
        }
        writeConfig(loader, "enabled=false\ntoggleKey=key.keyboard.g\nscene=4\n");
        config.getMethod("load").invoke(null);
        String unchanged = (String)copy.invoke(null);
        String truncated = code.substring(0, code.length() - 1);
        String damaged = truncated + (code.endsWith("0") ? "1" : "0");
        for (String invalid : new String[] {null, "", "not a preset", truncated, truncated + "Z", damaged,
            code + "0", "X" + code.substring(1), code.repeat(10)}) {
            if ((boolean)paste.invoke(null, invalid) || !unchanged.equals(copy.invoke(null))
                || (boolean)config.getMethod("enabled").invoke(null) || option("TOGGLE_KEY") != InputConstants.KEY_G || option("SCENE") != 4) {
                throw new IllegalStateException("Malformed preset was accepted or changed settings");
            }
        }
        if (!(boolean)paste.invoke(null, "  " + code + "\n")
            || option("GAP") != -1 || option("SCALE") != 200 || option("COACH") != 1 || option("RANGED") != 1
            || !new Parts(config).is("SHIELD_CROSSHAIR", false, 0x112233)) {
            throw new IllegalStateException("Preset did not restore parts and options");
        }
        expected.setProperty("enabled", "false");
        expected.setProperty("toggleKey", "key.keyboard.g");
        expected.setProperty("scene", "4");
        config.getMethod("save").invoke(null);
        if (!loadProperties(loader).entrySet().containsAll(expected.entrySet())) {
            throw new IllegalStateException("Imported preset lost settings or changed local controls");
        }
        config.getMethod("load").invoke(null);
        if (!code.equals(copy.invoke(null))) {
            throw new IllegalStateException("Preset changed after saving and reloading");
        }
    }

    static Properties loadProperties(FabricLoader loader) {
        Path path = loader.getConfigDir().resolve("redycrosshair.properties");
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(path)) {
            properties.load(reader);
            return properties;
        } catch (IOException exception) {
            throw new IllegalStateException("Could not read saved configuration", exception);
        }
    }

    private static ConfigScreenFactory<?> requireModMenuBridge(FabricLoader loader) {
        ConfigScreenFactory<?> factory = loader.getEntrypoints("modmenu", ModMenuApi.class).stream()
            .map(ModMenuApi::getProvidedConfigScreenFactories)
            .map(factories -> factories.get("redycrosshair"))
            .filter(candidate -> candidate != null)
            .findFirst()
            .orElse(null);
        if (factory == null || !factory.create(null).getClass().getName().equals("dev.redycrosshair.RedyCrosshairScreen")) {
            throw new IllegalStateException("Mod Menu did not receive Redy Crosshair's config screen");
        }
        return factory;
    }

    private static void requireMixin(Class<?> target) {
        for (var method : target.getDeclaredMethods()) {
            if (method.getName().contains("redycrosshair")) {
                return;
            }
        }
        throw new IllegalStateException("Redy Crosshair Mixin was not applied to " + target.getName());
    }

    private static String requiredProperty(String name) {
        String value = System.getProperty(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing system property " + name);
        }
        return value;
    }

    public record Context(
        ConfigScreenFactory<?> configFactory,
        String outerVersion,
        String implementationVersion,
        String minecraftVersion
    ) {
    }
}
