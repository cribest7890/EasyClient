package io.cribest7890.easyclient;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class EasyClient {
    public static final String MOD_ID = "easyclient";
    public static final String MOD_NAME = "EasyClient";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_NAME);

    private static volatile boolean initialized;

    private EasyClient() {
    }

    public static void init() {
        if (initialized) {
            return;
        }

        synchronized (EasyClient.class) {
            if (initialized) {
                return;
            }

            initialized = true;
            LOGGER.info("{} bootstrap initialized for Minecraft 26.3", MOD_NAME);
        }
    }

    public static boolean isInitialized() {
        return initialized;
    }
}
