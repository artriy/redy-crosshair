package dev.redycrosshair.smoke;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

final class SettingsChecks {
    private static final int[][] LAYOUTS = {{640, 480, 0}, {854, 480, 0}, {1280, 720, 2}};
    private static final String CROSSHAIR = "redycrosshair.part.crosshair";
    private static final String BRACKETS = "redycrosshair.part.brackets";
    private static final String CRIT_CROSSHAIR = "redycrosshair.part.crit_crosshair";
    private static final String CRIT_BRACKETS = "redycrosshair.part.crit_brackets";
    private static final String HEX = "redycrosshair.hex";
    private static final String RGB = "redycrosshair.rgb";
    private static final String FORMAT = "redycrosshair.format";
    private static final String WHEEL = "redycrosshair.color_wheel";
    private final Minecraft client;
    private final SmokeChecks.Context context;
    private final Screen parent;
    private final Properties expected = SmokeChecks.loadProperties(FabricLoader.getInstance());
    private Screen preview;

    private SettingsChecks(Minecraft client, SmokeChecks.Context context) {
        this.client = client;
        this.context = context;
        this.parent = SmokeInput.current(client);
    }

    static void previewOnly(SmokeChecks.Context context) {
        Thread smoke = new Thread(() -> {
            Minecraft client = Minecraft.getInstance();
            try {
                run(client, context);
                System.out.println("REDY_CROSSHAIR_SMOKE_OK minecraft=" + context.minecraftVersion()
                    + " outer=" + context.outerVersion() + " impl=" + context.implementationVersion() + " preview=rendered");
                client.execute(client::stop);
            } catch (Throwable throwable) {
                throwable.printStackTrace();
                System.exit(1);
            }
        }, "redycrosshair-preview-smoke");
        smoke.setDaemon(true);
        smoke.start();
    }

    static void run(Minecraft client, SmokeChecks.Context context) throws Exception {
        await(client, () -> {
            if (SmokeInput.current(client) instanceof AccessibilityOnboardingScreen onboarding) {
                onboarding.onClose();
            }
            return SmokeInput.current(client) instanceof TitleScreen && !SmokeInput.hasOverlay(client);
        }, "title screen");
        Path config = FabricLoader.getInstance().getConfigDir().resolve("redycrosshair.properties");
        String saved = Files.readString(config);
        SettingsChecks checks = onClient(client, () -> new SettingsChecks(client, context));
        try {
            onClient(client, () -> {
                checks.open();
                return null;
            });
            checks.snapshot("defaults", false);
            onClient(client, () -> {
                checks.checkEdits();
                return null;
            });
            checks.snapshot("picker", true);
            onClient(client, () -> {
                checks.configureNormal();
                return null;
            });
            checks.snapshot("preview", false);
            checks.checkLayouts();
            checks.checkFeatures();
            onClient(client, () -> {
                checks.preview.onClose();
                checks.requireSaved("closing after resize");
                return null;
            });
            System.out.println("REDY_PREVIEW_OK minecraft=" + context.minecraftVersion() + " screenshot=" + context.minecraftVersion() + "-preview.png");
        } finally {
            onClient(client, () -> {
                Files.writeString(config, saved);
                Class.forName("dev.redycrosshair.RedyCrosshairConfig").getMethod("load").invoke(null);
                return null;
            });
        }
    }

    private void open() {
        preview = context.configFactory().create(parent);
        SmokeInput.open(client, preview);
        if (SmokeInput.current(client) != preview || !preview.getClass().getName().equals("dev.redycrosshair.RedyCrosshairScreen")) {
            throw new IllegalStateException("Mod Menu did not open Redy Crosshair settings");
        }
    }

    private void reopen(String action) {
        click("gui.done");
        requireSaved(action);
        open();
    }

    private void requireSaved(String action) {
        if (SmokeInput.current(client) != parent) {
            throw new IllegalStateException(action + " did not return to the title parent");
        }
        Properties actual = SmokeChecks.loadProperties(FabricLoader.getInstance());
        if (!expected.equals(actual)) {
            throw new IllegalStateException(action + " saved " + actual + ", expected " + expected);
        }
    }

