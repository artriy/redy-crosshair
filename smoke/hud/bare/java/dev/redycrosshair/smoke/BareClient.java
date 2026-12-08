package dev.redycrosshair.smoke;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.data.AtlasIds;
import net.minecraft.locale.Language;
import net.minecraft.resources.Identifier;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

public final class BareClient implements ClientModInitializer {
    private static final String[] SPRITES = {"crosshair_indicator", "icon/options"};

    @Override
    public void onInitializeClient() {
        Thread smoke = new Thread(BareClient::run, "redycrosshair-bare-smoke");
        smoke.setDaemon(true);
        smoke.start();
    }

    private static void run() {
        Minecraft client = Minecraft.getInstance();
        try {
            for (String resourceLoader : new String[] {"fabric-resource-loader-v0", "fabric-resource-loader-v1"}) {
                if (FabricLoader.getInstance().isModLoaded(resourceLoader)) {
                    throw new IllegalStateException(resourceLoader + " is loaded, so this run does not test Loader-only assets");
                }
            }
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(120L);
            while (!resourcesLoaded(client)) {
                if (System.nanoTime() > deadline) {
                    throw new IllegalStateException("Minecraft never finished loading resources");
                }
                Thread.sleep(100L);
            }
            CompletableFuture<Void> checked = new CompletableFuture<>();
            client.execute(() -> {
                try {
                    if (!Language.getInstance().has("redycrosshair.options")) {
                        throw new IllegalStateException("Redy Crosshair translations are missing");
                    }
                    TextureAtlas gui = client.getAtlasManager().getAtlasOrThrow(AtlasIds.GUI);
                    for (String sprite : SPRITES) {
                        Identifier id = Identifier.fromNamespaceAndPath("redycrosshair", sprite);
                        if (!gui.getSprite(id).contents().name().equals(id)) {
                            throw new IllegalStateException("GUI sprite is missing: " + id);
                        }
                    }
                    client.gui.setScreen(new OptionsScreen(client.gui.screen(), client.options));
                    checked.complete(null);
                } catch (Throwable throwable) {
                    checked.completeExceptionally(throwable);
                }
            });
            checked.get(60L, TimeUnit.SECONDS);
            System.out.println("REDY_BARE_ASSETS_OK translations=loaded sprites=" + String.join(",", SPRITES));
            Thread.sleep(1_000L);
            CompletableFuture<Void> shot = new CompletableFuture<>();
            client.execute(() -> Screenshot.grab(client.gameDirectory, "bare-options.png", client.gameRenderer.mainRenderTarget(), 1,
                message -> shot.complete(null)));
            shot.get(30L, TimeUnit.SECONDS);
            client.execute(client::stop);
        } catch (Throwable throwable) {
            throwable.printStackTrace();
            System.exit(1);
        }
    }

    private static boolean resourcesLoaded(Minecraft client) {
        if (client.gui == null || client.gui.overlay() != null || client.gui.screen() == null) {
            return false;
        }
        String screen = client.gui.screen().getClass().getName();
        return screen.equals("net.minecraft.client.gui.screens.TitleScreen")
            || screen.equals("net.minecraft.client.gui.screens.AccessibilityOnboardingScreen");
    }
}
