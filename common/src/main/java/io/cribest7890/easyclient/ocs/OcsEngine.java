package io.cribest7890.easyclient.ocs;

import io.cribest7890.easyclient.api.event.AttackEntityEvent;
import io.cribest7890.easyclient.api.event.CancellableEvent;
import io.cribest7890.easyclient.api.event.ChatReceiveEvent;
import io.cribest7890.easyclient.api.event.ClientTickEvent;
import io.cribest7890.easyclient.api.event.EventBus;
import io.cribest7890.easyclient.api.event.HudRenderEvent;
import io.cribest7890.easyclient.api.event.KeyInputEvent;
import io.cribest7890.easyclient.EasyClientCore;
import io.cribest7890.easyclient.api.setting.Setting;
import io.cribest7890.easyclient.module.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.ToDoubleFunction;

public final class OcsEngine {
    private static final Logger LOGGER = LoggerFactory.getLogger("EasyClient/OCS");

    private final ModuleManager modules;
    private final EventBus eventBus;
    private final Map<String, OcsProgram> programs = new ConcurrentHashMap<>();
    private static final Map<String, HudText> HUD_TEXTS = new ConcurrentHashMap<>();
    private final List<EventBus.Subscription> subscriptions = new ArrayList<>();

    private boolean subscribed;

    public OcsEngine(ModuleManager modules, EventBus eventBus) {
        this.modules = modules;
        this.eventBus = eventBus;
    }

    public void subscribe() {
        if (subscribed) {
            return;
        }

        subscribed = true;
        subscriptions.add(eventBus.subscribe(ClientTickEvent.class, event -> dispatch("tick", event)));
        subscriptions.add(eventBus.subscribe(HudRenderEvent.class, event -> {
            renderHudTexts(event);
            dispatch("hud", event);
        }));
        subscriptions.add(eventBus.subscribe(KeyInputEvent.class, event -> dispatch("key", event)));
        subscriptions.add(eventBus.subscribe(ChatReceiveEvent.class, event -> dispatch("chat", event)));
        subscriptions.add(eventBus.subscribe(AttackEntityEvent.class, event -> dispatch("attack", event)));
    }

    public OcsProgram parse(String moduleId, String source) {
        return new Parser(moduleId, source).parse();
    }

    public void register(String moduleId, OcsProgram program) {
        if (moduleId != null && program != null) {
            programs.put(moduleId, program);
        }
    }

    public void unregister(String moduleId) {
        if (moduleId != null) {
            programs.remove(moduleId);
        }
    }

    public void close() {
        for (EventBus.Subscription subscription : subscriptions) {
            subscription.close();
        }
        subscriptions.clear();
        programs.clear();
        HUD_TEXTS.clear();
        subscribed = false;
    }

    private void dispatch(String eventName, Object event) {
        for (Map.Entry<String, OcsProgram> entry : programs.entrySet()) {
            if (!modules.isEnabled(entry.getKey())) {
                continue;
            }

            for (OcsRule rule : entry.getValue().rules()) {
                if (!rule.event().equals(eventName)) {
                    continue;
                }

                boolean matches = true;
                for (OcsCondition condition : rule.conditions()) {
                    try {
                        if (!condition.test(event, modules)) {
                            matches = false;
                            break;
                        }
                    } catch (Throwable throwable) {
                        LOGGER.error("OCS condition failed in module {}", entry.getKey(), throwable);
                        matches = false;
                        break;
                    }
                }

                if (!matches) {
                    continue;
                }

                for (OcsAction action : rule.actions()) {
                    try {
                        action.execute(event, modules, entry.getKey());
                    } catch (Throwable throwable) {
                        LOGGER.error("OCS action failed in module {}", entry.getKey(), throwable);
                    }
                }
            }
        }
    }

    public record OcsProgram(String moduleId, List<OcsRule> rules) {
    }

    public record OcsRule(String event, List<OcsCondition> conditions, List<OcsAction> actions) {
    }

