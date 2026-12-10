package io.cribest7890.easyclient.cape;

import com.mojang.blaze3d.platform.NativeImage;
import io.cribest7890.easyclient.platform.EasyClientPlatform;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

public final class CapeManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("EasyClient/Capes");
    private static final CapeManager INSTANCE = new CapeManager();
    private static final AtomicInteger TEXTURE_IDS = new AtomicInteger();
    private static final List<String> BUILTIN_CAPES = List.of(
            "easyclient",
            "easyclient_hd",
            "crimson",
            "ocean",
            "galaxy",
            "sunset"
    );

    private final Map<String, CapeEntry> entries = new LinkedHashMap<>();
    private static final Map<String, String> ORIGINAL_CAPES = Map.of(
            "easyclient", "8b7d088169159b15b06e86bd986f341659dd494fd0fd02b6e1b20a397614510a",
            "crimson", "66894ed7e9fe203535b9df35117d69cf73def68d16a82821a0153412adee8565",
            "galaxy", "97fc801dad7ed9e9c521983eeaf823f1ba2a8de9446b0baf89a06128abfcb7e0",
            "ocean", "e9473053f2492d2dbd4d8bf328567f8c0f5fe3fe337532af130dda0a32483246",
            "sunset", "f297de6e003bab3a598b8559a7144dbaba558b9de8157ef093571748f4b8a9ed");
    private final ExecutorService io = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "EasyClient-CapeIO");
        thread.setDaemon(true);
        return thread;
    });

    private Path capeDir;
    private volatile String selectedName = "";
    private volatile CapeEntry selected;
    private volatile Identifier selectedTexture;
    private volatile String status = "";
    private volatile boolean initialized;

    private CapeManager() {
    }

    public static CapeManager get() {
        return INSTANCE;
    }

    public synchronized void init(EasyClientPlatform platform) {
        if (initialized) {
            return;
        }

        capeDir = platform.easyClientDir().resolve("capes");
        try {
            Files.createDirectories(capeDir);
        } catch (Throwable throwable) {
            LOGGER.error("Could not create cape directory {}", capeDir, throwable);
            status = "Could not create cape directory";
        }

        installBundledCapes();
        readSelectedName();
        refresh();
        initialized = true;
    }

    public Path capeDir() {
        return capeDir;
    }

    private void installBundledCapes() {
        if (capeDir == null) {
            return;
        }

        for (String name : BUILTIN_CAPES) {
            Path target = capeDir.resolve(name + ".png");

            String resource = "/assets/easyclient/capes/" + name + ".png";
            try (InputStream input = CapeManager.class.getResourceAsStream(resource)) {
                if (input == null) {
                    LOGGER.warn("Bundled cape resource {} is missing", resource);
                    continue;
                }
                if (!Files.exists(target, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                    Files.copy(input, target);
                } else if (Files.isRegularFile(target, java.nio.file.LinkOption.NOFOLLOW_LINKS) && Files.size(target) <= 8192) {
                    byte[] digest = java.security.MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(target));
                    String hash = java.util.HexFormat.of().formatHex(digest);
                    if (hash.equals(ORIGINAL_CAPES.get(name)) || (name.equals("easyclient")
                            && hash.equals("c49c77430d6b7ee58fe1fa402a9071eec8166239c778c65a9e86b0208bb0487e"))) {
                        Files.copy(input, target, StandardCopyOption.REPLACE_EXISTING);
                    }
                }
            } catch (Throwable throwable) {
                LOGGER.warn("Could not install bundled cape {}", name, throwable);
            }
        }
    }

    public synchronized List<CapeEntry> entries() {
        return List.copyOf(entries.values());
    }

    public CapeEntry selected() {
        return selected;
    }

    public String selectedName() {
        return selectedName;
    }

    public Identifier selectedTexture() {
        CapeEntry current = selected;
        if (current == null) {
            return null;
        }
        ensureTexture(current);
        return current.texture;
    }

    public String status() {
        return status;
    }

    public synchronized void refresh() {
        if (capeDir == null) {
            return;
        }

        Map<String, CapeEntry> refreshed = new LinkedHashMap<>();
        try (Stream<Path> stream = Files.list(capeDir)) {
            stream.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".png"))
                    .sorted(Comparator.comparing(path -> path.getFileName().toString().toLowerCase(Locale.ROOT)))
                    .forEach(path -> {
                        String name = stripExtension(path.getFileName().toString());
                        CapeEntry existing = entries.get(name);
                        try {
                            long modified = Files.getLastModifiedTime(path).toMillis();
                            if (existing != null
                                    && existing.path.equals(path)
                                    && existing.lastModified == modified) {
                                refreshed.put(name, existing);
                            } else {
                                if (existing != null) {
                                    releaseTexture(existing);
                                }
                                refreshed.put(name, new CapeEntry(name, path, modified));
                            }
                        } catch (Throwable throwable) {
                            refreshed.put(name, new CapeEntry(name, path, 0L));
                        }
                    });
        } catch (Throwable throwable) {
            LOGGER.error("Could not list capes in {}", capeDir, throwable);
            status = "Could not list capes";
        }

        entries.clear();
        entries.putAll(refreshed);

        if (selectedName != null && !selectedName.isBlank()) {
            selected = entries.get(selectedName);
        } else {
            selected = null;
        }

        if (selected != null) {
            ensureTexture(selected);
        } else {
            selectedTexture = null;
        }
    }

    public synchronized void select(String name) {
        CapeEntry entry = entries.get(name);
        if (entry == null) {
            status = "Cape not found";
            return;
        }

        selected = entry;
        selectedName = entry.name;
        selectedTexture = entry.texture;
        writeSelectedName(entry.name);
        ensureTexture(entry);
        status = "Selected " + entry.name;
    }

    public void importFile(Path file) {
        status = "Importing cape...";
        io.execute(() -> {
            try {
                if (!Files.isRegularFile(file)) throw new java.io.IOException("Choose a PNG file");
                try (InputStream input = Files.newInputStream(file)) {
                    finishImport(stripExtension(file.getFileName().toString()), input);
                }
            } catch (Exception ex) { status = "Import failed: " + ex.getMessage(); }
        });
    }

    private void finishImport(String name, InputStream input) throws java.io.IOException {
        String installed = CapePng.install(capeDir, name, CapePng.read(input));
        Minecraft.getInstance().execute(() -> {
            refresh(); select(installed); status = "Imported " + installed;
        });
    }

    public void addFromUrl(String rawUrl) {
        String urlText = rawUrl == null ? "" : rawUrl.trim();
        if (urlText.isEmpty()) {
            status = "Enter a cape URL";
            return;
        }

        if (!urlText.startsWith("https://") && !urlText.startsWith("http://")) {
            status = "Cape URL must use http or https";
            return;
        }

        String name = nameFromUrl(urlText);
        status = "Downloading " + name + "...";

        io.execute(() -> {
            try {
                URL url = URI.create(urlText).toURL();
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.setConnectTimeout(10_000);
                connection.setReadTimeout(20_000);
                connection.setRequestProperty("User-Agent", "EasyClient/26.3");
                connection.setInstanceFollowRedirects(true);

                int response = connection.getResponseCode();
                if (response < 200 || response >= 300) {
                    throw new IllegalStateException("HTTP " + response);
                }

                try (InputStream input = connection.getInputStream()) {
                    finishImport(name, input);
                } finally { connection.disconnect(); }
            } catch (Throwable throwable) {
                LOGGER.error("Could not download cape from {}", urlText, throwable);
                status = "Cape download failed: " + throwable.getMessage();
            }
        });
    }

    public synchronized void delete(String name) {
        CapeEntry entry = entries.get(name);
        if (entry == null) {
            status = "Cape not found";
            return;
        }

        try {
            Files.deleteIfExists(entry.path);
        } catch (Throwable throwable) {
            LOGGER.error("Could not delete cape {}", entry.path, throwable);
            status = "Could not delete " + name;
            return;
        }

        releaseTexture(entry);
        if (selected == entry) {
            selected = null;
            selectedName = "";
            selectedTexture = null;
            writeSelectedName("");
        }
        refresh();
        status = "Deleted " + name;
    }

    public void ensureTexture(CapeEntry entry) {
        if (entry == null || entry.texture != null || entry.loading || !entry.error.isBlank()) {
            return;
        }

        synchronized (entry) {
            if (entry.texture != null || entry.loading) {
                return;
            }
            entry.loading = true;
        }

        io.execute(() -> {
            NativeImage image = null;
            try (InputStream input = Files.newInputStream(entry.path)) {
                image = NativeImage.read(new java.io.ByteArrayInputStream(CapePng.read(input)));

                NativeImage ready = image;
                image = null;
                Minecraft.getInstance().execute(() -> registerTexture(entry, ready));
            } catch (Throwable throwable) {
                LOGGER.error("Could not load cape {}", entry.path, throwable);
                entry.error = "Could not load cape";
                entry.loading = false;
                if (image != null) {
                    image.close();
                }
            }
        });
    }

    private void registerTexture(CapeEntry entry, NativeImage image) {
        try {
            if (entries.get(entry.name) != entry || !Files.isRegularFile(entry.path)) {
                image.close();
                entry.loading = false;
                return;
            }

            TextureManager textureManager = Minecraft.getInstance().getTextureManager();
            Identifier identifier = Identifier.fromNamespaceAndPath(
                    "easyclient",
                    "capes/" + safePath(entry.name) + "_" + TEXTURE_IDS.incrementAndGet()
            );
            textureManager.register(identifier, new DynamicTexture(() -> "EasyClient cape " + entry.name, image));
            entry.texture = identifier;
            entry.error = "";
            if (selected == entry) {
                selectedTexture = identifier;
            }
        } catch (Throwable throwable) {
            LOGGER.error("Could not register cape texture for {}", entry.name, throwable);
            entry.error = "Could not register cape";
            image.close();
        } finally {
            entry.loading = false;
        }
    }

    private void releaseTexture(CapeEntry entry) {
        Identifier identifier = entry.texture;
        entry.texture = null;
        if (identifier == null) {
            return;
        }

        if (selectedTexture == identifier) {
            selectedTexture = null;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null) {
            return;
        }

        minecraft.execute(() -> {
            try {
                minecraft.getTextureManager().release(identifier);
            } catch (Throwable throwable) {
                LOGGER.warn("Could not release cape texture {}", identifier, throwable);
            }
        });
    }

    private void readSelectedName() {
        if (capeDir == null) {
            return;
        }

        Path file = capeDir.resolve("selected.txt");
        if (!Files.isRegularFile(file)) {
            return;
        }

        try {
            selectedName = Files.readString(file).trim();
        } catch (Throwable throwable) {
            LOGGER.warn("Could not read selected cape", throwable);
        }
    }

    private void writeSelectedName(String name) {
        if (capeDir == null) {
            return;
        }

        try {
            Files.writeString(capeDir.resolve("selected.txt"), name == null ? "" : name);
        } catch (Throwable throwable) {
            LOGGER.warn("Could not save selected cape", throwable);
        }
    }

    private static String nameFromUrl(String url) {
        String path = url;
        int query = path.indexOf('?');
        if (query >= 0) {
            path = path.substring(0, query);
        }
        int slash = path.lastIndexOf('/');
        if (slash >= 0) {
            path = path.substring(slash + 1);
        }
        String name = stripExtension(path);
        name = name.replaceAll("[^A-Za-z0-9_-]", "_");
        if (name.isBlank()) {
            name = "cape_" + System.currentTimeMillis();
        }
        return name;
    }

    private static String stripExtension(String name) {
        return name.toLowerCase(Locale.ROOT).endsWith(".png")
                ? name.substring(0, name.length() - 4)
                : name;
    }

    private static String safePath(String name) {
        String safe = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_./-]", "_");
        return safe.isBlank() ? "cape" : safe;
    }

    public static final class CapeEntry {
        private final String name;
        private final Path path;
        private final long lastModified;

        private volatile Identifier texture;
        private volatile boolean loading;
        private volatile String error = "";

        private CapeEntry(String name, Path path, long lastModified) {
            this.name = name;
            this.path = path;
            this.lastModified = lastModified;
        }

        public String name() {
            return name;
        }

        public Path path() {
            return path;
        }

        public Identifier texture() {
            return texture;
        }

        public boolean loading() {
            return loading;
        }

        public String error() {
            return error;
        }
    }
}
