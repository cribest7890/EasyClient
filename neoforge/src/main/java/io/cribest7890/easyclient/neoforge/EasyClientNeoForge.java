package io.cribest7890.easyclient.neoforge;

import io.cribest7890.easyclient.EasyClient;
import io.cribest7890.easyclient.EasyClientCore;
import io.cribest7890.easyclient.ui.ClickGuiScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = EasyClient.MOD_ID, dist = Dist.CLIENT)
public final class EasyClientNeoForge {
    public EasyClientNeoForge() {
        EasyClientCore.init(new NeoForgePlatform());
        ModLoadingContext.get().registerExtensionPoint(
                IConfigScreenFactory.class,
                () -> (container, parent) -> new ClickGuiScreen()
        );
    }
}
