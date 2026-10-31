package dev.redycrosshair.mixin;

import com.google.common.collect.ImmutableList;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.PackSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

@Mixin(PackRepository.class)
abstract class PackRepositoryMixin {
    private static final String NAMESPACE = "redycrosshair";

    @Inject(method = "openAllSelected", at = @At("RETURN"), cancellable = true)
    private void redycrosshair$addModAssets(CallbackInfoReturnable<List<PackResources>> callback) {
        FabricLoader loader = FabricLoader.getInstance();
        if (loader.isModLoaded("fabric-resource-loader-v0") || loader.isModLoaded("fabric-resource-loader-v1")) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        if (client == null || (Object)this != client.getResourcePackRepository()) {
            return;
        }
        List<PackResources> packs = callback.getReturnValue();
        for (PackResources pack : packs) {
            if (pack.getNamespaces(PackType.CLIENT_RESOURCES).contains(NAMESPACE)) {
                return;
            }
        }
        Optional<Path> assets = loader.getModContainer("redycrosshair_impl")
            .flatMap(container -> container.findPath("assets/" + NAMESPACE));
        if (assets.isEmpty()) {
            return;
        }
        PackLocationInfo location = new PackLocationInfo(
            NAMESPACE, Component.literal("Redy Crosshair"), PackSource.BUILT_IN, Optional.empty()
        );
        PackResources modAssets = new PathPackResources(location, assets.get().getParent().getParent());
        int position = 0;
        while (position < packs.size() && packs.get(position).packId().equals("vanilla")) {
            position++;
        }
        callback.setReturnValue(ImmutableList.<PackResources>builder()
            .addAll(packs.subList(0, position))
            .add(modAssets)
            .addAll(packs.subList(position, packs.size()))
            .build());
    }
}
