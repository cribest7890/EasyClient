package io.cribest7890.easyclient.modules;

import com.mojang.blaze3d.platform.InputConstants;
import io.cribest7890.easyclient.api.HudModule;
import io.cribest7890.easyclient.api.ModuleCategory;
import io.cribest7890.easyclient.api.event.ChatReceiveEvent;
import io.cribest7890.easyclient.api.event.ClientTickEvent;
import io.cribest7890.easyclient.api.event.HudRenderEvent;
import io.cribest7890.easyclient.api.event.KeyInputEvent;
import io.cribest7890.easyclient.api.event.MouseInputEvent;
import io.cribest7890.easyclient.api.event.MouseMoveEvent;
import io.cribest7890.easyclient.api.setting.BooleanSetting;
import io.cribest7890.easyclient.api.setting.ColorSetting;
import io.cribest7890.easyclient.api.setting.KeybindSetting;
import io.cribest7890.easyclient.api.setting.NumberSetting;
import io.cribest7890.easyclient.api.setting.StringSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ServerSeedModule extends HudModule {
    private static final long MASK48 = 0xFFFF_FFFF_FFFFL;
    private static final long JAVA_MULTIPLIER = 0x5DEECE66DL;
    private static final long JAVA_ADDEND = 0xBL;
    private static final long FLOOR_HASH = 2_042_456_806L;
    private static final long ROOF_HASH = 343_340_730L;
    private static final long FALLBACK_LO = 0x9E3779B97F4A7C15L;
    private static final long FALLBACK_HI = 0x6A09E667F3BCC909L;
    private static final String FLOOR_ID = "minecraft:bedrock_floor";
    private static final String ROOF_ID = "minecraft:bedrock_roof";
    private static final Pattern SEED_PATTERN = Pattern.compile(
            "(?i)seed\\s*[:=]?\\s*\\[?\\s*(-?\\d{1,19})"
    );
    private static final int MAX_SAMPLES = 128;
    private static final int MAX_SEARCH_SAMPLES = 64;

    private final BooleanSetting showHud;
    private final BooleanSetting clickToCopy;
    private final BooleanSetting autoVerify;
    private final NumberSetting sampleRadius;
    private final NumberSetting searchLimit;
    private final ColorSetting textColor;
    private final KeybindSetting copyKey;
    private final KeybindSetting searchKey;
    private final KeybindSetting requestKey;
    private final StringSetting seedInput;

    private final Set<Long> seenPositions = new HashSet<>();
    private final List<BedrockSample> samples = new CopyOnWriteArrayList<>();

    private volatile String seed = "";
    private volatile String seedLabel = "Seed";
    private volatile String status = "Waiting for a world";
    private volatile boolean structureSeed;
    private volatile boolean searchRunning;
    private volatile long searched;
    private volatile long searchTotal;
    private volatile long cursor;
    private volatile int tickCounter;
    private volatile String lastSeedInput = "";
    private volatile double lastMouseX;
    private volatile double lastMouseY;

    private ExecutorService worker;

    public ServerSeedModule() {
        super(
                "serverseed",
                "Server Seed",
                "Collects bedrock patterns and resolves the world or structure seed",
                4,
                260,
                176,
                42,
                ModuleCategory.WORLD
        );
        this.showHud = addSetting(new BooleanSetting("showHud", "Show the seed HUD", true));
        this.clickToCopy = addSetting(new BooleanSetting("clickToCopy", "Click the HUD to copy the seed", true));
        this.autoVerify = addSetting(new BooleanSetting("autoVerify", "Verify seeds against collected bedrock", true));
        this.sampleRadius = addSetting(new NumberSetting(
                "sampleRadius",
                "Chunk radius sampled for bedrock",
                4.0D,
                1.0D,
                16.0D,
                1.0D
        ));
        this.searchLimit = addSetting(new NumberSetting(
                "searchLimit",
                "Maximum 48-bit structure seeds tested by Search",
                4_194_304.0D,
                65_536.0D,
                4_294_967_296.0D,
                1.0D
        ));
        this.textColor = addSetting(new ColorSetting("textColor", "Seed HUD text color", 0xFFF2F3F7));
        this.copyKey = addSetting(new KeybindSetting("copyKey", "Key used to copy the seed", InputConstants.KEY_F6));
        this.searchKey = addSetting(new KeybindSetting("searchKey", "Key used to search Nether structure seeds",
                InputConstants.KEY_F8));
        this.requestKey = addSetting(new KeybindSetting("requestKey", "Key used to request /seed from the server",
                InputConstants.KEY_F7));
        this.seedInput = addSetting(new StringSetting(
                "seedInput",
                "Optional candidate seed to verify",
                "",
                32
        ));
    }

    @Override
    protected void onEnable() {
        startWorker();
        status = "Waiting for a world";
        warnUsage();
        lastSeedInput = seedInput.get().trim();
        if (!lastSeedInput.isEmpty()) {
            verifyManualSeed(lastSeedInput);
        }
    }

    @Override
    protected void onDisable() {
        searchRunning = false;
        stopWorker();
        status = "Disabled";
    }

    @Override
    public void onClientTick(ClientTickEvent event) {
        Minecraft minecraft = event.client();
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }

        if (++tickCounter % 20 == 0) {
            collectSamples(minecraft);
        }

        if (seed.isEmpty()) {
            IntegratedServer server = minecraft.getSingleplayerServer();
            if (server != null) {
                try {
                    long integratedSeed = server.overworld().getSeed();
                    applySeed(integratedSeed, "World seed", false, autoVerify.get());
                } catch (Throwable ignored) {
                    status = "Could not read the integrated seed";
                }
            }
        }

        String input = seedInput.get().trim();
        if (!input.equals(lastSeedInput)) {
            lastSeedInput = input;
            if (!input.isEmpty()) {
                verifyManualSeed(input);
            }
        }
    }

    @Override
    public void onKeyInput(KeyInputEvent event) {
        if (!event.isPressed()) {
            return;
        }

        if (event.key() == copyKey.get()) {
            copySeed();
        } else if (event.key() == searchKey.get()) {
            startSearch();
        } else if (event.key() == requestKey.get()) {
            requestSeed();
        }
    }

    @Override
    public void onMouseMove(MouseMoveEvent event) {
        lastMouseX = event.xpos();
        lastMouseY = event.ypos();
    }

    @Override
    public void onMouseInput(MouseInputEvent event) {
        if (!clickToCopy.get() || !event.isPressed() || event.button() != InputConstants.MOUSE_BUTTON_LEFT || seed.isEmpty()) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.getWindow() == null) {
            return;
        }

        double guiX = lastMouseX * minecraft.getWindow().getGuiScaledWidth()
                / Math.max(1, minecraft.getWindow().getScreenWidth());
        double guiY = lastMouseY * minecraft.getWindow().getGuiScaledHeight()
                / Math.max(1, minecraft.getWindow().getScreenHeight());
        if (bounds().contains(guiX, guiY)) {
            copySeed();
            event.cancel();
        }
    }

    @Override
    public void onChatReceive(ChatReceiveEvent event) {
        Matcher matcher = SEED_PATTERN.matcher(event.message().getString());
        if (!matcher.find()) {
            return;
        }

        try {
            long value = Long.parseLong(matcher.group(1));
            applySeed(value, "World seed", false, autoVerify.get());
        } catch (NumberFormatException ignored) {
            status = "Ignored an invalid seed in chat";
        }
    }

    @Override
    public void render(HudRenderEvent event) {
        if (StreamerModeModule.active()) return;
        if (!showHud.get()) {
            return;
        }

        List<String> lines = new ArrayList<>();
        lines.add("Server Seed");
        lines.add(status);
        if (!seed.isEmpty()) {
            lines.add(seedLabel + ": " + seed);
        }
        lines.add("Bedrock: " + samples.size());
        if (searchRunning) {
            double percent = searchTotal <= 0L ? 0.0D : (searched * 100.0D) / searchTotal;
            lines.add(String.format(Locale.ROOT, "Search: %.1f%%", percent));
        }

        int width = 0;
        for (String line : lines) {
            width = Math.max(width, event.font().width(line));
        }
        setSize(width + 4, lines.size() * event.font().lineHeight + 2);

        int y = getY() + 1;
        for (String line : lines) {
            event.graphics().text(event.font(), line, getX() + 2, y, textColor.get());
            y += event.font().lineHeight;
        }
    }

    private void collectSamples(Minecraft minecraft) {
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null) {
            return;
        }

        ResourceKey<Level> dimension = level.dimension();
        boolean overworld = dimension.equals(Level.OVERWORLD);
        boolean nether = dimension.equals(Level.NETHER);
        if (!overworld && !nether) {
            return;
        }

        int radius = sampleRadius.getInt();
        int diameter = radius * 2 + 1;
        int slot = (int) (cursor++ % (diameter * diameter));
        int chunkX = (minecraft.player.getBlockX() >> 4) + (slot % diameter) - radius;
        int chunkZ = (minecraft.player.getBlockZ() >> 4) + (slot / diameter) - radius;

        ChunkAccess access = level.getChunkSource().getChunk(chunkX, chunkZ, ChunkStatus.FULL, false);
        if (!(access instanceof LevelChunk chunk)) {
            return;
        }

        int baseX = chunk.getPos().getMinBlockX();
        int baseZ = chunk.getPos().getMinBlockZ();
        int minY = level.getMinY();
        int maxY = level.getMaxY();

        for (int localZ = 0; localZ < 16; localZ++) {
            for (int localX = 0; localX < 16; localX++) {
                if (overworld) {
                    for (int y = minY + 1; y <= minY + 4; y++) {
                        collectBlock(chunk, baseX + localX, y, baseZ + localZ,
                                (5 - (y - minY)) / 5.0F, false, Dimension.OVERWORLD);
                    }
                } else {
                    for (int y = 1; y <= 4; y++) {
                        collectBlock(chunk, baseX + localX, y, baseZ + localZ,
                                (5 - y) / 5.0F, false, Dimension.NETHER);
                    }
                    for (int y = maxY - 4; y <= maxY - 1; y++) {
                        collectBlock(chunk, baseX + localX, y, baseZ + localZ,
                                (maxY - y) / 5.0F, true, Dimension.NETHER);
                    }
                }
            }
        }
    }

    private void collectBlock(LevelChunk chunk, int x, int y, int z, float probability,
                              boolean roof, Dimension dimension) {
        if (samples.size() >= MAX_SAMPLES) {
            return;
        }

        BlockPos pos = new BlockPos(x, y, z);
        if (chunk.getBlockState(pos).getBlock() != Blocks.BEDROCK) {
            return;
        }
        if (!seenPositions.add(pos.asLong())) {
            return;
        }

        samples.add(new BedrockSample(x, y, z, probability, roof, dimension));
    }

    private void applySeed(long value, String label, boolean structureOnly, boolean verify) {
        seed = Long.toString(value);
        seedLabel = label;
        structureSeed = structureOnly;
        status = verify ? "Verifying seed..." : "Seed loaded";
        if (verify) {
            verifySeed(value, structureOnly);
        }
    }

    private void verifyManualSeed(String input) {
        try {
            long value = Long.parseLong(input);
            applySeed(value, "Candidate seed", false, true);
        } catch (NumberFormatException exception) {
            status = "Invalid candidate seed";
        }
    }

    private void verifySeed(long value, boolean structureOnly) {
        List<BedrockSample> snapshot = List.copyOf(samples);
        if (snapshot.isEmpty()) {
            status = "Waiting for bedrock";
            return;
        }

        submit(() -> {
            boolean matches = true;
            if (!structureOnly) {
                matches = matchesOverworld(value, snapshot);
            }
            if (matches) {
                matches = matchesNether(value & MASK48, snapshot);
            }

            if (matches) {
                status = "Pattern verified";
            } else {
                status = "Pattern mismatch";
            }
        });
    }

    private void startSearch() {
        if (searchRunning || worker == null) {
            return;
        }

        List<BedrockSample> snapshot = samples.stream()
                .filter(sample -> sample.dimension == Dimension.NETHER)
                .limit(MAX_SEARCH_SAMPLES)
                .toList();
        if (snapshot.size() < 12) {
            status = "Need at least 12 Nether bedrock blocks";
            return;
        }

        long limit = Math.max(1L, (long) searchLimit.getDouble());
        searchRunning = true;
        searched = 0L;
        searchTotal = limit;
        status = "Searching structure seeds...";
        warnUsage();

        submit(() -> {
            long found = -1L;
            try {
                for (long candidate = 0L; candidate < limit; candidate++) {
                    if (!searchRunning || Thread.currentThread().isInterrupted()) {
                        return;
                    }
                    if (matchesNether(candidate, snapshot)) {
                        found = candidate;
                        break;
                    }
                    if ((candidate & 0x3FFFL) == 0L) {
                        searched = candidate;
                    }
                }
            } finally {
                searchRunning = false;
            }

            if (found >= 0L) {
                seed = Long.toString(found);
                seedLabel = "Structure seed";
                structureSeed = true;
                status = "Structure seed found";
            } else {
                status = "No seed in the search range";
            }
        });
    }

    private void requestSeed() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientPacketListener connection = minecraft.getConnection();
        if (connection == null) {
            status = "Not connected to a server";
            return;
        }

        connection.sendCommand("seed");
        status = "Requested /seed";
    }

    private void copySeed() {
        if (seed.isEmpty()) {
            status = "No seed available yet";
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        minecraft.keyboardHandler.setClipboard(seed);
        status = "Copied " + (structureSeed ? "structure seed" : "world seed");
    }

    private void warnUsage() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gui == null) {
            return;
        }
        minecraft.gui.hud.getChat().addClientSystemMessage(Component.literal(
                "[EasyClient] Seed cracking can violate server rules. Only use it on servers where it is allowed."
        ));
    }

    private void startWorker() {
        if (worker != null) {
            return;
        }

        ThreadFactory factory = runnable -> {
            Thread thread = new Thread(runnable, "EasyClient-ServerSeed");
            thread.setDaemon(true);
            return thread;
        };
        worker = Executors.newSingleThreadExecutor(factory);
    }

    private void stopWorker() {
        ExecutorService current = worker;
        worker = null;
        if (current != null) {
            current.shutdownNow();
        }
    }

    private void submit(Runnable task) {
        ExecutorService current = worker;
        if (current == null || current.isShutdown()) {
            return;
        }
        current.submit(task);
    }

    private static boolean matchesOverworld(long worldSeed, List<BedrockSample> samples) {
        long[] floor = deriveModern(worldSeed, FLOOR_ID);
        for (BedrockSample sample : samples) {
            if (sample.dimension != Dimension.OVERWORLD) {
                continue;
            }
            if (!probeModern(floor, sample)) {
                return false;
            }
        }
        return true;
    }

    private static boolean matchesNether(long structureSeed, List<BedrockSample> samples) {
        long deriver = nextLong(structureSeed);
        long floor = nextLong((deriver ^ FLOOR_HASH) & MASK48) & MASK48;
        long roof = nextLong((deriver ^ ROOF_HASH) & MASK48) & MASK48;

        for (BedrockSample sample : samples) {
            if (sample.dimension != Dimension.NETHER) {
                continue;
            }
            if (!probeLegacy(sample.roof ? roof : floor, sample)) {
                return false;
            }
        }
        return true;
    }

    private static boolean probeModern(long[] deriver, BedrockSample sample) {
        long hash = hash(sample.x, sample.y, sample.z);
        long lo = deriver[0] ^ hash;
        long hi = deriver[1];
        if ((lo | hi) == 0L) {
            lo = FALLBACK_LO;
            hi = FALLBACK_HI;
        }

        long[] state = {lo, hi};
        long next = xoroshiroNext(state);
        float value = (next >>> 40) * 5.9604645E-8F;
        return sample.roof ? !(value < sample.probability) : value < sample.probability;
    }

    private static boolean probeLegacy(long deriver, BedrockSample sample) {
        long hash = hash(sample.x, sample.y, sample.z);
        long state = jseed(hash ^ deriver);
        state = (state * JAVA_MULTIPLIER + JAVA_ADDEND) & MASK48;
        float value = (int) (state >>> 24) * 5.9604645E-8F;
        return sample.roof ? !(value < sample.probability) : value < sample.probability;
    }

    private static long[] deriveModern(long seed, String id) {
        long scrambled = seed ^ FALLBACK_HI;
        long lo = splitmix64(scrambled);
        long hi = splitmix64(scrambled + FALLBACK_LO);
        if ((lo | hi) == 0L) {
            lo = FALLBACK_LO;
            hi = FALLBACK_HI;
        }

        long[] state = {lo, hi};
        long deriverLo = xoroshiroNext(state);
        long deriverHi = xoroshiroNext(state);

        byte[] digest = md5(id);
        lo = readLong(digest, 0) ^ deriverLo;
        hi = readLong(digest, 8) ^ deriverHi;
        if ((lo | hi) == 0L) {
            lo = FALLBACK_LO;
            hi = FALLBACK_HI;
        }

        state[0] = lo;
        state[1] = hi;
        return new long[]{xoroshiroNext(state), xoroshiroNext(state)};
    }

    private static long nextLong(long seed) {
        long[] state = {jseed(seed)};
        long high = nextBits(state, 32);
        long low = nextBits(state, 32);
        return (high << 32) + (int) low;
    }

    private static long nextBits(long[] state, int bits) {
        state[0] = (state[0] * JAVA_MULTIPLIER + JAVA_ADDEND) & MASK48;
        return state[0] >>> (48 - bits);
    }

    private static long jseed(long seed) {
        return (seed ^ JAVA_MULTIPLIER) & MASK48;
    }

    private static long xoroshiroNext(long[] state) {
        long lo = state[0];
        long hi = state[1];
        long result = Long.rotateLeft(lo + hi, 17) + lo;

        hi ^= lo;
        state[0] = Long.rotateLeft(lo, 49) ^ hi ^ (hi << 21);
        state[1] = Long.rotateLeft(hi, 28);
        return result;
    }

    private static long splitmix64(long value) {
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        return value ^ (value >>> 31);
    }

    private static long hash(int x, int y, int z) {
        long value = (long) (x * 3129871) ^ ((long) z * 116129781L) ^ y;
        long mixed = value * value * 42317861L + value * 11L;
        return mixed >> 16;
    }

    private static byte[] md5(String value) {
        try {
            return MessageDigest.getInstance("MD5").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("MD5 is not available", exception);
        }
    }

    private static long readLong(byte[] bytes, int offset) {
        long value = 0L;
        for (int index = 0; index < 8; index++) {
            value = (value << 8) | (bytes[offset + index] & 0xFFL);
        }
        return value;
    }

    private record BedrockSample(int x, int y, int z, float probability, boolean roof, Dimension dimension) {
    }

    private enum Dimension {
        OVERWORLD,
        NETHER
    }
}
