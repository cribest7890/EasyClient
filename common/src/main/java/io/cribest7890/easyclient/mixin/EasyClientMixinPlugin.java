package io.cribest7890.easyclient.mixin;

import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class EasyClientMixinPlugin implements IMixinConfigPlugin {
    private static final Logger LOGGER = LoggerFactory.getLogger("EasyClient/Mixin");

    private static final Set<String> KNOWN_MODS = Set.of(
            "vulkanmod", "optifine", "optifabric",
            "sodium", "embeddium", "rubidium",
            "iris", "oculus", "lithium",
            "ferritecore", "ferrite_core", "indium",
            "continuity", "modernfix", "immediatelyfast", "entityculling"
    );

    private static final Set<String> SODIUM_OVERLAP = Set.of(
            "WorldRendererMixin", "LevelRendererMixin", "ChunkRenderMixin"
    );

    private static final Map<String, Set<String>> HARD_CONFLICTS = createConflicts();
    private static final Map<String, String[]> MOD_PROBES = createProbes();
    private static final Set<String> FORCED_OFF = parse(System.getProperty("easyclient.mixin.disable", ""));
    private static final Set<String> FORCED_ON = parse(System.getProperty("easyclient.mixin.force", ""));
    private static final boolean DISABLE_SODIUM_OVERLAP = Boolean.getBoolean("easyclient.mixin.disableSodiumOverlap");

    private static final Map<String, Boolean> MOD_CACHE = new ConcurrentHashMap<>();
    private static final Set<String> LOADED_MODS = ConcurrentHashMap.newKeySet();

    @Override
    public void onLoad(String mixinPackage) {
        for (String id : KNOWN_MODS) {
            if (isModLoaded(id)) {
                LOADED_MODS.add(id);
            }
        }

        if (LOADED_MODS.isEmpty()) {
            LOGGER.debug("EasyClient mixin compatibility scan found no known overlapping mods");
        } else {
            LOGGER.info("EasyClient mixin compatibility scan: {}", LOADED_MODS);
        }

        for (String id : List.of("vulkanmod", "optifine", "optifabric")) {
            if (LOADED_MODS.contains(id)) {
                LOGGER.warn("EasyClient detected {}; overlapping render mixins will be disabled", id);
            }
        }
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        String simpleName = mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1);

        if (FORCED_OFF.contains(simpleName) || FORCED_OFF.contains(mixinClassName)) {
            LOGGER.info("EasyClient mixin {} disabled by easyclient.mixin.disable", simpleName);
            return false;
        }

        if (FORCED_ON.contains(simpleName) || FORCED_ON.contains(mixinClassName)) {
            return true;
        }

        if (DISABLE_SODIUM_OVERLAP && SODIUM_OVERLAP.contains(simpleName) && hasAny("sodium", "embeddium", "rubidium")) {
            LOGGER.info("EasyClient mixin {} disabled because Sodium/Embeddium overlap protection is enabled", simpleName);
            return false;
        }

        Set<String> conflicts = HARD_CONFLICTS.get(simpleName);
        if (conflicts == null) {
            conflicts = HARD_CONFLICTS.get(mixinClassName);
        }

        if (conflicts != null) {
            for (String mod : conflicts) {
                if (LOADED_MODS.contains(mod)) {
                    LOGGER.warn("EasyClient mixin {} disabled because {} is installed", simpleName, mod);
                    return false;
                }
            }
        }

        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    public static boolean isModLoaded(String id) {
        return MOD_CACHE.computeIfAbsent(id.toLowerCase(Locale.ROOT), key ->
                detectFabric(key)
                        || detectLoadingModList("net.neoforged.fml.loading.LoadingModList", key)
                        || detectLoadingModList("net.minecraftforge.fml.loading.LoadingModList", key)
                        || detectClass(key)
        );
    }

    public static boolean isDetected(String id) {
        return LOADED_MODS.contains(id.toLowerCase(Locale.ROOT));
    }

    public static Set<String> detectedMods() {
        return Set.copyOf(LOADED_MODS);
    }

    private static boolean hasAny(String... ids) {
        for (String id : ids) {
            if (LOADED_MODS.contains(id)) {
                return true;
            }
        }
        return false;
    }

    private static boolean detectFabric(String id) {
        try {
            Class<?> loaderClass = Class.forName("net.fabricmc.loader.api.FabricLoader", false, EasyClientMixinPlugin.class.getClassLoader());
            Object loader = loaderClass.getMethod("getInstance").invoke(null);

            try {
                Object container = loaderClass.getMethod("getModContainer", String.class).invoke(loader, id);
                if (container instanceof Optional<?> optional) {
                    return optional.isPresent();
                }
                if (container != null) {
                    return true;
                }
            } catch (NoSuchMethodException ignored) {
            }

            return (boolean) loaderClass.getMethod("isModLoaded", String.class).invoke(loader, id);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean detectLoadingModList(String className, String id) {
        try {
            Class<?> listClass = Class.forName(className, false, EasyClientMixinPlugin.class.getClassLoader());
            Object list = listClass.getMethod("get").invoke(null);

            try {
                Object info = listClass.getMethod("getModFileById", String.class).invoke(list, id);
                if (info instanceof Optional<?> optional) {
                    return optional.isPresent();
                }
                if (info != null) {
                    return true;
                }
            } catch (NoSuchMethodException ignored) {
            }

            Object mods = listClass.getMethod("getMods").invoke(list);
            if (mods instanceof Iterable<?> iterable) {
                for (Object mod : iterable) {
                    try {
                        Object modId = mod.getClass().getMethod("getModId").invoke(mod);
                        if (id.equalsIgnoreCase(String.valueOf(modId))) {
                            return true;
                        }
                    } catch (Throwable ignored) {
                    }
                }
            }
        } catch (Throwable ignored) {
        }

        return false;
    }

    private static boolean detectClass(String id) {
        String[] probes = MOD_PROBES.get(id);
        if (probes == null) {
            return false;
        }

        for (String probe : probes) {
            try {
                Class.forName(probe, false, EasyClientMixinPlugin.class.getClassLoader());
                return true;
            } catch (Throwable ignored) {
            }
        }

        return false;
    }

    private static Set<String> parse(String value) {
        if (value == null || value.isBlank()) {
            return Set.of();
        }

        Set<String> result = new HashSet<>();
        for (String part : value.split(",")) {
            if (!part.isBlank()) {
                result.add(part.trim());
            }
        }
        return Collections.unmodifiableSet(result);
    }

    private static Map<String, Set<String>> createConflicts() {
        Map<String, Set<String>> conflicts = new HashMap<>();
        conflicts.put("GameRendererMixin", Set.of("vulkanmod", "optifine", "optifabric"));
        conflicts.put("WorldRendererMixin", Set.of("vulkanmod", "optifine", "optifabric"));
        conflicts.put("LevelRendererMixin", Set.of("vulkanmod", "optifine", "optifabric"));
        conflicts.put("ChunkRenderMixin", Set.of("vulkanmod", "optifine", "optifabric"));
        conflicts.put("WindowMixin", Set.of("vulkanmod"));
        conflicts.put("CapeRendererMixin", Set.of("vulkanmod", "optifine", "optifabric"));
        conflicts.put("FogRendererMixin", Set.of("vulkanmod", "optifine", "optifabric"));
        conflicts.put("ShaderMixin", Set.of("optifine", "optifabric", "iris", "oculus"));
        conflicts.put("PostChainMixin", Set.of("optifine", "optifabric", "iris", "oculus"));
        conflicts.put("EntityRenderDispatcherMixin", Set.of("optifine", "optifabric"));
        return Collections.unmodifiableMap(conflicts);
    }

    private static Map<String, String[]> createProbes() {
        Map<String, String[]> probes = new HashMap<>();
        probes.put("vulkanmod", new String[]{"net.vulkanmod.Initializer"});
        probes.put("optifine", new String[]{"optifine.OptiFineTransformationService", "net.optifine.Config"});
        probes.put("optifabric", new String[]{"me.modmuss50.optifabric.mod.Optifabric"});
        probes.put("sodium", new String[]{"net.caffeinemc.mods.sodium.client.SodiumClientMod", "me.jellysquid.mods.sodium.client.SodiumClientMod"});
        probes.put("embeddium", new String[]{"org.embeddedt.embeddium.impl.Embeddium"});
        probes.put("rubidium", new String[]{"me.jellysquid.mods.sodium.client.SodiumClientMod"});
        probes.put("iris", new String[]{"net.irisshaders.iris.Iris"});
        probes.put("oculus", new String[]{"net.irisshaders.iris.Iris"});
        probes.put("lithium", new String[]{"net.caffeinemc.mods.lithium.Lithium"});
        probes.put("ferritecore", new String[]{"malte0811.ferritecore.FerriteCore"});
        probes.put("ferrite_core", new String[]{"malte0811.ferritecore.FerriteCore"});
        probes.put("indium", new String[]{"link.infra.indium.Indium"});
        probes.put("continuity", new String[]{"me.pepperbell.continuity.client.ContinuityClient"});
        probes.put("modernfix", new String[]{"org.embeddedt.modernfix.ModernFix"});
        probes.put("immediatelyfast", new String[]{"net.raphimc.immediatelyfast.ImmediatelyFast"});
        probes.put("entityculling", new String[]{"dev.tr7zw.entityculling.EntityCullingMod"});
        return Collections.unmodifiableMap(probes);
    }
}
