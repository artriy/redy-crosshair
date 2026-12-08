package dev.redycrosshair.smoke;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public final class SmokeClient implements ClientModInitializer {
    private static final int[][] LAYOUTS = {{640, 480, 0}, {854, 480, 0}, {1280, 720, 2}};

    @Override
    public void onInitializeClient() {
        String minecraftVersion = System.getProperty("redycrosshair.expectedMinecraftVersion");
        SmokeChecks.Context context = SmokeChecks.verify("net.minecraft.client.gui.Hud", minecraftVersion);
        Thread smoke = new Thread(() -> run(context), "redycrosshair-" + minecraftVersion + "-smoke");
        smoke.setDaemon(true);
        smoke.start();
    }

    private static void run(SmokeChecks.Context context) {
        Minecraft client = Minecraft.getInstance();
        String minecraftVersion = context.minecraftVersion();
        try {
            await(client, () -> {
                if (client.gui != null && client.gui.screen() instanceof AccessibilityOnboardingScreen onboarding) {
                    onboarding.onClose();
                }
                return client.gui != null && client.gui.screen() != null
                    && client.gui.screen().getClass().getName().equals("net.minecraft.client.gui.screens.TitleScreen");
            }, "title screen");
            onClient(client, () -> {
                Path runDirectory = client.gameDirectory.toPath().toRealPath();
                if (!runDirectory.endsWith(Path.of("build", "smoke-run-" + minecraftVersion))
                    || !client.getLevelSource().getBaseDir().toAbsolutePath().normalize().startsWith(runDirectory)) {
                    throw new IllegalStateException("Smoke refuses world creation outside its build directory: " + runDirectory);
                }
                client.gui.setScreen(context.configFactory().create(client.gui.screen()));
                return null;
            });
            await(client, () -> client.gui.screen() != null
                && client.gui.screen().getClass().getName().equals("dev.redycrosshair.RedyCrosshairScreen"), "settings preview");
            Screen preview = onClient(client, () -> client.gui.screen());
            Thread.sleep(2_000L);
            onClient(client, () -> {
                if (client.gui.screen() != preview) {
                    throw new IllegalStateException("Settings screen closed while rendering preview");
                }
                clickWidget(preview, "redycrosshair.custom");
                AbstractWidget wheel = (AbstractWidget)preview.children().stream()
                    .filter(child -> child.getClass().getName().equals("dev.redycrosshair.ColorWheelWidget"))
                    .findFirst().orElseThrow(() -> new IllegalStateException("Settings color wheel is missing"));
                EditBox hex = (EditBox)preview.children().stream()
                    .filter(child -> child instanceof EditBox box
                        && box.getMessage().getContents() instanceof TranslatableContents text
                        && text.getKey().equals("redycrosshair.hex"))
                    .findFirst().orElseThrow(() -> new IllegalStateException("Settings hex input is missing"));
                MouseButtonInfo left = new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0);
                MouseButtonEvent center = new MouseButtonEvent(wheel.getX() + (wheel.getWidth() - 1) / 2.0,
                    wheel.getY() + (wheel.getWidth() - 1) / 2.0, left);
                if (!preview.mouseClicked(center, false) || hexRgb(hex) != 0xFFFFFF) {
                    throw new IllegalStateException("Color wheel click did not select white: " + hex.getValue());
                }
                preview.mouseReleased(center);
                MouseButtonEvent dark = new MouseButtonEvent(wheel.getX(), wheel.getY() + wheel.getHeight() - 6, left);
                if (!preview.mouseClicked(dark, false) || hexRgb(hex) != 0x000000) {
                    throw new IllegalStateException("Brightness click did not select black: " + hex.getValue());
                }
                MouseButtonEvent bright = new MouseButtonEvent(wheel.getX() + wheel.getWidth() - 1, dark.y(), left);
                if (!preview.mouseDragged(bright, wheel.getWidth() - 1, 0) || hexRgb(hex) != 0xFFFFFF) {
                    throw new IllegalStateException("Brightness drag did not restore white: " + hex.getValue());
                }
                preview.mouseReleased(bright);
                MouseButtonEvent red = new MouseButtonEvent(wheel.getX() + wheel.getWidth() - 0.5, center.y(), left);
                if (!preview.mouseClicked(red, false) || hexRgb(hex) != 0xFF0000) {
                    throw new IllegalStateException("Color wheel did not select saturated red: " + hex.getValue());
                }
                preview.mouseReleased(red);
                preview.setFocused(hex);
                if (!preview.keyPressed(SmokeWidgets.enterKey())
                    || SmokeWidgets.isVisible(wheel) || client.gui.screen() != preview
                    || !(preview.getFocused() instanceof AbstractWidget focused
                        && focused.getMessage().getContents() instanceof TranslatableContents text
                        && text.getKey().equals("redycrosshair.custom"))) {
                    throw new IllegalStateException("Enter in the hex field did not close the picker back to its custom chip");
                }
                System.out.println("REDY_COLOR_INPUT_OK wheel=click brightness=click-and-drag hex=synchronized picker=enter-closed");
                return null;
            });
            capture(client, minecraftVersion + "-preview.png");
            checkLayouts(client, preview, minecraftVersion);
            System.out.println("REDY_PREVIEW_OK minecraft=" + minecraftVersion + " screenshot=" + minecraftVersion + "-preview.png");
            onClient(client, () -> {
                preview.onClose();
                Screen parent = client.gui.screen();
                if (parent == null || !parent.getClass().getName().equals("net.minecraft.client.gui.screens.TitleScreen")) {
                    throw new IllegalStateException("Mod Menu settings did not return to its title parent");
                }
                OptionsScreen options = new OptionsScreen(parent, client.options);
                client.gui.setScreen(options);
                var logoButtons = options.children().stream().filter(child -> child instanceof Button button
                    && button.getMessage().getContents() instanceof TranslatableContents text
                    && text.getKey().equals("redycrosshair.options")).toList();
                if (logoButtons.size() != 1) {
                    throw new IllegalStateException("Initialized OptionsScreen must contain exactly one Redy logo button");
                }
                Button logo = (Button)logoButtons.getFirst();
                if (!options.mouseClicked(new MouseButtonEvent(logo.getX() + logo.getWidth() / 2.0,
                    logo.getY() + logo.getHeight() / 2.0, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0)), false)
                    || client.gui.screen() == null
                    || !client.gui.screen().getClass().getName().equals("dev.redycrosshair.RedyCrosshairScreen")) {
                    throw new IllegalStateException("Options logo mouse dispatch did not open settings");
                }
                client.gui.screen().onClose();
                if (client.gui.screen() != options) {
                    throw new IllegalStateException("Options settings onClose did not return to its parent");
                }
                System.out.println("REDY_OPTIONS_NAV_OK logo=mouse-dispatched close=parent-restored");
                return null;
            });
            onClient(client, () -> {
                CreateWorldScreen.testWorld(client, () -> {
                    throw new IllegalStateException("Smoke test-world creation was cancelled");
                });
                if (!(client.gui.screen() instanceof CreateWorldScreen create)) {
                    throw new IllegalStateException("Vanilla testWorld did not open CreateWorldScreen");
                }
                create.getUiState().setName("Redy " + minecraftVersion + " smoke");
                create.getUiState().setSeed("263");
                Method onCreate = CreateWorldScreen.class.getDeclaredMethod("onCreate");
                onCreate.setAccessible(true);
                onCreate.invoke(create);
                return null;
            });
            await(client, () -> {
                if (client.gui.screen() instanceof ConfirmScreen confirmation
                    && confirmation.getTitle().getContents() instanceof TranslatableContents title
                    && (title.getKey().equals("selectWorld.warning.experimental.title")
                        || title.getKey().equals("selectWorld.warning.deprecated.title"))) {
                    Button proceed = (Button)confirmation.children().stream()
                        .filter(child -> child instanceof Button button && button.getMessage().equals(CommonComponents.GUI_YES))
                        .findFirst().orElseThrow(() -> new IllegalStateException("Test-world warning has no confirmation button"));
                    if (!confirmation.mouseClicked(new MouseButtonEvent(proceed.getX() + proceed.getWidth() / 2.0,
                        proceed.getY() + proceed.getHeight() / 2.0, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0)), false)) {
                        throw new IllegalStateException("Test-world warning confirmation was rejected");
                    }
                }
                return client.level != null && client.player != null && client.gameMode != null
                    && client.gui.screen() == null && client.player.connection.getPlayerInfo(client.player.getUUID()) != null;
            }, "flat test-world player");
            onClient(client, () -> {
                GameplayChecks.run(client, minecraftVersion);
                return null;
            });
            Thread.sleep(2_000L);
            capture(client, minecraftVersion + "-gameplay.png");
            System.out.println(
                "REDY_CROSSHAIR_SMOKE_OK minecraft=" + context.minecraftVersion()
                    + " outer=" + context.outerVersion()
                    + " impl=" + context.implementationVersion()
                    + " preview=rendered gameplay=checked rendering=extracted screenshot=" + minecraftVersion + "-gameplay.png"
            );
            onClient(client, () -> {
                client.stop();
                return null;
            });
        } catch (Throwable throwable) {
            throwable.printStackTrace();
            client.execute(client::stop);
            System.exit(1);
        }
    }

    private static <T> T onClient(Minecraft client, Callable<T> action) throws Exception {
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

    private static void await(Minecraft client, Callable<Boolean> ready, String description) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(120L);
        while (!onClient(client, ready)) {
            if (System.nanoTime() >= deadline) {
                String currentScreen = onClient(client, () -> client.gui.screen() == null
                    ? "none" : client.gui.screen().getClass().getName());
                throw new IllegalStateException("Timed out waiting for " + description + "; current screen: " + currentScreen);
            }
            Thread.sleep(50L);
        }
    }

    private static int hexRgb(EditBox input) {
        String hex = input.getValue();
        return Integer.parseInt(hex, hex.startsWith("#") ? 1 : 0, hex.length(), 16);
    }

    private static void checkLayouts(Minecraft client, Screen preview, String minecraftVersion) throws Exception {
        int savedScale = onClient(client, () -> client.options.guiScale().get());
        int[][] sizes = new int[LAYOUTS.length + 1][];
        System.arraycopy(LAYOUTS, 0, sizes, 0, LAYOUTS.length);
        sizes[LAYOUTS.length] = new int[] {854, 480, savedScale};
        String[] pickerHex = new String[1];
        for (int i = 0; i < sizes.length; i++) {
            int[] layout = sizes[i];
            onClient(client, () -> {
                client.options.guiScale().set(layout[2]);
                client.getWindow().setWindowed(layout[0], layout[1]);
                client.resizeGui();
                return null;
            });
            await(client, () -> client.getWindow().getWidth() == layout[0] && client.getWindow().getHeight() == layout[1]
                && client.gui.screen() == preview && preview.width == client.getWindow().getGuiScaledWidth()
                && preview.height == client.getWindow().getGuiScaledHeight(), "window " + layout[0] + "x" + layout[1]);
            if (i < LAYOUTS.length) {
                String size = preview.width + "x" + preview.height;
                if (i == 1) {
                    onClient(client, () -> {
                        EditBox hex = (EditBox)preview.children().stream()
                            .filter(child -> child instanceof EditBox box && SmokeWidgets.isVisible(box))
                            .findFirst().orElseThrow(() -> new IllegalStateException("Picker closed during resize"));
                        if (!hex.getValue().equals(pickerHex[0])) {
                            throw new IllegalStateException("Picker changed from " + pickerHex[0] + " to '" + hex.getValue() + "' on resize");
                        }
                        requireLayout(preview, size + " picker");
                        clickWidget(preview, "gui.back");
                        return null;
                    });
                }
                onClient(client, () -> {
                    requireLayout(preview, size);
                    return null;
                });
                Thread.sleep(500L);
                capture(client, minecraftVersion + "-preview-" + size + ".png");
                if (i == 0) {
                    onClient(client, () -> {
                        clickWidget(preview, "redycrosshair.custom");
                        requireLayout(preview, size + " picker");
                        pickerHex[0] = ((EditBox)preview.children().stream()
                            .filter(child -> child instanceof EditBox box && SmokeWidgets.isVisible(box)).findFirst().orElseThrow()).getValue();
                        if (!pickerHex[0].matches("#[0-9A-F]{6}")) {
                            throw new IllegalStateException("Picker opened without a color: '" + pickerHex[0] + "'");
                        }
                        return null;
                    });
                }
                System.out.println("REDY_LAYOUT_OK gui=" + size + " screenshot=" + minecraftVersion + "-preview-" + size + ".png");
            }
        }
    }

    private static void requireLayout(Screen screen, String size) {
        List<AbstractWidget> widgets = screen.children().stream()
            .filter(child -> child instanceof AbstractWidget widget && SmokeWidgets.isVisible(widget))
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

    private static void clickWidget(Screen screen, String translationKey) {
        AbstractWidget target = screen.children().stream()
            .filter(child -> child instanceof AbstractWidget widget
                && widget.getMessage().getContents() instanceof TranslatableContents text
                && text.getKey().equals(translationKey))
            .map(AbstractWidget.class::cast)
            .findFirst().orElseThrow(() -> new IllegalStateException("Settings widget is missing: " + translationKey));
        MouseButtonEvent click = new MouseButtonEvent(target.getX() + target.getWidth() / 2.0,
            target.getY() + target.getHeight() / 2.0, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0));
        if (!screen.mouseClicked(click, false)) {
            throw new IllegalStateException("Settings widget rejected a click: " + translationKey);
        }
        screen.mouseReleased(click);
    }

    private static String describe(AbstractWidget widget) {
        return widget.getMessage().getString() + " [" + widget.getX() + "," + widget.getY() + " " + widget.getWidth() + "x" + widget.getHeight() + "]";
    }

    private static void capture(Minecraft client, String filename) throws Exception {
        CompletableFuture<Void> captured = new CompletableFuture<>();
        onClient(client, () -> {
            Path screenshot = client.gameDirectory.toPath().resolve("screenshots").resolve(filename);
            Files.deleteIfExists(screenshot);
            Screenshot.grab(client.gameDirectory, filename, client.gameRenderer.mainRenderTarget(), 1, message -> {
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
