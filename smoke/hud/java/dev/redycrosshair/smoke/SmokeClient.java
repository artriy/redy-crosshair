package dev.redycrosshair.smoke;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.lang.reflect.Method;
import java.nio.file.Path;

import static dev.redycrosshair.smoke.SettingsChecks.await;
import static dev.redycrosshair.smoke.SettingsChecks.capture;
import static dev.redycrosshair.smoke.SettingsChecks.onClient;

public final class SmokeClient implements ClientModInitializer {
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
            SettingsChecks.run(client, context);
            onClient(client, () -> {
                Path runDirectory = client.gameDirectory.toPath().toRealPath();
                if (!runDirectory.endsWith(Path.of("build", "smoke-run-" + minecraftVersion))
                    || !client.getLevelSource().getBaseDir().toAbsolutePath().normalize().startsWith(runDirectory)) {
                    throw new IllegalStateException("Smoke refuses world creation outside its build directory: " + runDirectory);
                }
                Screen parent = client.gui.screen();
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
}
