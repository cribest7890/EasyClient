package io.cribest7890.easyclient.module;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.cribest7890.easyclient.api.EasyModule;
import io.cribest7890.easyclient.api.ModuleCategory;
import io.cribest7890.easyclient.api.event.EventBus;
import io.cribest7890.easyclient.ocs.OcsEngine;
import io.cribest7890.easyclient.ocs.OcsModule;
import io.cribest7890.easyclient.platform.EasyClientPlatform;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.ClosedWatchServiceException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.StandardWatchEventKinds;
import java.nio.file.WatchEvent;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public final class ExternalModuleLoader implements AutoCloseable {
    private static final Logger LOGGER = LoggerFactory.getLogger("EasyClient/ExternalModules");

    private final Path modulesDir;
    private final Path cacheDir;
    private final ModuleManager moduleManager;
    private final EventBus eventBus;
    private final OcsEngine ocsEngine;
    private final Map<String, LoadedModule> loaded = new LinkedHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "EasyClient-ModuleReload");
        thread.setDaemon(true);
        return thread;
    });

    private volatile WatchService watchService;
    private volatile Thread watchThread;
    private volatile ScheduledFuture<?> pendingReload;
    private volatile Runnable reloadListener;
    private volatile boolean closed;

    public ExternalModuleLoader(
            EasyClientPlatform platform,
            ModuleManager moduleManager,
            EventBus eventBus,
            OcsEngine ocsEngine
    ) {
        this.modulesDir = platform.modulesDir();
        this.cacheDir = platform.cacheDir().resolve("modules");
        this.moduleManager = moduleManager;
        this.eventBus = eventBus;
        this.ocsEngine = ocsEngine;

        try {
            Files.createDirectories(modulesDir);
            Files.createDirectories(cacheDir);
        } catch (Throwable throwable) {
            LOGGER.error("Could not create external module directories", throwable);
        }
    }

    public void setReloadListener(Runnable reloadListener) {
        this.reloadListener = reloadListener;
    }

    public synchronized void reload() {
        if (closed) {
            return;
        }

        unloadAll();

        if (!Files.isDirectory(modulesDir)) {
            return;
        }

        List<Path> archives;
        try (Stream<Path> stream = Files.list(modulesDir)) {
            archives = stream
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jar"))
                    .sorted()
                    .toList();
        } catch (Throwable throwable) {
            LOGGER.error("Could not scan external module directory {}", modulesDir, throwable);
            return;
        }

        for (Path archive : archives) {
            try {
                loadArchive(archive);
            } catch (Throwable throwable) {
                LOGGER.error("Failed to load external module archive {}", archive, throwable);
            }
        }

        Runnable listener = reloadListener;
        if (listener != null) {
            try {
                listener.run();
            } catch (Throwable throwable) {
                LOGGER.error("External module reload listener failed", throwable);
            }
        }

        LOGGER.info("External module scan complete: {} module(s) loaded", loaded.size());
    }

    public void startWatching() {
        if (closed || watchService != null) {
            return;
        }

        try {
            Files.createDirectories(modulesDir);
            WatchService service = FileSystems.getDefault().newWatchService();
            modulesDir.register(
                    service,
                    StandardWatchEventKinds.ENTRY_CREATE,
                    StandardWatchEventKinds.ENTRY_DELETE,
                    StandardWatchEventKinds.ENTRY_MODIFY
            );
            watchService = service;

            Thread thread = new Thread(() -> watchLoop(service), "EasyClient-ModuleWatcher");
            thread.setDaemon(true);
            watchThread = thread;
            thread.start();
        } catch (Throwable throwable) {
            LOGGER.warn("Could not start external module watcher", throwable);
        }
    }

    private void watchLoop(WatchService service) {
        while (!closed) {
            try {
                WatchKey key = service.take();
                boolean relevant = false;

                for (WatchEvent<?> event : key.pollEvents()) {
                    if (event.kind() == StandardWatchEventKinds.OVERFLOW) {
                        relevant = true;
                        continue;
                    }

                    Object context = event.context();
                    if (context instanceof Path path
                            && path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jar")) {
                        relevant = true;
                    }
                }

                key.reset();
                if (relevant) {
                    scheduleReload();
                }
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                return;
            } catch (ClosedWatchServiceException exception) {
                return;
            } catch (Throwable throwable) {
                LOGGER.error("External module watcher failed", throwable);
            }
        }
    }

    private void scheduleReload() {
        if (closed) {
            return;
        }

        synchronized (this) {
            if (pendingReload != null) {
                pendingReload.cancel(false);
            }
            pendingReload = scheduler.schedule(() -> {
                try {
                    reload();
                } catch (Throwable throwable) {
                    LOGGER.error("External module hot reload failed", throwable);
                }
            }, 500L, TimeUnit.MILLISECONDS);
        }
    }

    private void loadArchive(Path archive) {
        try (ZipFile zip = new ZipFile(archive.toFile())) {
            ModuleDescriptor descriptor = readDescriptor(zip, archive);
            if (loaded.containsKey(descriptor.id())) {
                LOGGER.warn("External module id '{}' is already loaded; skipping {}", descriptor.id(), archive);
                return;
            }

            switch (descriptor.type()) {
                case "java" -> loadJavaModule(zip, archive, descriptor);
                case "ocs" -> loadOcsModule(zip, archive, descriptor);
                default -> throw new IllegalArgumentException("Unsupported module type: " + descriptor.type());
            }
        } catch (Throwable throwable) {
            throw new IllegalStateException("Could not load external module " + archive, throwable);
        }
    }

    private void loadJavaModule(ZipFile zip, Path archive, ModuleDescriptor descriptor) throws Exception {
        byte[] mainJar = readEntry(zip, "main.jar");
        if (mainJar == null || mainJar.length == 0) {
            throw new IllegalArgumentException("Java module " + descriptor.id() + " is missing main.jar");
        }

        Path cachedJar = cacheJar(descriptor.id(), mainJar);
        URLClassLoader classLoader = new URLClassLoader(
                new URL[]{cachedJar.toUri().toURL()},
                EasyModule.class.getClassLoader()
        );

        boolean registered = false;
        try {
            Class<?> type = Class.forName(descriptor.entrypoint(), true, classLoader);
            if (!EasyModule.class.isAssignableFrom(type)) {
                throw new IllegalArgumentException("Entrypoint does not extend EasyModule: " + descriptor.entrypoint());
            }

            EasyModule module = (EasyModule) type.getDeclaredConstructor().newInstance();
            module.applyMetadata(
                    descriptor.id(),
                    descriptor.name(),
                    descriptor.description(),
                    descriptor.author(),
                    descriptor.version(),
                    descriptor.category()
            );
            module.setExternal(true);

            if (!moduleManager.register(module)) {
                throw new IllegalArgumentException("Duplicate module id: " + descriptor.id());
            }

            registered = true;
            loaded.put(descriptor.id(), new LoadedModule(descriptor, module, classLoader));
            LOGGER.info("Loaded Java module {} ({}) from {}", descriptor.id(), descriptor.name(), archive.getFileName());
        } finally {
            if (!registered) {
                classLoader.close();
            }
        }
    }

    private void loadOcsModule(ZipFile zip, Path archive, ModuleDescriptor descriptor) throws Exception {
        String source = readEntryText(zip, "main.ocs");
        if (source == null || source.isBlank()) {
            throw new IllegalArgumentException("OCS module " + descriptor.id() + " is missing main.ocs");
        }

        OcsEngine.OcsProgram program = ocsEngine.parse(descriptor.id(), source);
        OcsModule module = new OcsModule(descriptor, program);

        if (!moduleManager.register(module)) {
            throw new IllegalArgumentException("Duplicate module id: " + descriptor.id());
        }

        ocsEngine.register(descriptor.id(), program);
        loaded.put(descriptor.id(), new LoadedModule(descriptor, module, null));
        LOGGER.info("Loaded OCS module {} ({}) from {}", descriptor.id(), descriptor.name(), archive.getFileName());
    }

    private ModuleDescriptor readDescriptor(ZipFile zip, Path archive) throws IOException {
        String json = readEntryText(zip, "module.json");
        if (json == null || json.isBlank()) {
            throw new IllegalArgumentException("Missing module.json in " + archive);
        }

        JsonElement element = JsonParser.parseString(json);
        if (!element.isJsonObject()) {
            throw new IllegalArgumentException("module.json must be an object in " + archive);
        }

        JsonObject object = element.getAsJsonObject();
        String id = string(object, "id", "");
        if (!id.matches("[A-Za-z0-9_.-]+")) {
            throw new IllegalArgumentException("Invalid module id '" + id + "' in " + archive);
        }

        String name = string(object, "name", id);
        String description = string(object, "description", "");
        String author = string(object, "author", "Unknown");
        String version = string(object, "version", "1.0.0");
        String type = string(object, "type", "java").toLowerCase(Locale.ROOT);
        String entrypoint = string(object, "entrypoint", "");

        ModuleCategory category;
        try {
            category = ModuleCategory.valueOf(string(object, "category", "UTILITY").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            category = ModuleCategory.UTILITY;
        }

        if (type.equals("java") && entrypoint.isBlank()) {
            throw new IllegalArgumentException("Java module '" + id + "' is missing entrypoint");
        }

        return new ModuleDescriptor(id, name, description, author, version, category, type, entrypoint);
    }

    private Path cacheJar(String moduleId, byte[] bytes) throws Exception {
        String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        Path directory = cacheDir.resolve(moduleId.replaceAll("[^A-Za-z0-9._-]", "_") + "-" + hash);
        Files.createDirectories(directory);

        Path jar = directory.resolve("main.jar");
        if (!Files.isRegularFile(jar) || Files.size(jar) != bytes.length) {
            Files.write(jar, bytes, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        }
        return jar;
    }

    private void unloadAll() {
        for (LoadedModule loadedModule : List.copyOf(loaded.values())) {
            try {
                moduleManager.unregister(loadedModule.module().id());
                ocsEngine.unregister(loadedModule.module().id());
                eventBus.unsubscribeAll(loadedModule.module());
                if (loadedModule.classLoader() != null) {
                    loadedModule.classLoader().close();
                }
            } catch (Throwable throwable) {
                LOGGER.warn("Could not unload external module {}", loadedModule.descriptor().id(), throwable);
            }
        }
        loaded.clear();
    }

    @Override
    public synchronized void close() {
        if (closed) {
            return;
        }

        closed = true;
        synchronized (this) {
            if (pendingReload != null) {
                pendingReload.cancel(false);
            }
        }

        WatchService service = watchService;
        if (service != null) {
            try {
                service.close();
            } catch (IOException ignored) {
            }
        }

        Thread thread = watchThread;
        if (thread != null) {
            thread.interrupt();
        }

        scheduler.shutdownNow();
        unloadAll();
    }

    private static String string(JsonObject object, String key, String fallback) {
        JsonElement element = object.get(key);
        if (element == null || !element.isJsonPrimitive()) {
            return fallback;
        }

        try {
            return element.getAsString();
        } catch (Throwable ignored) {
            return fallback;
        }
    }

    private static byte[] readEntry(ZipFile zip, String name) throws IOException {
        ZipEntry entry = zip.getEntry(name);
        if (entry == null) {
            return null;
        }

        try (InputStream input = zip.getInputStream(entry)) {
            return input.readAllBytes();
        }
    }

    private static String readEntryText(ZipFile zip, String name) throws IOException {
        byte[] bytes = readEntry(zip, name);
        return bytes == null ? null : new String(bytes, StandardCharsets.UTF_8);
    }

    private record LoadedModule(ModuleDescriptor descriptor, EasyModule module, URLClassLoader classLoader) {
    }
}
