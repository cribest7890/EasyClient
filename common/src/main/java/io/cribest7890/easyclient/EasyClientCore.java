package io.cribest7890.easyclient;

import io.cribest7890.easyclient.api.event.EventBus;
import io.cribest7890.easyclient.cape.CapeManager;
import io.cribest7890.easyclient.config.ProfileManager;
import io.cribest7890.easyclient.module.ExternalModuleLoader;
import io.cribest7890.easyclient.module.ModuleManager;
import io.cribest7890.easyclient.modules.AutoSprintModule;
import io.cribest7890.easyclient.modules.ArmorStatusModule;
import io.cribest7890.easyclient.modules.AutoToolModule;
import io.cribest7890.easyclient.modules.BiomeModule;
import io.cribest7890.easyclient.modules.ClockModule;
import io.cribest7890.easyclient.modules.DirectionModule;
import io.cribest7890.easyclient.modules.MemoryModule;
import io.cribest7890.easyclient.modules.PlayerCountModule;
import io.cribest7890.easyclient.modules.SaturationModule;
import io.cribest7890.easyclient.modules.SpeedModule;
import io.cribest7890.easyclient.modules.FieldHudModule;
import io.cribest7890.easyclient.modules.CopyPositionModule;
import io.cribest7890.easyclient.modules.HotbarReserveModule;
import io.cribest7890.easyclient.modules.DurabilityAlertModule;
import io.cribest7890.easyclient.modules.AutoGGModule;
import io.cribest7890.easyclient.modules.CapeModule;
import io.cribest7890.easyclient.modules.CpsCounterModule;
import io.cribest7890.easyclient.modules.FreelookModule;
import io.cribest7890.easyclient.modules.FullbrightModule;
import io.cribest7890.easyclient.modules.HitColorModule;
import io.cribest7890.easyclient.modules.KeystrokesModule;
import io.cribest7890.easyclient.modules.PingModule;
import io.cribest7890.easyclient.modules.PotionHudModule;
import io.cribest7890.easyclient.modules.ServerIpModule;
import io.cribest7890.easyclient.modules.ServerSeedModule;
import io.cribest7890.easyclient.modules.SmoothZoomModule;
import io.cribest7890.easyclient.modules.ToggleSprintModule;
import io.cribest7890.easyclient.modules.ClickGuiModule;
import io.cribest7890.easyclient.modules.CoordinatesModule;
import io.cribest7890.easyclient.modules.FpsModule;
import io.cribest7890.easyclient.ocs.OcsEngine;
import io.cribest7890.easyclient.platform.EasyClientPlatform;
import org.slf4j.Logger;

public final class EasyClientCore {
    private static final Logger LOGGER = EasyClient.LOGGER;
    private static final Object LOCK = new Object();
    private static final EasyClientCore INSTANCE = new EasyClientCore();

    private static volatile boolean initialized;

    private static EasyClientPlatform platform;
    private static EventBus eventBus;
    private static ModuleManager moduleManager;
    private static ProfileManager profileManager;
    private static ExternalModuleLoader externalModuleLoader;
    private static OcsEngine ocsEngine;

    private EasyClientCore() {
    }

    public static void init(EasyClientPlatform platform) {
        if (initialized) {
            return;
        }

        synchronized (LOCK) {
            if (initialized) {
                return;
            }

            if (platform == null) {
                throw new IllegalArgumentException("platform must not be null");
            }

            EasyClientCore.platform = platform;
            eventBus = new EventBus();
            moduleManager = new ModuleManager(eventBus);
            ocsEngine = new OcsEngine(moduleManager, eventBus);
            profileManager = new ProfileManager(platform, moduleManager);
            externalModuleLoader = new ExternalModuleLoader(platform, moduleManager, eventBus, ocsEngine);

            CapeManager.get().init(platform);
            registerBuiltins();
            ocsEngine.subscribe();
            externalModuleLoader.reload();
            profileManager.loadOrCreateDefault();
            ClickGuiModule clickGuiModule = ClickGuiModule.instance();
            if (clickGuiModule != null) {
                clickGuiModule.setEnabled(true);
            }
            SmoothZoomModule smoothZoomModule = SmoothZoomModule.instance();
            if (smoothZoomModule != null) {
                smoothZoomModule.setEnabled(true);
            }
            moduleManager.setChangeListener(profileManager::requestSave);
            externalModuleLoader.setReloadListener(profileManager::applyActive);
            externalModuleLoader.startWatching();

            Runtime.getRuntime().addShutdownHook(new Thread(EasyClientCore::shutdown, "EasyClient-Shutdown"));
            initialized = true;
            LOGGER.info(
                    "{} initialized on {} with {} module(s)",
                    EasyClient.MOD_NAME,
                    platform.loaderName(),
                    moduleManager.modules().size()
            );
        }
    }