    public record HudText(String text, long expiresAt) {
    }

    @FunctionalInterface
    public interface OcsCondition {
        boolean test(Object event, ModuleManager modules);
    }

    @FunctionalInterface
    public interface OcsAction {
        void execute(Object event, ModuleManager modules, String moduleId);
    }

    private static final class RuleBuilder {
        private final String event;
        private final List<OcsCondition> conditions = new ArrayList<>();
        private final List<OcsAction> actions = new ArrayList<>();

        private RuleBuilder(String event) {
            this.event = event;
        }
    }

    private static final class Parser {
        private final String moduleId;
        private final List<String> lines;
        private final List<OcsRule> rules = new ArrayList<>();

        private RuleBuilder current;
        private int lineNumber;

        private Parser(String moduleId, String source) {
            this.moduleId = moduleId;
            this.lines = List.of(source.replace("\r\n", "\n").replace('\r', '\n').split("\n", -1));
        }

        private OcsProgram parse() {
            for (String raw : lines) {
                lineNumber++;
                String line = stripComment(raw).trim();
                if (line.isEmpty()) {
                    continue;
                }

                boolean closeAfter = false;
                List<String> tokens;
                try {
                    tokens = tokenize(line);
                } catch (IllegalArgumentException ex) {
                    throw error(ex.getMessage());
                }
                if (tokens.isEmpty()) {
                    continue;
                }

                if (tokens.get(tokens.size() - 1).equals("}")) {
                    tokens.remove(tokens.size() - 1);
                    closeAfter = true;
                }

                while (!tokens.isEmpty() && tokens.get(0).equals("{")) {
                    tokens.remove(0);
                }

                if (tokens.isEmpty()) {
                    if (closeAfter) {
                        finishCurrent();
                    }
                    continue;
                }

                String head = tokens.get(0).toLowerCase(Locale.ROOT);
                if (head.equals("on")) {
                    finishCurrent();
                    if (tokens.size() < 2) {
                        throw error("expected an event name after 'on'");
                    }

                    String event = normalizeEvent(tokens.get(1));
                    current = new RuleBuilder(event);

                    List<String> afterEvent = new ArrayList<>(tokens.subList(2, tokens.size()));
                    while (!afterEvent.isEmpty() && afterEvent.get(0).equals("{")) {
                        afterEvent.remove(0);
                    }

                    if (!afterEvent.isEmpty() && afterEvent.get(0).equalsIgnoreCase("if")) {
                        int thenIndex = indexOfIgnoreCase(afterEvent, "then");
                        if (thenIndex >= 0) {
                            current.conditions.addAll(parseConditions(afterEvent.subList(1, thenIndex)));
                            if (thenIndex + 1 < afterEvent.size()) {
                                current.actions.add(parseAction(afterEvent.subList(thenIndex + 1, afterEvent.size())));
                            }
                        } else {
                            current.conditions.addAll(parseConditions(afterEvent.subList(1, afterEvent.size())));
                        }
                    } else if (!afterEvent.isEmpty() && afterEvent.get(0).equalsIgnoreCase("then")) {
                        if (afterEvent.size() == 1) throw error("expected an action after 'then'");
                        current.actions.add(parseAction(afterEvent.subList(1, afterEvent.size())));
                    } else if (!afterEvent.isEmpty()) {
                        current.actions.add(parseAction(afterEvent));
                    }
                } else if (current == null) {
                    throw error("statement outside of an 'on' rule");
                } else if (head.equals("if")) {
                    current.conditions.addAll(parseConditions(tokens.subList(1, tokens.size())));
                } else {
                    current.actions.add(parseAction(tokens));
                }

                if (closeAfter) {
                    finishCurrent();
                }
            }

            finishCurrent();
            if (rules.isEmpty()) {
                throw error("script contains no rules");
            }
            return new OcsProgram(moduleId, List.copyOf(rules));
        }

