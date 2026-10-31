package dev.redycrosshair.smoke;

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
            Class<?> config = Class.forName("dev.redycrosshair.RedyCrosshairConfig");
            requirePartConfig(config, loader);
            requireLegacyColorMigration(config, loader);
            requireDefaultBlending(config);
            requireEnabledConfig(config, loader);
            requireTrueCenter(config, loader);
            requireMalformedConfigRecovery(config, loader);
            return new Context(requireModMenuBridge(loader), outerVersion, implementationVersion, minecraftVersion);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Expected " + minecraftVersion + " runtime contract is missing", exception);
        }
    }

    private static void requirePartConfig(Class<?> config, FabricLoader loader) throws ReflectiveOperationException {
        Parts parts = new Parts(config);
        boolean critEnabled = (boolean)config.getMethod("critColorEnabled").invoke(null);
        if (critEnabled || !parts.is("CROSSHAIR", true, 0xFF0000) || !parts.is("BRACKETS", false, 0xFF0000)
            || !parts.is("CRIT_CROSSHAIR", true, 0x0080FF) || !parts.is("CRIT_BRACKETS", false, 0x0080FF)
            || parts.hud(true, false) != 0xFFFF0000 || parts.hud(false, true) != 0) {
            throw new IllegalStateException("Wrong default part colors");
        }
        config.getMethod("setCritColorEnabled", boolean.class).invoke(null, true);
        parts.set("BRACKETS", true, 0x00FF00);
        parts.set("CRIT_CROSSHAIR", false, 0x0080FF);
        parts.set("CRIT_BRACKETS", true, 0x123456);
        if (parts.hud(false, false) != 0xFFFF0000 || parts.hud(false, true) != 0xFF00FF00
            || parts.hud(true, false) != 0 || parts.hud(true, true) != 0xFF123456) {
            throw new IllegalStateException("HUD did not use each part's own color");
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

        private int hud(boolean critical, boolean brackets) throws ReflectiveOperationException {
            return (int)this.config.getMethod("hudArgb", boolean.class, boolean.class).invoke(null, critical, brackets);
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
        Path path = loader.getConfigDir().resolve("redycrosshair.properties");
        try {
            Files.writeString(path, "color=" + '\\' + "u12");
        } catch (IOException exception) {
            throw new IllegalStateException("Could not write malformed configuration fixture", exception);
        }
        config.getMethod("load").invoke(null);
        config.getMethod("save").invoke(null);
    }

    private static Properties loadProperties(FabricLoader loader) {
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
