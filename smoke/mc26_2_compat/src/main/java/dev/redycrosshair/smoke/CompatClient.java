package dev.redycrosshair.smoke;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.world.entity.monster.zombie.Zombie;

import java.lang.reflect.Method;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

public final class CompatClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Thread thread = new Thread(CompatClient::run, "redycrosshair-compat");
        thread.setDaemon(true);
        thread.start();
    }

    private static void run() {
        Minecraft client = Minecraft.getInstance();
        try {
            System.out.println("REDY_COMPAT_MODS " + FabricLoader.getInstance().getAllMods().stream()
                .map(mod -> mod.getMetadata().getId()).sorted().toList());
            await(client, () -> {
                if (client.gui != null && client.gui.screen() instanceof AccessibilityOnboardingScreen onboarding) {
                    onboarding.onClose();
                }
                return client.gui != null && client.gui.overlay() == null && client.gui.screen() != null
                    && client.gui.screen().getClass().getName().equals("net.minecraft.client.gui.screens.TitleScreen");
            });
            onClient(client, () -> {
                CreateWorldScreen.testWorld(client, () -> { });
                CreateWorldScreen create = (CreateWorldScreen)client.gui.screen();
                create.getUiState().setName("Redy compat");
                Method onCreate = CreateWorldScreen.class.getDeclaredMethod("onCreate");
                onCreate.setAccessible(true);
                onCreate.invoke(create);
                return null;
            });
            await(client, () -> {
                if (client.gui.screen() instanceof ConfirmScreen confirm) {
                    confirm.children().stream()
                        .filter(child -> child instanceof Button button && button.getMessage().equals(CommonComponents.GUI_YES))
                        .findFirst().ifPresent(button -> ((Button)button).onPress(null));
                }
                return client.level != null && client.player != null && client.gui.screen() == null;
            });
            Thread.sleep(3_000L);
            onClient(client, () -> {
                Zombie zombie = new Zombie(client.level);
                client.crosshairPickEntity = zombie;
                Method extract = Hud.class.getDeclaredMethod("extractCrosshair", GuiGraphicsExtractor.class, DeltaTracker.class);
                extract.setAccessible(true);
                GuiRenderState state = new GuiRenderState();
                extract.invoke(client.gui.hud, new GuiGraphicsExtractor(client, state, 0, 0), DeltaTracker.ZERO);
                StringBuilder elements = new StringBuilder();
                state.forEachElement(element -> elements.append(element.getClass().getSimpleName()).append(' '),
                    GuiRenderState.TraverseRange.ALL);
                System.out.println("REDY_COMPAT_TARGET_ELEMENTS " + elements);
                return null;
            });
            Thread.sleep(2_000L);
            CompletableFuture<Void> shot = new CompletableFuture<>();
            onClient(client, () -> {
                Screenshot.grab(client.gameDirectory, "compat.png", client.gameRenderer.mainRenderTarget(), 1, message -> shot.complete(null));
                return null;
            });
            shot.get(30L, TimeUnit.SECONDS);
            System.out.println("REDY_COMPAT_OK rendered HUD with both mods for 5 seconds");
            client.execute(client::stop);
        } catch (Throwable throwable) {
            throwable.printStackTrace();
            System.exit(1);
        }
    }

    private static <T> T onClient(Minecraft client, Callable<T> action) throws Exception {
        CompletableFuture<T> result = new CompletableFuture<>();
        client.execute(() -> {
            try {
                result.complete(action.call());
            } catch (Throwable throwable) {
                result.completeExceptionally(throwable);
            }
        });
        return result.get(120L, TimeUnit.SECONDS);
    }

    private static void await(Minecraft client, Callable<Boolean> ready) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(120L);
        while (!onClient(client, ready)) {
            if (System.nanoTime() > deadline) {
                throw new IllegalStateException("Timed out; screen=" + onClient(client, () -> String.valueOf(client.gui.screen())));
            }
            Thread.sleep(100L);
        }
    }
}
