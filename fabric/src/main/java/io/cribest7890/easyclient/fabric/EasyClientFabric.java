package io.cribest7890.easyclient.fabric;

import io.cribest7890.easyclient.EasyClientCore;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.ModInitializer;

public final class EasyClientFabric implements ModInitializer, ClientModInitializer {
    @Override
    public void onInitialize() {
        EasyClientCore.init(new FabricPlatform());
    }

    @Override
    public void onInitializeClient() {
        EasyClientCore.init(new FabricPlatform());
    }
}