    private static void registerBuiltins() {
        FpsModule fpsModule = new FpsModule();
        moduleManager.register(fpsModule);
        fpsModule.setEnabled(true);

        CoordinatesModule coordinatesModule = new CoordinatesModule();
        moduleManager.register(coordinatesModule);
        coordinatesModule.setEnabled(true);

        moduleManager.register(new AutoSprintModule());

        ClickGuiModule clickGuiModule = new ClickGuiModule();
        moduleManager.register(clickGuiModule);
        clickGuiModule.setEnabled(true);

        moduleManager.register(new CapeModule());
        moduleManager.register(new KeystrokesModule());
        moduleManager.register(new CpsCounterModule());
        moduleManager.register(new ToggleSprintModule());
        moduleManager.register(new HitColorModule());
        moduleManager.register(new AutoGGModule());
        moduleManager.register(new ArmorStatusModule());
        moduleManager.register(new PotionHudModule());
        moduleManager.register(new PingModule());
        moduleManager.register(new ServerIpModule());
        moduleManager.register(new SmoothZoomModule());
        moduleManager.register(new FreelookModule());
        moduleManager.register(new FullbrightModule());
        moduleManager.register(new ServerSeedModule());
        moduleManager.register(new AutoToolModule());
        moduleManager.register(new DirectionModule());
        moduleManager.register(new SpeedModule());
        FieldHudModule.registerAll(moduleManager);
        io.cribest7890.easyclient.modules.CombatRenderPack.registerAll(moduleManager);
        moduleManager.register(new io.cribest7890.easyclient.modules.SlotLockModule());
        moduleManager.register(new io.cribest7890.easyclient.modules.FrameTimeGraphModule());
        io.cribest7890.easyclient.modules.toolkit.ClientToolkit.registerAll(moduleManager);
        moduleManager.register(new CopyPositionModule());
        moduleManager.register(new HotbarReserveModule());
        moduleManager.register(new DurabilityAlertModule());
        moduleManager.register(new ClockModule());
        moduleManager.register(new SaturationModule());
        moduleManager.register(new MemoryModule());
        moduleManager.register(new BiomeModule());
        moduleManager.register(new PlayerCountModule());
    }

    public static EasyClientCore getInstance() {
        return INSTANCE;
    }

    public static boolean isInitialized() {
        return initialized;
    }

    public static void post(Object event) {
        EventBus bus = eventBus;
        if (initialized && bus != null) {
            bus.post(event);
        }
    }

    public static EventBus eventBus() {
        return eventBus;
    }

    public static ModuleManager moduleManager() {
        return moduleManager;
    }

    public static ProfileManager profileManager() {
        return profileManager;
    }

    public static OcsEngine ocsEngine() {
        return ocsEngine;
    }

    public static EasyClientPlatform platform() {
        return platform;
    }

    public static void reloadExternalModules() {
        ExternalModuleLoader loader = externalModuleLoader;
        if (initialized && loader != null) {
            loader.reload();
        }
    }

    public static void saveConfig() {
        ProfileManager profiles = profileManager;
        if (profiles != null) {
            profiles.saveActive();
        }
    }

    public static void shutdown() {
        if (!initialized) {
            return;
        }

        synchronized (LOCK) {
            if (!initialized) {
                return;
            }

            initialized = false;

            try {
                if (externalModuleLoader != null) {
                    externalModuleLoader.close();
                }
            } catch (Throwable throwable) {
                LOGGER.error("Failed to close external module loader", throwable);
            }

            try {
                if (profileManager != null) {
                    profileManager.close();
                }
            } catch (Throwable throwable) {
                LOGGER.error("Failed to save profiles during shutdown", throwable);
            }

            try {
                if (ocsEngine != null) {
                    ocsEngine.close();
                }
            } catch (Throwable throwable) {
                LOGGER.error("Failed to close OCS engine", throwable);
            }

            try {
                if (eventBus != null) {
                    eventBus.clear();
                }
            } catch (Throwable throwable) {
                LOGGER.error("Failed to clear event bus", throwable);
            }

            LOGGER.info("{} shut down", EasyClient.MOD_NAME);
        }
    }
}
