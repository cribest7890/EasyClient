package io.cribest7890.easyclient.neoforge;

import io.cribest7890.easyclient.platform.EasyClientPlatform;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;

import java.nio.file.Path;

public final class NeoForgePlatform implements EasyClientPlatform {
    @Override
    public Path gameDir() {
        return FMLPaths.GAMEDIR.get();
    }

    @Override
    public boolean isModLoaded(String modId) {
        ModList modList = ModList.get();
        return modList != null && modList.isLoaded(modId);
    }

    @Override
    public String modVersion(String modId) {
        ModList modList = ModList.get();
        if (modList == null) {
            return "unknown";
        }

        return modList.getModContainerById(modId)
                .map(container -> container.getModInfo().getVersion().toString())
                .orElse("unknown");
    }

    @Override
    public String loaderName() {
        return "NeoForge";
    }
}