    private void checkEdits() {
        click(CRIT_BRACKETS);
        widget(HEX);
        closeWithKey(InputConstants.KEY_ESCAPE, CRIT_BRACKETS);
        click(BRACKETS);
        back(BRACKETS);
        reopen("Opening disabled parts without editing");

        checkWheel();
        click(CROSSHAIR);
        click(FORMAT);
        typeValue(RGB, "18,52,171");
        click(FORMAT);
        requireHex("#1234AB");
        click(FORMAT);
        typeValue(RGB, "256,12,22");
        SmokeInput.press(preview, InputConstants.KEY_RETURN);
        click(FORMAT);
        requireHex("#1234AB");
        click("redycrosshair.reset");
        requireHex("#FF0000");
        click("redycrosshair.color.green");
        back(CROSSHAIR);
        click(BRACKETS);
        typeValue(HEX, "#1234AB");
        closeWithKey(InputConstants.KEY_RETURN, BRACKETS);
        click(CRIT_CROSSHAIR);
        click("redycrosshair.color.aqua");
        back(CRIT_CROSSHAIR);
        expected.setProperty("crosshairColor", "#55FF55");
        expected.setProperty("showBrackets", "true");
        expected.setProperty("bracketsColor", "#1234AB");
        expected.setProperty("critColorEnabled", "true");
        expected.setProperty("critCrosshairColor", "#55FFFF");
        reopen("Assigning a critical crosshair while overrides are disabled");
        click("redycrosshair.critical.off");
        click(CRIT_BRACKETS);
        click("redycrosshair.color.orange");
        requireHex("#FFAA00");
        expected.setProperty("critShowBrackets", "true");
        expected.setProperty("critBracketsColor", "#FFAA00");
        reopen("Done with four independent parts and the picker open");

        click(BRACKETS);
        requireHex("#1234AB");
        typeValue(HEX, "#12");
        SmokeInput.press(preview, InputConstants.KEY_RETURN);
        widget(HEX);
        reopen("Submitting incomplete hex");
        click("redycrosshair.critical.off");
        expected.setProperty("critColorEnabled", "false");
        reopen("Disabling critical colors");
        click("redycrosshair.critical.on");
        click("redycrosshair.master.off");
        expected.setProperty("critColorEnabled", "true");
        expected.setProperty("enabled", "false");
        reopen("Restoring critical colors and disabling the master switch");
        click("redycrosshair.master.on");
        click(BRACKETS);
        requireHex("#1234AB");
        click("redycrosshair.off");
        back(BRACKETS);
        click("redycrosshair.solid.always");
        click("redycrosshair.position.true_center");
        expected.setProperty("enabled", "true");
        expected.setProperty("showBrackets", "false");
        expected.setProperty("disableBlendingOnlyWhileRedy", "false");
        expected.setProperty("trueCenter", "true");
        reopen("Turning off target brackets and setting solid true center");
        click(CROSSHAIR);
        requireHex("#55FF55");
        back(CROSSHAIR);
        click(CRIT_CROSSHAIR);
        requireHex("#55FFFF");
        back(CRIT_CROSSHAIR);
        click(CRIT_BRACKETS);
        requireHex("#FFAA00");
        System.out.println("REDY_COLOR_INPUT_OK wheel=click brightness=click-and-drag hex=synchronized picker=enter-closed parts=independent");
    }

    private void configureNormal() {
        click("redycrosshair.color.white");
        back(CRIT_BRACKETS);
        click(CROSSHAIR);
        click("redycrosshair.color.red");
        expected.setProperty("crosshairColor", "#FF0000");
        expected.setProperty("critBracketsColor", "#FFFFFF");
        reopen("Configuring the normal preview");
    }

