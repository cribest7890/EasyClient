package io.cribest7890.easyclient.ui;

import com.mojang.blaze3d.platform.InputConstants;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import io.cribest7890.easyclient.EasyClientCore;
import io.cribest7890.easyclient.api.ModuleCategory;
import io.cribest7890.easyclient.module.ModuleDescriptor;
import io.cribest7890.easyclient.ocs.OcsEngine;
import io.cribest7890.easyclient.ocs.OcsModule;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public final class OcsEditorScreen extends Screen {
    private static final Gson GSON = new Gson();

    private enum EventType {
        ON_TICK("OnTick", "tick", ""),
        ON_KEY_PRESS("OnKeyPress", "key", "344"),
        ON_CHAT_RECEIVE("OnChatReceive", "chat", ""),
        ON_ATTACK_ENTITY("OnAttackEntity", "attack", "");

        private final String label;
        private final String ocs;
        private final String defaultParam;

        EventType(String label, String ocs, String defaultParam) {
            this.label = label;
            this.ocs = ocs;
            this.defaultParam = defaultParam;
        }
    }

    private enum ConditionType {
        MESSAGE_CONTAINS("MessageContains", "chat_contains", "hello"),
        HEALTH_BELOW("HealthBelow", "health", "10"),
        HOLDING_ITEM("HoldingItem", "holding_item", "minecraft:diamond_sword"),
        SERVER_IP_MATCHES("ServerIpMatches", "server_ip_matches", "hypixel.net"),
        AIR_BELOW("AirBelow", "air", "100");

        private final String label;
        private final String ocs;
        private final String defaultParam;

        ConditionType(String label, String ocs, String defaultParam) {
            this.label = label;
            this.ocs = ocs;
            this.defaultParam = defaultParam;
        }
    }

    private enum ActionType {
        SEND_CHAT_MESSAGE("SendChatMessage", "chat", "Hello from EasyClient"),
        DISPLAY_HUD_TEXT("DisplayHudText", "display_hud_text", "Hello"),
        PLAY_SOUND("PlaySound", "play_sound", "minecraft:entity.experience_orb.pickup"),
        TOGGLE_MODULE("ToggleModule", "toggle", "clickgui"),
        SWITCH_PROFILE("SwitchProfile", "switch_profile", "default");

        private final String label;
        private final String ocs;
        private final String defaultParam;

        ActionType(String label, String ocs, String defaultParam) {
            this.label = label;
            this.ocs = ocs;
            this.defaultParam = defaultParam;
        }
    }

    private static final class ChainNode {
        private final boolean event;
        private final Object type;
        private String param;

        private ChainNode(boolean event, Object type, String param) {
            this.event = event;
            this.type = type;
            this.param = param == null ? "" : param;
        }

        private String label() {
            if (event) {
                return ((EventType) type).label;
            }
            if (type instanceof ConditionType conditionType) {
                return conditionType.label;
            }
            return ((ActionType) type).label;
        }

        private String ocsName() {
            if (event) {
                return ((EventType) type).ocs;
            }
            if (type instanceof ConditionType conditionType) {
                return conditionType.ocs;
            }
            return ((ActionType) type).ocs;
        }
    }

    private record NodeBounds(ChainNode node, int x, int y, int width, int height) {
    }

    private final List<ChainNode> conditions = new ArrayList<>();
    private final List<ChainNode> actions = new ArrayList<>();
    private final List<NodeBounds> chainBounds = new ArrayList<>();

    private EditBox nameBox;
    private EditBox idBox;
    private EditBox authorBox;
    private EditBox descriptionBox;
    private EditBox paramBox;

    private String name = "My OCS Module";
    private String id = "my_ocs_module";
    private String author = "Unknown";
    private String description = "Created with the EasyClient OCS visual builder.";
    private ModuleCategory category = ModuleCategory.PVP;

    private ChainNode eventNode = new ChainNode(true, EventType.ON_TICK, "");
    private ChainNode selectedNode;
    private String testModuleId;
    private String status = "";
    private int statusColor = Ui.TEXT_DIM;
    private long statusUntil;

    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;
    private int metaY;
    private int builderY;
    private int chainY;
    private int paramY;
    private int buttonY;

    public OcsEditorScreen() {
        super(Component.literal("OCS Visual Builder"));
    }

    @Override
    protected void init() {
        clearWidgets();

        panelWidth = Math.min(548, width - 24);
        panelHeight = Math.min(366, height - 24);
        panelX = (width - panelWidth) / 2;
        panelY = (height - panelHeight) / 2;
        metaY = panelY + 38;
        builderY = panelY + 108;
        chainY = panelY + 220;
        paramY = panelY + 294;
        buttonY = panelY + panelHeight - 30;

        nameBox = addField(panelX + 12, metaY + 10, 150, name, 48, value -> name = value);
        idBox = addField(panelX + 172, metaY + 10, 130, id, 64, value -> id = value);
        authorBox = addField(panelX + 312, metaY + 10, 100, author, 32, value -> author = value);
        descriptionBox = addField(panelX + 12, metaY + 44, 400, description, 96, value -> description = value);
        paramBox = addField(panelX + 140, paramY, 250, "", 120, value -> {
            if (selectedNode != null) {
                selectedNode.param = value == null ? "" : value;
            }
        });
        paramBox.setEditable(false);

        updateParamBox();
    }

    private EditBox addField(int x, int y, int width, String value, int maxLength, java.util.function.Consumer<String> responder) {
        EditBox box = new EditBox(font, x, y, width, 18, Component.literal(""));
        box.setBordered(false);
        box.setTextColor(Ui.TEXT);
        box.setMaxLength(maxLength);
        box.setValue(value);
        box.setResponder(responder);
        addRenderableWidget(box);
        return box;
    }

    private void updateParamBox() {
        if (paramBox == null) {
            return;
        }

        if (selectedNode == null) {
            paramBox.setValue("");
            paramBox.setEditable(false);
        } else {
            paramBox.setValue(selectedNode.param);
            paramBox.setEditable(true);
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, Ui.BG);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        Ui.panel(graphics, panelX, panelY, panelWidth, panelHeight);
        graphics.fill(panelX + 10, panelY + 12, panelX + 13, panelY + 24, Ui.ACCENT);
        graphics.text(font, "OCS Visual Builder", panelX + 19, panelY + 13, Ui.TEXT);
        graphics.text(font, "Build event-driven modules without code.", panelX + 19 + font.width("OCS Visual Builder") + 10,
                panelY + 14, Ui.TEXT_DIM);

        drawMeta(graphics, mouseX, mouseY);
        drawBuilder(graphics, mouseX, mouseY);
        drawChain(graphics, mouseX, mouseY);
        drawParamRow(graphics, mouseX, mouseY);
        drawButtons(graphics, mouseX, mouseY);

        if (System.currentTimeMillis() < statusUntil && !status.isEmpty()) {
            graphics.text(font, status, panelX + 12, panelY + panelHeight - 12, statusColor);
        }

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    private void drawMeta(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(font, "Name", panelX + 12, metaY, Ui.TEXT_DIM);
        graphics.text(font, "ID", panelX + 172, metaY, Ui.TEXT_DIM);
        graphics.text(font, "Author", panelX + 312, metaY, Ui.TEXT_DIM);
        graphics.text(font, "Category", panelX + 422, metaY, Ui.TEXT_DIM);
        graphics.text(font, "Description", panelX + 12, metaY + 34, Ui.TEXT_DIM);

        int categoryX = panelX + 422;
        int categoryY = metaY + 10;
        boolean hovered = Ui.hover(mouseX, mouseY, categoryX, categoryY, 106, 18);
        Ui.button(graphics, font, categoryX, categoryY, 106, 18, category.name(), hovered, false);

        drawFieldFrame(graphics, nameBox);
        drawFieldFrame(graphics, idBox);
        drawFieldFrame(graphics, authorBox);
        drawFieldFrame(graphics, descriptionBox);
    }

    private void drawFieldFrame(GuiGraphicsExtractor graphics, EditBox box) {
        int x = box.getX();
        int y = box.getY();
        int width = box.getWidth();
        graphics.fill(x - 2, y - 2, x + width + 2, y + 20, Ui.PANEL_ALT);
    }

    private void drawBuilder(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        drawColumn(graphics, "Events", panelX + 12, builderY, 140, EventType.values(), mouseX, mouseY);
        drawColumn(graphics, "Conditions", panelX + 164, builderY, 160, ConditionType.values(), mouseX, mouseY);
        drawColumn(graphics, "Actions", panelX + 336, builderY, 200, ActionType.values(), mouseX, mouseY);
    }

    private void drawColumn(GuiGraphicsExtractor graphics, String title, int x, int y, int width, Object[] values,
                            int mouseX, int mouseY) {
        graphics.text(font, title, x, y, Ui.TEXT);
        int rowY = y + 13;
        for (Object value : values) {
            boolean hovered = Ui.hover(mouseX, mouseY, x, rowY, width, 18);
            graphics.fill(x, rowY, x + width, rowY + 18, hovered ? Ui.PANEL_HOVER : Ui.PANEL_ALT);
            graphics.text(font, labelOf(value), x + 5, rowY + 5, hovered ? Ui.TEXT : Ui.TEXT_DIM);
            rowY += 20;
        }
    }

    private String labelOf(Object value) {
        if (value instanceof EventType eventType) {
            return eventType.label;
        }
        if (value instanceof ConditionType conditionType) {
            return conditionType.label;
        }
        return ((ActionType) value).label;
    }

    private void drawChain(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        chainBounds.clear();
        graphics.text(font, "Rule Chain", panelX + 12, chainY - 12, Ui.TEXT);
        graphics.fill(panelX + 12, chainY, panelX + panelWidth - 12, chainY + 64, Ui.PANEL_ALT);

        int x = panelX + 18;
        int y = chainY + 6;
        List<ChainNode> chain = new ArrayList<>();
        if (eventNode != null) {
            chain.add(eventNode);
        }
        chain.addAll(conditions);
        chain.addAll(actions);

        for (ChainNode node : chain) {
            String label = node.label();
            int width = font.width(label) + 14;
            if (x + width > panelX + panelWidth - 18) {
                x = panelX + 18;
                y += 20;
            }
            if (y + 18 > chainY + 62) {
                break;
            }

            boolean selected = node == selectedNode;
            boolean hovered = Ui.hover(mouseX, mouseY, x, y, width, 18);
            int fill = selected ? Ui.ACCENT_DARK : hovered ? Ui.PANEL_HOVER : Ui.PANEL;
            graphics.fill(x, y, x + width, y + 18, fill);
            graphics.text(font, label, x + 7, y + 5, selected || hovered ? Ui.TEXT : Ui.TEXT_DIM);
            chainBounds.add(new NodeBounds(node, x, y, width, 18));
            x += width + 4;
        }

        if (chain.size() <= 1) {
            graphics.text(font, "Click an event, condition, or action above to add it.",
                    panelX + 18, chainY + 42, Ui.TEXT_DIM);
        }
    }

    private void drawParamRow(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        String label = selectedNode == null ? "Parameter" : selectedNode.label() + " parameter";
        graphics.text(font, label, panelX + 12, paramY + 5, Ui.TEXT_DIM);
        drawFieldFrame(graphics, paramBox);

        boolean removeHovered = Ui.hover(mouseX, mouseY, panelX + 400, paramY, 62, 18);
        Ui.button(graphics, font, panelX + 400, paramY, 62, 18, "Remove", removeHovered, false);
        boolean clearHovered = Ui.hover(mouseX, mouseY, panelX + 470, paramY, 58, 18);
        Ui.button(graphics, font, panelX + 470, paramY, 58, 18, "Clear", clearHovered, false);
    }

    private void drawButtons(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        boolean testHovered = Ui.hover(mouseX, mouseY, panelX + 12, buttonY, 96, 20);
        Ui.button(graphics, font, panelX + 12, buttonY, 96, 20, "Test Live", testHovered, true);
        boolean exportHovered = Ui.hover(mouseX, mouseY, panelX + 116, buttonY, 104, 20);
        Ui.button(graphics, font, panelX + 116, buttonY, 104, 20, "Export .jar", exportHovered, true);
        boolean backHovered = Ui.hover(mouseX, mouseY, panelX + 228, buttonY, 70, 20);
        Ui.button(graphics, font, panelX + 228, buttonY, 70, 20, "Back", backHovered, false);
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

        int categoryX = panelX + 422;
        int categoryY = metaY + 10;
        if (Ui.hover(mouseX, mouseY, categoryX, categoryY, 106, 18)) {
            ModuleCategory[] values = ModuleCategory.values();
            category = values[(category.ordinal() + 1) % values.length];
            return true;
        }

        if (handleColumnClick(mouseX, mouseY, panelX + 12, builderY, 140, EventType.values(), true)
                || handleColumnClick(mouseX, mouseY, panelX + 164, builderY, 160, ConditionType.values(), false)
                || handleColumnClick(mouseX, mouseY, panelX + 336, builderY, 200, ActionType.values(), false)) {
            return true;
        }

        for (NodeBounds bounds : chainBounds) {
            if (Ui.hover(mouseX, mouseY, bounds.x, bounds.y, bounds.width, bounds.height)) {
                selectedNode = bounds.node;
                updateParamBox();
                return true;
            }
        }

        if (Ui.hover(mouseX, mouseY, panelX + 400, paramY, 62, 18)) {
            removeSelected();
            return true;
        }

        if (Ui.hover(mouseX, mouseY, panelX + 470, paramY, 58, 18)) {
            conditions.clear();
            actions.clear();
            selectedNode = null;
            updateParamBox();
            return true;
        }

        if (Ui.hover(mouseX, mouseY, panelX + 12, buttonY, 96, 20)) {
            testLive();
            return true;
        }

        if (Ui.hover(mouseX, mouseY, panelX + 116, buttonY, 104, 20)) {
            exportJar();
            return true;
        }

        if (Ui.hover(mouseX, mouseY, panelX + 228, buttonY, 70, 20)) {
            EasyClientCore.saveConfig();
            minecraft.gui.setScreen(new ClickGuiScreen());
            return true;
        }

        return false;
    }

    private boolean handleColumnClick(double mouseX, double mouseY, int x, int y, int width, Object[] values,
                                      boolean eventColumn) {
        int rowY = y + 13;
        for (Object value : values) {
            if (Ui.hover(mouseX, mouseY, x, rowY, width, 18)) {
                if (eventColumn) {
                    EventType eventType = (EventType) value;
                    eventNode = new ChainNode(true, eventType, eventType.defaultParam);
                    if (selectedNode == null || selectedNode.event) {
                        selectedNode = eventNode;
                        updateParamBox();
                    }
                } else if (value instanceof ConditionType conditionType) {
                    ChainNode node = new ChainNode(false, conditionType, conditionType.defaultParam);
                    conditions.add(node);
                    selectedNode = node;
                    updateParamBox();
                } else {
                    ActionType actionType = (ActionType) value;
                    ChainNode node = new ChainNode(false, actionType, actionType.defaultParam);
                    actions.add(node);
                    selectedNode = node;
                    updateParamBox();
                }
                return true;
            }
            rowY += 20;
        }
        return false;
    }

    private void removeSelected() {
        if (selectedNode == null || selectedNode.event) {
            setStatus("Select a condition or action to remove", Ui.WARN);
            return;
        }

        conditions.remove(selectedNode);
        actions.remove(selectedNode);
        selectedNode = null;
        updateParamBox();
    }

    private void testLive() {
        try {
            EasyClientCore core = EasyClientCore.getInstance();
            if (core == null || core.moduleManager() == null || core.ocsEngine() == null) {
                throw new IllegalStateException("EasyClient core is not ready");
            }

            String moduleId = ensureId();
            if (moduleId.equals(testModuleId)) {
                unregisterTestModule();
            } else if (core.moduleManager().getModule(moduleId).isPresent()) {
                throw new IllegalStateException("Module id '" + moduleId + "' is already loaded; use another id");
            }

            String source = buildSource();
            OcsEngine.OcsProgram program = core.ocsEngine().parse(moduleId, source);
            ModuleDescriptor descriptor = descriptor(moduleId);
            OcsModule module = new OcsModule(descriptor, program);

            if (!core.moduleManager().register(module)) {
                throw new IllegalStateException("Could not register test module '" + moduleId + "'");
            }

            core.ocsEngine().register(moduleId, program);
            module.setEnabled(true);
            testModuleId = moduleId;
            setStatus("Test module '" + moduleId + "' is now live", Ui.SUCCESS);
        } catch (Throwable throwable) {
            setStatus(messageOf(throwable), Ui.DANGER);
        }
    }

    private void exportJar() {
        try {
            EasyClientCore core = EasyClientCore.getInstance();
            if (core == null || core.platform() == null) {
                throw new IllegalStateException("EasyClient core is not ready");
            }

            String moduleId = ensureId();
            String source = buildSource();
            core.ocsEngine().parse(moduleId, source);

            if (core.moduleManager() != null) {
                core.moduleManager().getModule(moduleId).ifPresent(module -> {
                    if (!module.isExternal() && !moduleId.equals(testModuleId)) {
                        throw new IllegalStateException("Module id '" + moduleId + "' is reserved by a built-in module");
                    }
                });
            }

            unregisterTestModule();

            Path modulesDir = core.platform().modulesDir();
            Files.createDirectories(modulesDir);
            Path target = modulesDir.resolve(moduleId + ".jar");

            try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(target), StandardCharsets.UTF_8)) {
                zip.putNextEntry(new ZipEntry("module.json"));
                zip.write(GSON.toJson(descriptorJson(moduleId)).getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();

                zip.putNextEntry(new ZipEntry("main.ocs"));
                zip.write(source.getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }

            EasyClientCore.reloadExternalModules();
            setStatus("Exported and hot-reloaded " + target.getFileName(), Ui.SUCCESS);
        } catch (Throwable throwable) {
            setStatus(messageOf(throwable), Ui.DANGER);
        }
    }

    private void unregisterTestModule() {
        if (testModuleId == null) {
            return;
        }

        EasyClientCore core = EasyClientCore.getInstance();
        if (core != null) {
            if (core.moduleManager() != null) {
                core.moduleManager().unregister(testModuleId);
            }
            if (core.ocsEngine() != null) {
                core.ocsEngine().unregister(testModuleId);
            }
        }
        testModuleId = null;
    }

    private String ensureId() {
        String moduleId = idBox.getValue().trim();
        if (moduleId.isEmpty()) {
            moduleId = slug(nameBox.getValue());
            idBox.setValue(moduleId);
        }

        if (!moduleId.matches("[A-Za-z0-9_.-]+")) {
            throw new IllegalArgumentException("ID may only contain letters, numbers, '.', '_' and '-'");
        }
        return moduleId;
    }

    private String slug(String value) {
        String slug = value == null ? "" : value.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9_.-]+", "-")
                .replaceAll("^-+|-+$", "");
        return slug.isBlank() ? "custom_module" : slug;
    }

    private String buildSource() {
        if (eventNode == null) {
            throw new IllegalStateException("Select an event");
        }
        if (actions.isEmpty()) {
            throw new IllegalStateException("Add at least one action");
        }

        StringBuilder source = new StringBuilder();
        source.append("on ").append(eventNode.ocsName()).append('\n');

        if (eventNode.type == EventType.ON_KEY_PRESS) {
            String key = eventNode.param.trim();
            if (key.isEmpty()) {
                throw new IllegalStateException("OnKeyPress needs a key code parameter");
            }
            source.append("if key_down ").append(key).append('\n');
        }

        for (ChainNode condition : conditions) {
            requireParam(condition);
            if (condition.type == ConditionType.HEALTH_BELOW || condition.type == ConditionType.AIR_BELOW) {
                source.append("if ").append(condition.ocsName()).append(" < ").append(condition.param.trim()).append('\n');
            } else {
                source.append("if ").append(condition.ocsName()).append(" \"").append(escape(condition.param)).append("\"\n");
            }
        }

        for (ChainNode action : actions) {
            requireParam(action);
            source.append(action.ocsName()).append(" \"").append(escape(action.param)).append("\"\n");
        }

        return source.toString();
    }

    private void requireParam(ChainNode node) {
        if (node.param == null || node.param.isBlank()) {
            throw new IllegalStateException(node.label() + " needs a parameter");
        }
    }

    private String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private ModuleDescriptor descriptor(String moduleId) {
        return new ModuleDescriptor(
                moduleId,
                nameBox.getValue().isBlank() ? moduleId : nameBox.getValue().trim(),
                descriptionBox.getValue().trim(),
                authorBox.getValue().isBlank() ? "Unknown" : authorBox.getValue().trim(),
                "1.0.0",
                category,
                "ocs",
                ""
        );
    }

    private JsonObject descriptorJson(String moduleId) {
        ModuleDescriptor descriptor = descriptor(moduleId);
        JsonObject object = new JsonObject();
        object.addProperty("id", descriptor.id());
        object.addProperty("name", descriptor.name());
        object.addProperty("description", descriptor.description());
        object.addProperty("author", descriptor.author());
        object.addProperty("version", descriptor.version());
        object.addProperty("category", descriptor.category().name());
        object.addProperty("type", descriptor.type());
        return object;
    }

    private String messageOf(Throwable throwable) {
        String message = throwable.getMessage();
        return message == null || message.isBlank() ? throwable.getClass().getSimpleName() : message;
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