        private void finishCurrent() {
            if (current == null) {
                return;
            }

            if (current.actions.isEmpty()) {
                throw error("rule for event '" + current.event + "' has no actions");
            }

            rules.add(new OcsRule(current.event, List.copyOf(current.conditions), List.copyOf(current.actions)));
            current = null;
        }

        private List<OcsCondition> parseConditions(List<String> tokens) {
            if (tokens.isEmpty()) {
                throw error("expected a condition");
            }

            List<OcsCondition> conditions = new ArrayList<>();
            List<String> clause = new ArrayList<>();

            for (String token : tokens) {
                if (token.equalsIgnoreCase("and")) {
                    if (clause.isEmpty()) {
                        throw error("unexpected 'and' in condition");
                    }
                    conditions.add(parseCondition(clause));
                    clause.clear();
                } else {
                    clause.add(token);
                }
            }

            if (clause.isEmpty()) throw error("expected a condition after 'and'");
            conditions.add(parseCondition(clause));
            if (conditions.isEmpty()) {
                throw error("expected a condition");
            }
            return conditions;
        }

        private OcsCondition parseCondition(List<String> tokens) {
            String name = tokens.get(0).toLowerCase(Locale.ROOT);

            if (name.equals("not")) {
                if (tokens.size() < 2) {
                    throw error("expected a condition after 'not'");
                }
                OcsCondition inner = parseCondition(tokens.subList(1, tokens.size()));
                return (event, modules) -> !inner.test(event, modules);
            }

            return switch (name) {
                case "always" -> (event, modules) -> true;
                case "air" -> numericCondition(tokens, event -> {
                    LocalPlayer p = player(event);
                    return p == null ? Double.NaN : p.getAirSupply();
                });
                case "saturation" -> numericCondition(tokens, event -> {
                    LocalPlayer p = player(event);
                    return p == null ? Double.NaN : p.getFoodData().getSaturationLevel();
                });
                case "burning" -> (event, modules) -> {
                    LocalPlayer p = player(event);
                    return p != null && p.isOnFire();
                };
                case "health" -> numericCondition(tokens, event -> {
                    LocalPlayer player = player(event);
                    return player == null ? Double.NaN : player.getHealth();
                });
                case "food" -> numericCondition(tokens, event -> {
                    LocalPlayer player = player(event);
                    return player == null ? Double.NaN : player.getFoodData().getFoodLevel();
                });
                case "xp" -> numericCondition(tokens, event -> {
                    LocalPlayer player = player(event);
                    return player == null ? Double.NaN : player.experienceLevel;
                });
                case "y" -> numericCondition(tokens, event -> {
                    LocalPlayer player = player(event);
                    return player == null ? Double.NaN : player.getY();
                });
                case "target_health" -> numericCondition(tokens, event -> {
                    if (event instanceof AttackEntityEvent attack && attack.target() instanceof LivingEntity living) {
                        return living.getHealth();
                    }
                    return Double.NaN;
                });
                case "chat_contains" -> {
                    requireSize(tokens, 2, "chat_contains expects text");
                    String text = tokens.get(1);
                    yield (event, modules) -> event instanceof ChatReceiveEvent chat
                            && chat.message().getString().contains(text);
                }
                case "chat_equals" -> {
                    requireSize(tokens, 2, "chat_equals expects text");
                    String text = tokens.get(1);
                    yield (event, modules) -> event instanceof ChatReceiveEvent chat
                            && chat.message().getString().equals(text);
                }
                case "key" -> {
                    requireSize(tokens, 3, "key expects an operator and a key code");
                    String operator = requireOperator(tokens.get(1));
                    int expected = parseInt(tokens.get(2));
                    yield (event, modules) -> event instanceof KeyInputEvent key
                            && compare(key.key(), operator, expected);
                }
                case "key_down", "key_up" -> {
                    requireSize(tokens, 2, name + " expects a key code");
                    int expected = parseInt(tokens.get(1));
                    boolean down = name.equals("key_down");
                    yield (event, modules) -> event instanceof KeyInputEvent key && key.key() == expected
                            && (down ? key.isPressed() : key.isReleased());
                }
                case "module_enabled" -> {
                    requireSize(tokens, 2, "module_enabled expects a module id");
                    String moduleId = tokens.get(1);
                    yield (event, modules) -> modules.isEnabled(moduleId);
                }
                case "module_disabled" -> {
                    requireSize(tokens, 2, "module_disabled expects a module id");
                    String moduleId = tokens.get(1);
                    yield (event, modules) -> !modules.isEnabled(moduleId);
                }
                case "target_type" -> {
                    requireSize(tokens, 2, "target_type expects an entity type");
                    String type = tokens.get(1);
                    yield (event, modules) -> event instanceof AttackEntityEvent attack
                            && EntityType.getKey(attack.target().getType()).toString().equals(type);
                }
                case "sneaking" -> (event, modules) -> {
                    LocalPlayer player = player(event);
                    return player != null && player.isShiftKeyDown();
                };
                case "sprinting" -> (event, modules) -> {
                    LocalPlayer player = player(event);
                    return player != null && player.isSprinting();
                };
                case "on_ground" -> (event, modules) -> {
                    LocalPlayer player = player(event);
                    return player != null && player.onGround();
                };
                case "holding_item" -> {
                    requireSize(tokens, 2, "holding_item expects an item id");
                    String itemId = tokens.get(1);
                    yield (event, modules) -> {
                        LocalPlayer player = player(event);
                        if (player == null || player.getMainHandItem().isEmpty()) {
                            return false;
                        }
                        return BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem()).toString().equals(itemId);
                    };
                }
                case "server_ip_matches" -> {
                    requireSize(tokens, 2, "server_ip_matches expects text");
                    String text = tokens.get(1);
                    yield (event, modules) -> {
                        Minecraft minecraft = Minecraft.getInstance();
                        ServerData server = minecraft == null ? null : minecraft.getCurrentServer();
                        return server != null && server.ip != null && server.ip.contains(text);
                    };
                }
                default -> throw error("unknown condition '" + name + "'");
            };
        }

