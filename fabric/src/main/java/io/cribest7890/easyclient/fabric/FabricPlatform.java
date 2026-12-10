package io.cribest7890.easyclient.fabric;

import io.cribest7890.easyclient.platform.EasyClientPlatform;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Path;

public final class FabricPlatform implements EasyClientPlatform {
    private final FabricLoader loader = FabricLoader.getInstance();

    @Override
    public Path gameDir() {
        return loader.getGameDir();
    }

    @Override
    public boolean isModLoaded(String modId) {
        return loader.isModLoaded(modId);
    }

    @Override
    public String modVersion(String modId) {
        return loader.getModContainer(modId)
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse("unknown");
    }

    @Override
    public String loaderName() {
        return "Fabric";
    }
}
