package io.cribest7890.easyclient.ui;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import io.cribest7890.easyclient.EasyClientCore;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ResourcePackDownloaderScreen extends Screen {
    private static final Gson GSON = new Gson();
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    private static final String USER_AGENT = "EasyClient/26.3.0 (github.com/cribest7890/EasyClient)";

    private record PackResult(String projectId, String slug, String title, String description,
                              String author, long downloads) {
    }

    private record PackFile(String url, String filename) {
    }

    private final List<PackResult> results = new ArrayList<>();

    private EditBox searchBox;
    private int selected = -1;
    private int scroll;
    private boolean loading;
    private String status = "";
    private int statusColor = Ui.TEXT_DIM;
    private long statusUntil;

    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;
    private int listX;
    private int listY;
    private int listWidth;
    private int listHeight;
    private int downloadX;
    private int downloadY;

    public ResourcePackDownloaderScreen() {
        super(Component.literal("Resource Pack Downloader"));
    }

    @Override
    protected void init() {
        clearWidgets();

        panelWidth = Math.min(526, width - 24);
        panelHeight = Math.min(334, height - 24);
        panelX = (width - panelWidth) / 2;
        panelY = (height - panelHeight) / 2;
        listX = panelX + 12;
        listY = panelY + 68;
        listWidth = panelWidth - 24;
        listHeight = 190;
        downloadX = panelX + panelWidth - 112;
        downloadY = panelY + panelHeight - 30;

        searchBox = new EditBox(font, listX, panelY + 42, listWidth - 106, 18, Component.literal("Search Modrinth"));
        searchBox.setHint(Component.literal("Search Modrinth resource packs..."));
        searchBox.setBordered(false);
        searchBox.setTextColor(Ui.TEXT);
        addRenderableWidget(searchBox);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, Ui.BG);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        Ui.panel(graphics, panelX, panelY, panelWidth, panelHeight);
        graphics.fill(panelX + 10, panelY + 12, panelX + 13, panelY + 24, Ui.ACCENT);
        graphics.text(font, "Resource Packs", panelX + 19, panelY + 13, Ui.TEXT);
        graphics.text(font, "Search and download packs from Modrinth", panelX + 19 + font.width("Resource Packs") + 10,
                panelY + 14, Ui.TEXT_DIM);

        drawSearch(graphics, mouseX, mouseY);
        drawResults(graphics, mouseX, mouseY);
        drawSelected(graphics, mouseX, mouseY);
        drawButtons(graphics, mouseX, mouseY);

        if (System.currentTimeMillis() < statusUntil && !status.isEmpty()) {
            graphics.text(font, status, panelX + 12, panelY + panelHeight - 12, statusColor);
        }

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    private void drawSearch(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int frameX = listX - 2;
        int frameY = panelY + 40;
        int frameWidth = listWidth - 100;
        graphics.fill(frameX, frameY, frameX + frameWidth + 2, frameY + 22, Ui.PANEL_ALT);

        int searchX = panelX + panelWidth - 112;
        boolean hovered = Ui.hover(mouseX, mouseY, searchX, panelY + 42, 48, 18);
        Ui.button(graphics, font, searchX, panelY + 42, 48, 18, "Search", hovered, true);

        int closeX = panelX + panelWidth - 58;
        boolean closeHovered = Ui.hover(mouseX, mouseY, closeX, panelY + 42, 46, 18);
        Ui.button(graphics, font, closeX, panelY + 42, 46, 18, "Back", closeHovered, false);
    }

    private void drawResults(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.fill(listX, listY, listX + listWidth, listY + listHeight, Ui.PANEL_ALT);

        if (loading) {
            graphics.text(font, "Loading...", listX + 8, listY + 8, Ui.WARN);
            return;
        }

        if (results.isEmpty()) {
            graphics.text(font, "Search for a resource pack to get started.", listX + 8, listY + 8, Ui.TEXT_DIM);
            return;
        }

        int rows = Math.max(1, listHeight / 24);
        for (int row = 0; row < rows; row++) {
            int index = row + scroll;
            if (index >= results.size()) {
                break;
            }

            PackResult result = results.get(index);
            int rowY = listY + 2 + row * 24;
            boolean hovered = Ui.hover(mouseX, mouseY, listX + 2, rowY, listWidth - 4, 23);
            if (index == selected || hovered) {
                graphics.fill(listX + 2, rowY, listX + listWidth - 2, rowY + 23,
                        index == selected ? Ui.ACCENT_DARK : Ui.PANEL_HOVER);
            }

            graphics.text(font, trim(result.title(), listWidth - 170), listX + 8, rowY + 3, Ui.TEXT);
            graphics.text(font, "by " + result.author() + "  |  " + compactDownloads(result.downloads()),
                    listX + 8, rowY + 13, Ui.TEXT_DIM);
        }

        if (results.size() > rows) {
            int barX = listX + listWidth - 5;
            graphics.fill(barX, listY, barX + 3, listY + listHeight, Ui.PANEL);
            int thumbHeight = Math.max(16, listHeight * rows / results.size());
            int thumbY = listY + (listHeight - thumbHeight) * scroll / Math.max(1, results.size() - rows);
            graphics.fill(barX, thumbY, barX + 3, thumbY + thumbHeight, Ui.ACCENT);
        }
    }

    private void drawSelected(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int y = listY + listHeight + 8;
        if (selected < 0 || selected >= results.size()) {
            graphics.text(font, "Select a result to download.", listX, y, Ui.TEXT_DIM);
            return;
        }

        PackResult result = results.get(selected);
        graphics.text(font, trim(result.title(), listWidth - 120), listX, y, Ui.TEXT);
        graphics.text(font, trim(result.description(), listWidth - 120), listX, y + 10, Ui.TEXT_DIM);
        graphics.text(font, "Downloads: " + compactDownloads(result.downloads()), listX, y + 20, Ui.TEXT_DIM);
    }

    private void drawButtons(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        boolean hovered = Ui.hover(mouseX, mouseY, downloadX, downloadY, 100, 20);
        Ui.button(graphics, font, downloadX, downloadY, 100, 20, loading ? "Working..." : "Download", hovered, true);
        boolean backHovered = Ui.hover(mouseX, mouseY, panelX + 12, downloadY, 64, 20);
        Ui.button(graphics, font, panelX + 12, downloadY, 64, 20, "Close", backHovered, false);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) {
            return true;
        }

        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
            return false;
        }

        double mouseX = event.x();
        double mouseY = event.y();

        int searchX = panelX + panelWidth - 112;
        if (Ui.hover(mouseX, mouseY, searchX, panelY + 42, 48, 18)) {
            search();
            return true;
        }

        int closeX = panelX + panelWidth - 58;
        if (Ui.hover(mouseX, mouseY, closeX, panelY + 42, 46, 18)) {
            EasyClientCore.saveConfig();
            minecraft.gui.setScreen(new ClickGuiScreen());
            return true;
        }

        if (mouseY >= listY && mouseY < listY + listHeight && mouseX >= listX && mouseX < listX + listWidth) {
            int row = (int) ((mouseY - listY - 2) / 24);
            int index = row + scroll;
            if (index >= 0 && index < results.size()) {
                selected = index;
                return true;
            }
        }

        if (Ui.hover(mouseX, mouseY, downloadX, downloadY, 100, 20)) {
            download();
            return true;
        }

        if (Ui.hover(mouseX, mouseY, panelX + 12, downloadY, 64, 20)) {
            onClose();
            return true;
        }

        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int rows = Math.max(1, listHeight / 24);
        if (Ui.hover(mouseX, mouseY, listX, listY, listWidth, listHeight) && results.size() > rows) {
            scroll = Ui.clamp(scroll - (int) Math.round(verticalAmount), 0, results.size() - rows);
            return true;
        }

        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER) {
            search();
            return true;
        }

        return super.keyPressed(event);
    }

    private void search() {
        String query = searchBox.getValue().trim();
        if (query.isEmpty()) {
            setStatus("Enter a search term", Ui.WARN);
            return;
        }

        loading = true;
        selected = -1;
        scroll = 0;
        results.clear();
        setStatus("Searching Modrinth...", Ui.TEXT_DIM);

        String facets = URLEncoder.encode("[[\"project_type:resourcepack\"]]", StandardCharsets.UTF_8);
        String url = "https://api.modrinth.com/v2/search?limit=20&facets=" + facets
                + "&query=" + URLEncoder.encode(query, StandardCharsets.UTF_8);
        HttpRequest request = request(url);

        HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    if (response.statusCode() != 200) {
                        throw new IllegalStateException("Modrinth search returned HTTP " + response.statusCode());
                    }
                    return parseSearch(response.body());
                })
                .whenComplete((parsed, throwable) -> minecraft.execute(() -> {
                    loading = false;
                    if (throwable != null) {
                        setStatus(messageOf(throwable), Ui.DANGER);
                        return;
                    }
                    results.addAll(parsed);
                    if (results.isEmpty()) {
                        setStatus("No resource packs found", Ui.WARN);
                    } else {
                        selected = 0;
                        setStatus("Found " + results.size() + " resource pack(s)", Ui.SUCCESS);
                    }
                }));
    }

    private void download() {
        if (loading) {
            return;
        }
        if (selected < 0 || selected >= results.size()) {
            setStatus("Select a resource pack first", Ui.WARN);
            return;
        }

        PackResult result = results.get(selected);
        loading = true;
        setStatus("Resolving " + result.title() + "...", Ui.TEXT_DIM);

        HttpRequest versionRequest = request("https://api.modrinth.com/v2/project/" + result.projectId() + "/version");
        HTTP.sendAsync(versionRequest, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    if (response.statusCode() != 200) {
                        throw new IllegalStateException("Modrinth versions returned HTTP " + response.statusCode());
                    }
                    return parseFile(response.body());
                })
                .thenCompose(file -> HTTP.sendAsync(request(file.url()), HttpResponse.BodyHandlers.ofByteArray())
                        .thenApply(bytes -> new DownloadedFile(file.filename(), bytes.body())))
                .whenComplete((downloaded, throwable) -> minecraft.execute(() -> {
                    loading = false;
                    if (throwable != null) {
                        setStatus(messageOf(throwable), Ui.DANGER);
                        return;
                    }

                    try {
                        Path directory = minecraft.getResourcePackDirectory();
                        Files.createDirectories(directory);
                        String filename = safeFilename(downloaded.filename(), result.slug());
                        Path target = directory.resolve(filename);
                        Files.write(target, downloaded.bytes());
                        minecraft.reloadResourcePacks();
                        setStatus("Downloaded " + filename, Ui.SUCCESS);
                    } catch (Throwable exception) {
                        setStatus(messageOf(exception), Ui.DANGER);
                    }
                }));
    }

    private record DownloadedFile(String filename, byte[] bytes) {
    }

    private List<PackResult> parseSearch(String body) {
        JsonObject root = GSON.fromJson(body, JsonObject.class);
        JsonArray hits = root.getAsJsonArray("hits");
        List<PackResult> parsed = new ArrayList<>();
        if (hits == null) {
            return parsed;
        }

        for (JsonElement element : hits) {
            if (!element.isJsonObject()) {
                continue;
            }
            JsonObject hit = element.getAsJsonObject();
            parsed.add(new PackResult(
                    string(hit, "project_id", string(hit, "slug", "")),
                    string(hit, "slug", ""),
                    string(hit, "title", "Untitled"),
                    string(hit, "description", ""),
                    string(hit, "author", "Unknown"),
                    longValue(hit, "downloads", 0L)
            ));
        }
        return parsed;
    }

    private PackFile parseFile(String body) {
        JsonElement element = GSON.fromJson(body, JsonElement.class);
        if (element == null || !element.isJsonArray()) {
            throw new IllegalStateException("Unexpected Modrinth version response");
        }

        JsonArray versions = element.getAsJsonArray();
        for (JsonElement versionElement : versions) {
            if (!versionElement.isJsonObject()) {
                continue;
            }
            JsonObject version = versionElement.getAsJsonObject();
            JsonArray files = version.getAsJsonArray("files");
            if (files == null || files.isEmpty()) {
                continue;
            }

            JsonObject selectedFile = null;
            for (JsonElement fileElement : files) {
                if (!fileElement.isJsonObject()) {
                    continue;
                }
                JsonObject file = fileElement.getAsJsonObject();
                if (selectedFile == null || booleanValue(file, "primary", false)) {
                    selectedFile = file;
                }
                if (booleanValue(file, "primary", false)) {
                    break;
                }
            }

            if (selectedFile != null) {
                String url = string(selectedFile, "url", "");
                String filename = string(selectedFile, "filename", "");
                if (!url.isBlank()) {
                    return new PackFile(url, filename);
                }
            }
        }

        throw new IllegalStateException("No downloadable file found for this resource pack");
    }

    private HttpRequest request(String url) {
        return HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(30))
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .GET()
                .build();
    }

    private String safeFilename(String filename, String fallback) {
        String name = filename == null ? "" : filename.replace('\\', '/');
        int slash = name.lastIndexOf('/');
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        name = name.replaceAll("[^A-Za-z0-9._-]+", "_");
        if (name.isBlank() || name.equals(".zip")) {
            name = (fallback == null || fallback.isBlank() ? "resourcepack" : fallback) + ".zip";
        }
        if (!name.toLowerCase(Locale.ROOT).endsWith(".zip")) {
            name += ".zip";
        }
        return name;
    }

    private String string(JsonObject object, String key, String fallback) {
        JsonElement element = object.get(key);
        return element == null || element.isJsonNull() ? fallback : element.getAsString();
    }

    private long longValue(JsonObject object, String key, long fallback) {
        JsonElement element = object.get(key);
        return element == null || element.isJsonNull() ? fallback : element.getAsLong();
    }

    private boolean booleanValue(JsonObject object, String key, boolean fallback) {
        JsonElement element = object.get(key);
        return element == null || element.isJsonNull() ? fallback : element.getAsBoolean();
    }

    private String trim(String value, int width) {
        if (value == null) {
            return "";
        }
        return font.width(value) <= width ? value : font.plainSubstrByWidth(value, Math.max(0, width - 12)) + "...";
    }

    private String compactDownloads(long downloads) {
        if (downloads >= 1_000_000L) {
            return String.format(Locale.ROOT, "%.1fM", downloads / 1_000_000.0D);
        }
        if (downloads >= 1_000L) {
            return String.format(Locale.ROOT, "%.1fK", downloads / 1_000.0D);
        }
        return Long.toString(downloads);
    }

    private String messageOf(Throwable throwable) {
        Throwable cause = throwable;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        String message = cause.getMessage();
        return message == null || message.isBlank() ? cause.getClass().getSimpleName() : message;
    }

    private void setStatus(String message, int color) {
        status = message;
        statusColor = color;
        statusUntil = System.currentTimeMillis() + 5000L;
    }

    @Override
    public void onClose() {
        EasyClientCore.saveConfig();
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