        private OcsCondition numericCondition(List<String> tokens, ToDoubleFunction<Object> getter) {
            requireSize(tokens, 3, tokens.get(0) + " expects an operator and a number");
            String operator = requireOperator(tokens.get(1));
            double expected = parseDouble(tokens.get(2));

            return (event, modules) -> {
                double actual = getter.applyAsDouble(event);
                return !Double.isNaN(actual) && compare(actual, operator, expected);
            };
        }

        private OcsAction parseAction(List<String> tokens) {
            String name = tokens.get(0).toLowerCase(Locale.ROOT);

            return switch (name) {
                case "message" -> {
                    requireSize(tokens, 2, "message expects text");
                    String text = tokens.get(1);
                    yield (event, modules, moduleId) -> sendClientMessage(text);
                }
                case "chat" -> {
                    requireSize(tokens, 2, "chat expects text");
                    String text = tokens.get(1);
                    yield (event, modules, moduleId) -> sendChat(text);
                }
                case "log" -> {
                    requireSize(tokens, 2, "log expects text");
                    String text = tokens.get(1);
                    yield (event, modules, moduleId) -> LOGGER.info("[OCS] {}", text);
                }
                case "toggle" -> {
                    requireSize(tokens, 2, "toggle expects a module id");
                    String moduleId = tokens.get(1);
                    yield (event, modules, actionModuleId) -> modules.setEnabled(moduleId, !modules.isEnabled(moduleId));
                }
                case "enable" -> {
                    requireSize(tokens, 2, "enable expects a module id");
                    String moduleId = tokens.get(1);
                    yield (event, modules, actionModuleId) -> modules.setEnabled(moduleId, true);
                }
                case "disable" -> {
                    requireSize(tokens, 2, "disable expects a module id");
                    String moduleId = tokens.get(1);
                    yield (event, modules, actionModuleId) -> modules.setEnabled(moduleId, false);
                }
                case "set" -> {
                    requireSize(tokens, 3, "set expects <module>.<setting> and a value");
                    String target = tokens.get(1);
                    int dot = target.indexOf('.');
                    if (dot <= 0 || dot == target.length() - 1) {
                        throw error("set target must be <module>.<setting>");
                    }
                    String moduleId = target.substring(0, dot);
                    String settingName = target.substring(dot + 1);
                    String value = tokens.get(2);
                    yield (event, modules, actionModuleId) -> modules.getModule(moduleId)
                            .flatMap(module -> module.setting(settingName))
                            .ifPresent(setting -> applySetting(setting, value));
                }
                case "cancel" -> (event, modules, moduleId) -> {
                    if (event instanceof CancellableEvent cancellableEvent) {
                        cancellableEvent.cancel();
                    }
                };
                case "display_hud_text" -> {
                    requireSize(tokens, 2, "display_hud_text expects text");
                    String text = tokens.get(1);
                    yield (event, modules, moduleId) -> displayHudText(moduleId, text);
                }
                case "play_sound" -> {
                    requireSize(tokens, 2, "play_sound expects a sound id");
                    String soundId = tokens.get(1);
                    yield (event, modules, moduleId) -> playSound(soundId);
                }
                case "switch_profile" -> {
                    requireSize(tokens, 2, "switch_profile expects a profile name");
                    String profile = tokens.get(1);
                    yield (event, modules, moduleId) -> switchProfile(profile);
                }
                default -> throw error("unknown action '" + name + "'");
            };
        }

