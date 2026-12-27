package dev.redycrosshair.smoke;

import net.fabricmc.api.ClientModInitializer;

public final class SmokeClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        SettingsChecks.previewOnly(SmokeChecks.verify("net.minecraft.client.gui.Gui", "1.21.1"));
    }
}