    private void checkFeatures() throws Exception {
        String[] pages = {"style", "targets", "combat", "setup"};
        for (String page : pages) {
            onClient(client, () -> {
                click("redycrosshair.tab." + page);
                click("redycrosshair.setting.scene");
                switch (page) {
                    case "style" -> {
                        click("redycrosshair.part.normal");
                        click("redycrosshair.color.yellow");
                        back("redycrosshair.part.normal");
                        expected.setProperty("tintNormal", "true");
                        expected.setProperty("normalColor", "#FFFF55");
                        enable("outline", "outline");
                        slider("scale", "scale", 50, 200);
                        slider("opacity", "opacity", 0, 100);
                        slider("bracket_size", "bracketSize", 50, 200);
                        slider("gap", "gap", -1, 8);
                        slider("bracket_opacity", "bracketOpacity", 0, 100);
                    }
                    case "targets" -> {
                        click("redycrosshair.setting.targets");
                        expected.setProperty("targets", "1");
                        enable("ignore_team", "ignoreTeam");
                        enable("ignore_pets", "ignorePets");
                        enable("ignore_stands", "ignoreStands");
                        click("redycrosshair.part.shield_brackets");
                        click("redycrosshair.color.aqua");
                        back("redycrosshair.part.shield_brackets");
                        click("redycrosshair.shield.off");
                        click("redycrosshair.shield.on");
                        click("redycrosshair.part.shield_brackets");
                        requireHex("#55FFFF");
                        back("redycrosshair.part.shield_brackets");
                        expected.setProperty("shield", "true");
                        expected.setProperty("shieldShowBrackets", "true");
                        expected.setProperty("shieldBracketsColor", "#55FFFF");
                    }
                    case "combat" -> {
                        enable("coach", "coach");
                        enable("sprint_cue", "sprintCue");
                        enable("ranged", "ranged");
                        enable("match_color", "matchColor");
                        enable("solid_indicator", "solidIndicator");
                        slider("indicator_opacity", "indicatorOpacity", 0, 100);
                        click("redycrosshair.part.ready");
                        click("redycrosshair.color.green");
                        back("redycrosshair.part.ready");
                        expected.setProperty("tintReady", "true");
                        expected.setProperty("readyColor", "#55FF55");
                        for (int i = 0; i < 3; i++) {
                            click("redycrosshair.setting.indicator");
                        }
                        expected.setProperty("indicator", "3");
                    }
                    case "setup" -> {
                        enable("smart_visibility", "smartVisibility");
                        enable("hide_containers", "hideContainers");
                        slider("idle_opacity", "idleOpacity", 0, 100);
                        click("redycrosshair.setting.toggle_key");
                        SmokeInput.press(preview, InputConstants.KEY_U);
                        click("redycrosshair.setting.toggle_key");
                        SmokeInput.press(preview, InputConstants.KEY_ESCAPE);
                        click("redycrosshair.setting.toggle_key");
                        SmokeInput.press(preview, InputConstants.KEY_K);
                        expected.setProperty("toggleKey", "key.keyboard.k");
                        widget("redycrosshair.copy");
                        widget("redycrosshair.paste");
                    }
                }
                requireLayout(preview, page);
                return null;
            });
            if (context.minecraftVersion().equals("26.4")) {
                Thread.sleep(250);
                capture(client, context.minecraftVersion() + "-" + page + ".png");
            }
        }
        onClient(client, () -> {
            expected.setProperty("scene", "4");
            reopen("Changing styles, targets, combat and setup");
            click("redycrosshair.setting.scene");
            expected.setProperty("scene", "0");
            click("redycrosshair.tab.style");
            for (String control : List.of("scale", "bracket_size", "gap")) {
                AbstractWidget slider = widget("redycrosshair.setting." + control);
                clickAt(slider.getRight() - 1, slider.getY() + slider.getHeight() / 2.0, control);
            }
            expected.setProperty("scale", "200");
            expected.setProperty("bracketSize", "200");
            expected.setProperty("gap", "8");
            click("redycrosshair.tab.combat");
            return null;
        });
        if (context.minecraftVersion().equals("26.4")) {
            Thread.sleep(250);
            capture(client, "26.4-max-corners.png");
        }
        onClient(client, () -> {
            click("redycrosshair.tab.style");
            click("redycrosshair.part.normal");
            requireHex("#FFFF55");
            click("redycrosshair.off");
            expected.setProperty("tintNormal", "false");
            click("redycrosshair.tab.colors");
            if (visible(WHEEL) != null) {
                throw new IllegalStateException("Color picker stayed open over another page");
            }
            return null;
        });
        System.out.println("REDY_SETTINGS_FEATURES_OK sliders=drag,keyboard pages=style,targets,combat,setup key=bind,clear,rebind scenes=all");
    }

    private void enable(String control, String property) {
        AbstractWidget button = widget("redycrosshair.setting." + control);
        double y = button.getY() + button.getHeight() / 2.0;
        clickAt(button.getX() + button.getWidth() * 0.25, y, control);
        clickAt(button.getX() + button.getWidth() * 0.75, y, control);
        expected.setProperty(property, "true");
    }

    private void slider(String name, String property, int min, int max) {
        AbstractWidget button = widget("redycrosshair.setting." + name);
        double y = button.getY() + button.getHeight() / 2.0;
        if (!SmokeInput.down(preview, button.getX(), y)
            || !SmokeInput.drag(preview, button.getRight() - 1, y, button.getWidth() - 1)) {
            throw new IllegalStateException("Slider rejected drag: " + name);
        }
        SmokeInput.release(preview, button.getRight() - 1, y);
        int value = min + Math.round((max - min) * 0.65f);
        for (int i = max; i > value; i--) {
            if (!SmokeInput.press(preview, InputConstants.KEY_LEFT)) {
                throw new IllegalStateException("Slider rejected keyboard change: " + name);
            }
        }
        expected.setProperty(property, Integer.toString(value));
    }

