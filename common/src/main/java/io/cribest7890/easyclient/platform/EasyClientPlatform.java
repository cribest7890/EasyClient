package io.cribest7890.easyclient.platform;

import java.nio.file.Path;

public interface EasyClientPlatform {
    Path gameDir();

    default Path easyClientDir() {
        return gameDir().resolve("easyclient");
    }

    default Path modulesDir() {
        return easyClientDir().resolve("modules");
    }

    default Path profilesDir() {
        return easyClientDir().resolve("profiles");
    }

    default Path cacheDir() {
        return easyClientDir().resolve("cache");
    }

    boolean isModLoaded(String modId);

    default String modVersion(String modId) {
        return "unknown";
    }

    default String loaderName() {
        return "Unknown";
    }
}
