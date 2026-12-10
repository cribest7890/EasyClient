package io.cribest7890.easyclient.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.cribest7890.easyclient.api.EasyModule;
import io.cribest7890.easyclient.api.HudModule;
import io.cribest7890.easyclient.api.setting.Setting;
import io.cribest7890.easyclient.module.ModuleManager;
import io.cribest7890.easyclient.platform.EasyClientPlatform;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

public final class ProfileManager implements AutoCloseable {
    private static final Logger LOGGER = LoggerFactory.getLogger("EasyClient/Profiles");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final ModuleManager modules;
    private final Path profilesDir;
    private final Path activeFile;
    private final ScheduledExecutorService scheduler;

    private volatile String activeProfile = "default";
    private volatile ScheduledFuture<?> pendingSave;
    private volatile boolean closed;

    public ProfileManager(EasyClientPlatform platform, ModuleManager modules) {
        this.modules = modules;
        this.profilesDir = platform.profilesDir();
        this.activeFile = platform.easyClientDir().resolve("active_profile.txt");
        this.scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "EasyClient-ProfileSave");
            thread.setDaemon(true);
            return thread;
        });

        try {
            Files.createDirectories(profilesDir);
            Files.createDirectories(activeFile.getParent());
        } catch (Throwable throwable) {
            LOGGER.error("Could not create EasyClient profile directories", throwable);
        }
    }

    public synchronized void loadOrCreateDefault() {
        activeProfile = readActiveName();
        Path profile = profilePath(activeProfile);

        if (Files.isRegularFile(profile)) {
            try {
                apply(readJson(profile));
                LOGGER.info("Loaded profile '{}'", activeProfile);
                return;
            } catch (Throwable throwable) {
                LOGGER.error("Failed to load profile '{}'; using current module defaults", activeProfile, throwable);
            }
        }

        saveProfile(activeProfile);
        writeActiveName();
        LOGGER.info("Created profile '{}'", activeProfile);
    }

    public synchronized void applyActive() {
        Path profile = profilePath(activeProfile);
        if (!Files.isRegularFile(profile)) {
            return;
        }

        try {
            apply(readJson(profile));
        } catch (Throwable throwable) {
            LOGGER.error("Failed to re-apply profile '{}'", activeProfile, throwable);
        }
    }

    public synchronized void saveActive() {
        saveProfile(activeProfile);
    }

    public void requestSave() {
        if (closed) {
            return;
        }

        synchronized (this) {
            if (pendingSave != null) {
                pendingSave.cancel(false);
            }
            pendingSave = scheduler.schedule(() -> {
                try {
                    saveActive();
                } catch (Throwable throwable) {
                    LOGGER.error("Failed to save active profile '{}'", activeProfile, throwable);
                }
            }, 500L, TimeUnit.MILLISECONDS);
        }
    }

    public synchronized void saveProfile(String name) {
        String safeName = validateName(name);
        JsonObject root = capture();
        root.addProperty("name", safeName);
        writeJson(profilePath(safeName), root);
    }

    public synchronized void switchProfile(String name) {
        String safeName = validateName(name);
        Path profile = profilePath(safeName);
        if (!Files.isRegularFile(profile)) {
            throw new IllegalArgumentException("Profile does not exist: " + safeName);
        }

        saveActive();
        apply(readJson(profile));
        activeProfile = safeName;
        writeActiveName();
        LOGGER.info("Switched to profile '{}'", activeProfile);
    }

    public synchronized void loadProfile(String name) {
        switchProfile(name);
    }

    public synchronized void createProfile(String name) {
        String safeName = validateName(name);
        saveProfile(safeName);
        LOGGER.info("Created profile '{}'", safeName);
    }

    public synchronized void deleteProfile(String name) {
        String safeName = validateName(name);
        if (safeName.equals(activeProfile)) {
            throw new IllegalArgumentException("Cannot delete the active profile");
        }

        try {
            Files.deleteIfExists(profilePath(safeName));
        } catch (Throwable throwable) {
            throw new IllegalStateException("Could not delete profile " + safeName, throwable);
        }
    }

    public synchronized List<String> listProfiles() {
        try (Stream<Path> stream = Files.list(profilesDir)) {
            return stream
                    .filter(Files::isRegularFile)
                    .map(path -> path.getFileName().toString())
                    .filter(name -> name.endsWith(".json"))
                    .map(name -> name.substring(0, name.length() - ".json".length()))
                    .sorted()
                    .toList();
        } catch (Throwable throwable) {
            LOGGER.error("Could not list profiles", throwable);
            return List.of();
        }
    }

    public synchronized String importProfile(Path source) {
        JsonObject root = readJson(source);
        String name = root.has("name") && root.get("name").isJsonPrimitive()
                ? root.get("name").getAsString()
                : stripJsonExtension(source.getFileName().toString());
        name = validateName(name);
        root.addProperty("name", name);
        writeJson(profilePath(name), root);
        LOGGER.info("Imported profile '{}'", name);
        return name;
    }

    public synchronized void exportProfile(String name, Path target) {
        String safeName = validateName(name);
        Path source = profilePath(safeName);
        if (!Files.isRegularFile(source)) {
            throw new IllegalArgumentException("Profile does not exist: " + safeName);
        }

        try {
            Path parent = target.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (Throwable throwable) {
            throw new IllegalStateException("Could not export profile " + safeName, throwable);
        }
    }

    public synchronized String exportJson(String name) {
        String safeName = validateName(name);
        Path source = profilePath(safeName);
        if (!Files.isRegularFile(source)) {
            throw new IllegalArgumentException("Profile does not exist: " + safeName);
        }

        try {
            return Files.readString(source, StandardCharsets.UTF_8);
        } catch (Throwable throwable) {
            throw new IllegalStateException("Could not export profile " + safeName, throwable);
        }
    }

    public synchronized void importJson(String json) {
        JsonElement element = JsonParser.parseString(json);
        if (!element.isJsonObject()) {
            throw new IllegalArgumentException("Profile JSON must be an object");
        }

        JsonObject root = element.getAsJsonObject();
        String name = root.has("name") && root.get("name").isJsonPrimitive()
                ? root.get("name").getAsString()
                : activeProfile;
        name = validateName(name);
        root.addProperty("name", name);
        writeJson(profilePath(name), root);
        switchProfile(name);
    }

    public String activeProfile() {
        return activeProfile;
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }

        closed = true;
        synchronized (this) {
            if (pendingSave != null) {
                pendingSave.cancel(false);
            }
        }

        try {
            saveActive();
        } catch (Throwable throwable) {
            LOGGER.error("Failed to save active profile during shutdown", throwable);
        }

        scheduler.shutdownNow();
    }

    private JsonObject capture() {
        JsonObject modulesJson = new JsonObject();

        for (EasyModule module : modules.modules()) {
            JsonObject state = new JsonObject();
            state.addProperty("enabled", module.isEnabled());

            JsonObject settingsJson = new JsonObject();
            for (Setting<?> setting : module.settings()) {
                try {
                    settingsJson.add(setting.name(), setting.toJson());
                } catch (Throwable throwable) {
                    LOGGER.warn("Could not serialize setting {}.{}", module.id(), setting.name(), throwable);
                }
            }
            state.add("settings", settingsJson);

            if (module instanceof HudModule hudModule) {
                state.addProperty("x", hudModule.getX());
                state.addProperty("y", hudModule.getY());
                state.addProperty("width", hudModule.getWidth());
                state.addProperty("height", hudModule.getHeight());
            }

            modulesJson.add(module.id(), state);
        }

        JsonObject root = new JsonObject();
        root.addProperty("name", activeProfile);
        root.add("modules", modulesJson);
        return root;
    }

    private void apply(JsonObject root) {
        JsonElement modulesElement = root.get("modules");
        if (modulesElement == null || !modulesElement.isJsonObject()) {
            return;
        }

        JsonObject modulesJson = modulesElement.getAsJsonObject();
        for (EasyModule module : modules.modules()) {
            JsonElement moduleElement = modulesJson.get(module.id());
            if (moduleElement == null || !moduleElement.isJsonObject()) {
                continue;
            }

            JsonObject state = moduleElement.getAsJsonObject();

            JsonElement settingsElement = state.get("settings");
            if (settingsElement != null && settingsElement.isJsonObject()) {
                JsonObject settingsJson = settingsElement.getAsJsonObject();
                for (Setting<?> setting : module.settings()) {
                    JsonElement value = settingsJson.get(setting.name());
                    if (value == null) {
                        continue;
                    }

                    try {
                        setting.fromJson(value);
                    } catch (Throwable throwable) {
                        LOGGER.warn("Could not load setting {}.{}", module.id(), setting.name(), throwable);
                    }
                }
            }

            if (module instanceof HudModule hudModule) {
                hudModule.setPosition(
                        getInt(state, "x", hudModule.getX()),
                        getInt(state, "y", hudModule.getY())
                );
                hudModule.setSize(
                        getInt(state, "width", hudModule.getWidth()),
                        getInt(state, "height", hudModule.getHeight())
                );
            }

            JsonElement enabled = state.get("enabled");
            if (enabled != null && enabled.isJsonPrimitive()) {
                module.setEnabled(enabled.getAsBoolean());
            }
        }
    }

    private String readActiveName() {
        if (!Files.isRegularFile(activeFile)) {
            return "default";
        }

        try {
            String name = Files.readString(activeFile, StandardCharsets.UTF_8).trim();
            return validateName(name);
        } catch (Throwable throwable) {
            LOGGER.warn("Could not read active profile; using default", throwable);
            return "default";
        }
    }

    private void writeActiveName() {
        try {
            Files.writeString(
                    activeFile,
                    activeProfile,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING
            );
        } catch (Throwable throwable) {
            LOGGER.error("Could not write active profile name", throwable);
        }
    }

    private Path profilePath(String name) {
        return profilesDir.resolve(name + ".json");
    }

    private JsonObject readJson(Path path) {
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            JsonElement element = JsonParser.parseReader(reader);
            if (!element.isJsonObject()) {
                throw new IllegalArgumentException("Profile JSON must be an object");
            }
            return element.getAsJsonObject();
        } catch (Throwable throwable) {
            if (throwable instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new IllegalStateException("Could not read profile " + path, throwable);
        }
    }

    private void writeJson(Path path, JsonObject root) {
        try {
            Path parent = path.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(
                    path,
                    GSON.toJson(root),
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING
            );
        } catch (Throwable throwable) {
            throw new IllegalStateException("Could not write profile " + path, throwable);
        }
    }

    private static int getInt(JsonObject object, String key, int fallback) {
        JsonElement element = object.get(key);
        if (element == null || !element.isJsonPrimitive()) {
            return fallback;
        }

        try {
            return element.getAsInt();
        } catch (Throwable ignored) {
            return fallback;
        }
    }

    private static String validateName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Profile name must not be blank");
        }

        String trimmed = name.trim();
        if (!trimmed.matches("[A-Za-z0-9_-]+")) {
            throw new IllegalArgumentException("Profile names may only contain letters, numbers, '_' and '-'");
        }
        return trimmed;
    }

    private static String stripJsonExtension(String name) {
        return name.endsWith(".json") ? name.substring(0, name.length() - ".json".length()) : name;
    }
}