    private void checkWheel() {
        click(CROSSHAIR);
        AbstractWidget wheel = widget(WHEEL);
        AbstractWidget slider = widget("redycrosshair.brightness");
        double centerY = wheel.getY() + (wheel.getHeight() - 1) / 2.0;
        clickAt(wheel.getX() + (wheel.getWidth() - 1) / 2.0, centerY, WHEEL);
        requireHex("#FFFFFF");
        double y = slider.getY() + slider.getHeight() / 2.0;
        if (!SmokeInput.down(preview, slider.getX(), y)) {
            throw new IllegalStateException("Brightness rejected a click");
        }
        requireHex("#000000");
        if (!SmokeInput.drag(preview, slider.getRight() - 1, y, slider.getWidth() - 1)) {
            throw new IllegalStateException("Brightness rejected a drag");
        }
        requireHex("#FFFFFF");
        SmokeInput.release(preview, slider.getRight() - 1, y);
        clickAt(wheel.getRight() - 0.5, centerY, WHEEL);
        requireHex("#FF0000");
        click(HEX);
        closeWithKey(InputConstants.KEY_RETURN, CROSSHAIR);
    }

    private void typeValue(String key, String value) {
        click(key);
        EditBox box = (EditBox)widget(key);
        box.moveCursorToEnd(false);
        box.setHighlightPos(0);
        for (int i = 0; i < value.length(); i++) {
            if (!SmokeInput.type(preview, value.charAt(i))) {
                throw new IllegalStateException(key + " rejected input: " + value);
            }
        }
        if (!value.equals(box.getValue())) {
            throw new IllegalStateException("Expected " + value + ", got " + box.getValue());
        }
    }

    private void requireHex(String expectedHex) {
        String actual = ((EditBox)widget(HEX)).getValue();
        if (!actual.equals(expectedHex)) {
            throw new IllegalStateException("Expected picker hex " + expectedHex + ", got '" + actual + "'");
        }
    }

    private void closeWithKey(int key, String part) {
        if (!SmokeInput.press(preview, key)) {
            throw new IllegalStateException("Picker rejected key " + key);
        }
        requireClosed(part);
    }

    private void back(String part) {
        click("gui.back");
        requireClosed(part);
    }

    private void requireClosed(String part) {
        if (visible(WHEEL) != null || visible(HEX) != null || preview.getFocused() != widget(part)) {
            throw new IllegalStateException("Picker did not close and restore focus to " + part);
        }
    }

    private AbstractWidget visible(String key) {
        if (SmokeInput.current(client) != preview) {
            throw new IllegalStateException("Settings closed unexpectedly before " + key);
        }
        for (var child : preview.children()) {
            if (child instanceof AbstractWidget widget && SmokeInput.visible(widget)
                && widget.getMessage().getContents() instanceof TranslatableContents text && text.getKey().equals(key)) {
                return widget;
            }
        }
        return null;
    }

    private AbstractWidget widget(String key) {
        AbstractWidget widget = visible(key);
        if (widget == null) {
            throw new IllegalStateException("Settings widget is missing: " + key);
        }
        return widget;
    }

    private void click(String key) {
        AbstractWidget target = widget(key);
        clickAt(target.getX() + target.getWidth() / 2.0, target.getY() + target.getHeight() / 2.0, key);
    }

    private void clickAt(double x, double y, String key) {
        if (!SmokeInput.down(preview, x, y)) {
            throw new IllegalStateException("Settings widget rejected a click: " + key);
        }
        SmokeInput.release(preview, x, y);
    }

    private void checkLayouts() throws Exception {
        int[] original = onClient(client, () -> new int[] {client.getWindow().getWidth(), client.getWindow().getHeight(), client.options.guiScale().get()});
        try {
            for (int i = 0; i < LAYOUTS.length; i++) {
                resize(LAYOUTS[i]);
                String size = onClient(client, () -> preview.width + "x" + preview.height);
                if (i > 0) {
                    snapshot("picker-" + size, true);
                    onClient(client, () -> {
                        requireHex("#55FFFF");
                        back(CRIT_CROSSHAIR);
                        return null;
                    });
                }
                snapshot("preview-" + size, false);
                onClient(client, () -> {
                    for (String page : List.of("style", "targets", "combat", "setup", "colors")) {
                        click("redycrosshair.tab." + page);
                        requireLayout(preview, page + " " + size);
                    }
                    return null;
                });
                if (i < LAYOUTS.length - 1) {
                    onClient(client, () -> {
                        click(CRIT_CROSSHAIR);
                        requireHex("#55FFFF");
                        return null;
                    });
                }
                if (i == 0) {
                    snapshot("picker-" + size, true);
                }
                System.out.println("REDY_LAYOUT_OK gui=" + size + " screenshot=" + context.minecraftVersion() + "-preview-" + size + ".png");
            }
        } finally {
            resize(original);
        }
    }