        private String normalizeEvent(String event) {
            return switch (event.toLowerCase(Locale.ROOT)) {
                case "tick", "client_tick" -> "tick";
                case "hud", "hud_render" -> "hud";
                case "key", "key_input" -> "key";
                case "chat", "chat_receive" -> "chat";
                case "attack", "attack_entity" -> "attack";
                default -> throw error("unknown event '" + event + "'");
            };
        }

        private void requireSize(List<String> tokens, int size, String message) {
            if (tokens.size() < size) {
                throw error(message);
            }
        }

        private String requireOperator(String operator) {
            if (!isOperator(operator)) {
                throw error("unknown operator '" + operator + "'");
            }
            return operator;
        }

        private double parseDouble(String value) {
            try {
                return Double.parseDouble(value);
            } catch (RuntimeException exception) {
                throw error("expected a number, got '" + value + "'");
            }
        }

        private int parseInt(String value) {
            try {
                return Integer.parseInt(value);
            } catch (RuntimeException exception) {
                throw error("expected an integer, got '" + value + "'");
            }
        }

        private IllegalArgumentException error(String message) {
            return new IllegalArgumentException("OCS line " + lineNumber + ": " + message);
        }
    }

    private static void renderHudTexts(HudRenderEvent event) {
        long now = System.currentTimeMillis();
        HUD_TEXTS.entrySet().removeIf(entry -> entry.getValue().expiresAt() <= now);

        int index = 0;
        for (HudText hudText : HUD_TEXTS.values()) {
            String text = hudText.text();
            int x = (event.width() - event.font().width(text)) / 2;
            int y = 12 + index * 12;
            event.graphics().text(event.font(), text, x, y, 0xFFFFFFFF);
            index++;
        }
    }

    private static void displayHudText(String moduleId, String text) {
        if (moduleId != null && text != null && !text.isBlank()) {
            HUD_TEXTS.put(moduleId, new HudText(text, System.currentTimeMillis() + 3000L));
        }
    }

    private static void playSound(String soundId) {
        Identifier identifier = Identifier.tryParse(soundId);
        if (identifier == null) {
            LOGGER.warn("OCS invalid sound id '{}'", soundId);
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null) {
            return;
        }

        SoundEvent sound = BuiltInRegistries.SOUND_EVENT.getOptional(identifier).orElse(null);
        if (sound != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(sound, 1.0F));
        }
    }

    private static void switchProfile(String profile) {
        EasyClientCore core = EasyClientCore.getInstance();
        if (core != null) {
            core.profileManager().switchProfile(profile);
        }
    }

    private static void sendClientMessage(String text) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.gui == null || minecraft.gui.hud == null) {
            return;
        }

        var chat = minecraft.gui.hud.getChat();
        if (chat != null) {
            chat.addClientSystemMessage(Component.literal(text));
        }
    }

    private static void sendChat(String text) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null && minecraft.player != null && minecraft.player.connection != null) {
            minecraft.player.connection.sendChat(text);
        }
    }

    private static void applySetting(Setting<?> setting, String value) {
        try {
            setting.setFromString(value);
        } catch (Throwable throwable) {
            LOGGER.warn("OCS could not set {}: {}", setting.name(), throwable.getMessage());
        }
    }

    private static LocalPlayer player(Object event) {
        if (event instanceof AttackEntityEvent attack && attack.player() instanceof LocalPlayer localPlayer) {
            return localPlayer;
        }

        Minecraft minecraft = Minecraft.getInstance();
        return minecraft == null ? null : minecraft.player;
    }

    private static boolean compare(double actual, String operator, double expected) {
        return switch (operator) {
            case "<" -> actual < expected;
            case "<=" -> actual <= expected;
            case ">" -> actual > expected;
            case ">=" -> actual >= expected;
            case "==" -> actual == expected;
            case "!=" -> actual != expected;
            default -> false;
        };
    }

    private static boolean isOperator(String operator) {
        return switch (operator) {
            case "<", "<=", ">", ">=", "==", "!=" -> true;
            default -> false;
        };
    }

    private static int indexOfIgnoreCase(List<String> tokens, String value) {
        for (int index = 0; index < tokens.size(); index++) {
            if (tokens.get(index).equalsIgnoreCase(value)) {
                return index;
            }
        }
        return -1;
    }

    private static String stripComment(String line) {
        boolean inQuote = false;

        for (int index = 0; index < line.length(); index++) {
            char character = line.charAt(index);
            if (inQuote && character == '\\' && index + 1 < line.length()) {
                index++;
                continue;
            }
            if (character == '"') {
                inQuote = !inQuote;
                continue;
            }

            if (!inQuote) {
                if (character == '#') {
                    return line.substring(0, index);
                }
                if (character == '/' && index + 1 < line.length() && line.charAt(index + 1) == '/') {
                    return line.substring(0, index);
                }
            }
        }

        return line;
    }

    private static List<String> tokenize(String line) {
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuote = false;

        for (int index = 0; index < line.length(); index++) {
            char character = line.charAt(index);

            if (character == '"') {
                inQuote = !inQuote;
                continue;
            }

            if (!inQuote && (character == '{' || character == '}')) {
                if (!current.isEmpty()) {
                    tokens.add(current.toString());
                    current.setLength(0);
                }
                tokens.add(String.valueOf(character));
                continue;
            }

            if (!inQuote && Character.isWhitespace(character)) {
                if (!current.isEmpty()) {
                    tokens.add(current.toString());
                    current.setLength(0);
                }
                continue;
            }

            if (inQuote && character == '\\' && index + 1 < line.length()) {
                char escaped = line.charAt(++index);
                current.append(switch (escaped) {
                    case 'n' -> '\n';
                    case 't' -> '\t';
                    default -> escaped;
                });
                continue;
            }

            current.append(character);
        }

        if (inQuote) {
            throw new IllegalArgumentException("Unterminated string in OCS script");
        }
        if (!current.isEmpty()) {
            tokens.add(current.toString());
        }
        return tokens;
    }
}