    private void resize(int[] layout) throws Exception {
        onClient(client, () -> {
            client.options.guiScale().set(layout[2]);
            client.getWindow().setWindowed(layout[0], layout[1]);
            SmokeInput.resize(client);
            return null;
        });
        await(client, () -> client.getWindow().getWidth() == layout[0] && client.getWindow().getHeight() == layout[1]
            && SmokeInput.current(client) == preview && preview.width == client.getWindow().getGuiScaledWidth()
            && preview.height == client.getWindow().getGuiScaledHeight(), "window " + layout[0] + "x" + layout[1]);
    }

    private void snapshot(String name, boolean picker) throws Exception {
        Thread.sleep(500L);
        onClient(client, () -> {
            widget(CROSSHAIR);
            widget(BRACKETS);
            widget(CRIT_CROSSHAIR);
            widget(CRIT_BRACKETS);
            widget("gui.done");
            if (picker) {
                widget(WHEEL);
                widget(HEX);
                widget("redycrosshair.brightness");
                widget("redycrosshair.reset");
            } else {
                widget("redycrosshair.solid.always");
                widget("redycrosshair.position.true_center");
            }
            requireLayout(preview, name);
            return null;
        });
        capture(client, context.minecraftVersion() + "-" + name + ".png");
    }

    private static void requireLayout(Screen screen, String size) {
        List<AbstractWidget> widgets = screen.children().stream()
            .filter(child -> child instanceof AbstractWidget widget && SmokeInput.visible(widget))
            .map(AbstractWidget.class::cast)
            .toList();
        for (int i = 0; i < widgets.size(); i++) {
            AbstractWidget widget = widgets.get(i);
            if (widget.getX() < 0 || widget.getY() < 0 || widget.getRight() > screen.width || widget.getBottom() > screen.height) {
                throw new IllegalStateException(size + ": " + describe(widget) + " leaves the screen");
            }
            for (int j = i + 1; j < widgets.size(); j++) {
                AbstractWidget other = widgets.get(j);
                if (widget.getX() < other.getRight() && other.getX() < widget.getRight()
                    && widget.getY() < other.getBottom() && other.getY() < widget.getBottom()) {
                    throw new IllegalStateException(size + ": " + describe(widget) + " overlaps " + describe(other));
                }
            }
        }
    }

    private static String describe(AbstractWidget widget) {
        return widget.getMessage().getString() + " [" + widget.getX() + "," + widget.getY() + " " + widget.getWidth() + "x" + widget.getHeight() + "]";
    }

    static <T> T onClient(Minecraft client, Callable<T> action) throws Exception {
        CompletableFuture<T> completion = new CompletableFuture<>();
        client.execute(() -> {
            try {
                completion.complete(action.call());
            } catch (Throwable throwable) {
                completion.completeExceptionally(throwable);
            }
        });
        try {
            return completion.get(120L, TimeUnit.SECONDS);
        } catch (TimeoutException exception) {
            throw new IllegalStateException("Minecraft client thread did not complete its smoke step within 120 seconds", exception);
        }
    }

    static void await(Minecraft client, Callable<Boolean> ready, String description) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(120L);
        while (!onClient(client, ready)) {
            if (System.nanoTime() >= deadline) {
                Screen screen = onClient(client, () -> SmokeInput.current(client));
                String current = screen == null ? "none" : screen.getClass().getName();
                throw new IllegalStateException("Timed out waiting for " + description + "; current screen: " + current);
            }
            Thread.sleep(50L);
        }
    }

    static void capture(Minecraft client, String filename) throws Exception {
        CompletableFuture<Void> captured = new CompletableFuture<>();
        onClient(client, () -> {
            Path screenshot = client.gameDirectory.toPath().resolve("screenshots").resolve(filename);
            Files.deleteIfExists(screenshot);
            SmokeInput.grab(client, filename, message -> {
                try {
                    if (!Files.isRegularFile(screenshot) || Files.size(screenshot) <= 8L) {
                        throw new IllegalStateException("Engine screenshot failed: " + message.getString());
                    }
                    captured.complete(null);
                } catch (Throwable throwable) {
                    captured.completeExceptionally(throwable);
                }
            });
            return null;
        });
        try {
            captured.get(30L, TimeUnit.SECONDS);
        } catch (TimeoutException exception) {
            throw new IllegalStateException("Engine screenshot did not finish within 30 seconds: " + filename, exception);
        }
    }
}
