package com.minemeboost;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.zip.ZipFile;

/**
 * 8.0: "Tune mine-shader for this PC". Measures the game without shaders, then every profile (Potato ... Ultra) in
 * the player's own world, picks the best profile that keeps the FPS target, then tries the next profile's effects one
 * by one (cheap ones first) and keeps those that still fit. The result is saved as mine-shader's options (a "Custom"
 * profile) and as a report in config/minemeboost/shader-tune.md.
 *
 * <p>Realistic: standing still is lighter than playing (mobs, moving, new chunks), so a setting only passes with 15%
 * headroom over the target, and its 1% low must stay above 60% of the target. The automatic target comes from the
 * FPS without shaders (about 45% of it, between 30 and 60, never above the screen's refresh rate).
 */
public final class ShaderTuner {
    public static final int[] TARGETS = {0, 30, 45, 60, 90, 120}; // 0 = automatic
    private static final String[] PROFILES = {"POTATO", "LOW", "BALANCED", "NORMAL", "ULTRA"};
    /** Effects tried one by one when tuning, cheap ones first. Options in one group are switched together. */
    private static final String[][] GROUPS = {
            {"STAR_TWINKLE"}, {"TORCH_FLICKER"}, {"VIGNETTE"}, {"UNDERWATER_WAVES"}, {"WAVING_PLANTS"}, {"WAVING_LEAVES"},
            {"WAVING_EXTRAS"}, {"GLOWING_ORES"}, {"SHOOTING_STARS"}, {"AURORA"}, {"CAUSTICS"}, {"BLOOM"}, {"CLOUD_STYLE"},
            {"WATER_STYLE"}, {"SHARPEN"}, {"LENS_FLARE"}, {"RAIN_PUDDLES"}, {"SHADOWS", "SHADOW_FILTER", "shadowMapResolution", "shadowDistance"},
            {"GOD_RAYS", "GOD_RAYS_SAMPLES"}, {"WATER_REFLECTIONS", "SSR_STEPS"}, {"MOTION_BLUR", "MOTION_BLUR_SAMPLES"},
            {"DEPTH_OF_FIELD"}, {"CHROMATIC_ABERRATION"}};
    private static final double HEADROOM = 1.15;
    private static final double LOW_SHARE = 0.6;
    private static final long SETTLE = 1_500_000_000L;
    private static final long MEASURE_PROFILE = 4_000_000_000L;
    private static final long MEASURE_FEATURE = 3_000_000_000L;
    private static final long TERRAIN_MAX = 20_000_000_000L;

    /** One measured configuration. */
    public record Run(String label, double avg, double low, boolean pass) {
    }

    /** What the tuner ended with. */
    public record Result(int target, double baseline, List<Run> profiles, List<Run> features, String base, List<String> added,
                         double finalAvg, double finalLow, boolean potatoTooSlow) {
    }

    private enum Phase { APPLY, TERRAIN, SETTLE, MEASURE }

    private static boolean installed;
    private static boolean running;
    private static String pack;
    private static Map<String, Map<String, String>> profileOptions;
    private static String savedOptions;
    private static boolean savedEnabled;
    private static String savedPack;
    private static int savedMaxFps;
    private static boolean savedVsync;
    private static int savedIdleFps;
    private static boolean savedBattery;

    private static int chosenTarget;
    private static int target;
    private static double baseline;
    private static final List<Run> profileRuns = new ArrayList<>();
    private static final List<Run> featureRuns = new ArrayList<>();
    private static int stage; // 0 = no shaders, 1..5 = profiles, 6+ = features, then final check
    private static List<String[]> featureQueue;
    private static int featureIndex;
    private static Map<String, String> current;
    private static Map<String, String> candidate;
    private static String baseProfile;
    private static List<String> added;
    private static boolean finalCheck;
    private static Phase phase;
    private static long phaseStart;
    private static final long[] frames = new long[60_000];
    private static int frameCount;
    private static long lastFrame;
    private static String status = "";
    private static Result lastResult;

    private ShaderTuner() {
    }

    public static boolean running() {
        return running;
    }

    public static Result lastResult() {
        return lastResult;
    }

    public static String packName() {
        try (InputStream in = ShaderTuner.class.getResourceAsStream("/assets/minemeboost/shaderpack.txt")) {
            return in == null ? "" : new String(in.readAllBytes(), StandardCharsets.UTF_8).trim() + ".zip";
        } catch (Exception e) {
            return "";
        }
    }

    /** Why the tuner can't run right now, or null when it can. */
    public static Text unavailable(MinecraftClient client) {
        if (!FabricLoader.getInstance().isModLoaded("iris")) return Text.translatable("minemeboost.shader_tune.no_iris");
        if (!Files.isRegularFile(shaderpacks().resolve(packName()))) return Text.translatable("minemeboost.shader_tune.no_pack", packName());
        if (client.world == null) return Text.translatable("minemeboost.shader_tune.no_world");
        return null;
    }

    private static Path shaderpacks() {
        return FabricLoader.getInstance().getGameDir().resolve("shaderpacks");
    }

    /** At startup: the tuner's button in Iris's Shader Packs screen (where people look for shader settings). */
    public static void init() {
        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!screen.getClass().getName().equals("net.irisshaders.iris.gui.screen.ShaderPackScreen")) return;
            Text why = unavailable(client);
            int w = Math.min(170, width / 2 - client.textRenderer.getWidth(screen.getTitle()) / 2 - 12);
            if (w < 90) return;
            var button = net.minecraft.client.gui.widget.ButtonWidget.builder(Text.translatable("minemeboost.shader_tune.button").formatted(Formatting.LIGHT_PURPLE),
                    b -> client.setScreen(new ShaderTuneScreen(screen))).dimensions(4, 4, w, 20)
                    .tooltip(net.minecraft.client.gui.tooltip.Tooltip.of(why != null ? why : Text.translatable("minemeboost.shader_tune.start_tip"))).build();
            net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(screen).add(button);
        });
    }

    private static void install() {
        if (installed) return;
        installed = true;
        WorldRenderEvents.END.register(context -> onFrame());
        // Iris is reloaded at the start of the next client tick, outside world rendering: on Minecraft 1.21.11 the
        // world-render END event comes before Iris finishes its frame, and reloading there crashed the game.
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.START_CLIENT_TICK.register(ShaderTuner::reloadIfPending);
        HudRenderCallback.EVENT.register((context, tick) -> drawStatus(context));
    }

    private static volatile boolean reloadPending;

    /** Apply the changed Iris settings (pack, on/off, options file) at the start of the next client tick. */
    private static void requestReload() {
        reloadPending = true;
    }

    private static void reloadIfPending(MinecraftClient client) {
        if (!reloadPending) return;
        reloadPending = false;
        try {
            Iris.reload(client);
            client.worldRenderer.reload();
        } catch (Exception e) {
            client.inGameHud.getChatHud().addMessage(Text.translatable("minemeboost.shader_tune.failed", e.toString()).formatted(Formatting.RED));
            if (running) cancel(client);
        }
    }

    /** targetFps: one of {@link #TARGETS}; 0 = automatic. */
    public static void start(MinecraftClient client, int targetFps) {
        if (running || unavailable(client) != null) return;
        install();
        try {
            pack = packName();
            profileOptions = readProfiles(shaderpacks().resolve(pack));
            Path options = shaderpacks().resolve(pack + ".txt");
            savedOptions = Files.isRegularFile(options) ? Files.readString(options) : null;
            savedEnabled = Iris.enabled();
            savedPack = Iris.pack();
        } catch (Exception e) {
            client.inGameHud.getChatHud().addMessage(Text.translatable("minemeboost.shader_tune.failed", e.toString()).formatted(Formatting.RED));
            return;
        }
        // Nothing may cap the FPS while measuring.
        savedMaxFps = client.options.getMaxFps().getValue();
        savedVsync = client.options.getEnableVsync().getValue();
        client.options.getMaxFps().setValue(260);
        client.options.getEnableVsync().setValue(false);
        com.mineboost.BoostConfig boost = com.mineboost.BoostConfig.get();
        savedIdleFps = boost.idleFps;
        savedBattery = boost.batterySaver;
        boost.idleFps = 0;
        boost.batterySaver = false;

        chosenTarget = targetFps;
        target = targetFps;
        profileRuns.clear();
        featureRuns.clear();
        stage = 0;
        finalCheck = false;
        featureQueue = null;
        added = new ArrayList<>();
        running = true;
        enter(Phase.APPLY);
        client.setScreen(null);
    }

    public static void cancel(MinecraftClient client) {
        if (!running) return;
        running = false;
        try {
            Path options = shaderpacks().resolve(pack + ".txt");
            if (savedOptions == null) Files.deleteIfExists(options);
            else Files.writeString(options, savedOptions);
            if (savedPack != null) Iris.setPack(savedPack);
            Iris.setEnabled(savedEnabled);
            requestReload();
        } catch (Exception ignored) {
            // Best effort: the options file is back either way.
        }
        restoreLimits(client);
        status = "";
    }

    private static void restoreLimits(MinecraftClient client) {
        client.options.getMaxFps().setValue(savedMaxFps);
        client.options.getEnableVsync().setValue(savedVsync);
        client.options.write();
        com.mineboost.BoostConfig boost = com.mineboost.BoostConfig.get();
        boost.idleFps = savedIdleFps;
        boost.batterySaver = savedBattery;
    }

    private static void enter(Phase next) {
        phase = next;
        phaseStart = System.nanoTime();
        frameCount = 0;
        lastFrame = 0;
    }

    private static void onFrame() {
        if (!running) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null) {
            cancel(client);
            return;
        }
        long now = System.nanoTime();
        if (client.currentScreen != null) {
            // Paused (menu open): measure this step again once the menu is closed.
            if (phase == Phase.SETTLE || phase == Phase.MEASURE) enter(Phase.SETTLE);
            lastFrame = 0;
            return;
        }
        if (phase == Phase.MEASURE && lastFrame != 0 && frameCount < frames.length) frames[frameCount++] = now - lastFrame;
        lastFrame = now;
        try {
            switch (phase) {
                case APPLY -> {
                    applyStep(client);
                    enter(Phase.TERRAIN);
                }
                case TERRAIN -> {
                    long waited = now - phaseStart;
                    if ((waited > 1_000_000_000L && client.worldRenderer.isTerrainRenderComplete()) || waited > TERRAIN_MAX) enter(Phase.SETTLE);
                }
                case SETTLE -> {
                    if (now - phaseStart > SETTLE) enter(Phase.MEASURE);
                }
                case MEASURE -> {
                    long length = stage <= PROFILES.length ? MEASURE_PROFILE : MEASURE_FEATURE;
                    if (now - phaseStart > length) {
                        double[] s = stats();
                        record(client, s[0], s[1]);
                        if (running) enter(Phase.APPLY);
                    }
                }
            }
        } catch (Exception e) {
            client.inGameHud.getChatHud().addMessage(Text.translatable("minemeboost.shader_tune.failed", e.toString()).formatted(Formatting.RED));
            cancel(client);
        }
    }

    private static boolean passes(double avg, double low) {
        return avg >= target * HEADROOM && low >= target * LOW_SHARE;
    }

    private static void applyStep(MinecraftClient client) throws Exception {
        if (stage == 0) {
            status = "minemeboost.shader_tune.step.off";
            Iris.setEnabled(false);
        } else if (stage <= PROFILES.length) {
            status = "minemeboost.shader_tune.step.profile";
            writeOptions(profileOptions.get(PROFILES[stage - 1]));
            Iris.setPack(pack);
            Iris.setEnabled(true);
        } else {
            status = finalCheck ? "minemeboost.shader_tune.step.final" : "minemeboost.shader_tune.step.feature";
            writeOptions(finalCheck ? current : candidate);
        }
        requestReload();
    }

    private static void record(MinecraftClient client, double avg, double low) throws Exception {
        if (stage == 0) {
            baseline = avg;
            if (chosenTarget == 0) {
                int auto = (int) Math.floor(avg * 0.45 / 5.0) * 5;
                int refresh = client.getWindow().getRefreshRate();
                auto = Math.max(30, Math.min(60, auto));
                if (refresh >= 30) auto = Math.min(auto, refresh);
                target = auto;
            }
            stage++;
            return;
        }
        if (stage <= PROFILES.length) {
            profileRuns.add(new Run(PROFILES[stage - 1], avg, low, passes(avg, low)));
            stage++;
            if (stage <= PROFILES.length) return;
            // All profiles measured: the best one that passes, then the next one's effects one by one.
            int best = -1;
            for (int i = 0; i < profileRuns.size(); i++) if (profileRuns.get(i).pass()) best = i;
            int base = Math.max(best, 0);
            baseProfile = PROFILES[base];
            current = new LinkedHashMap<>(profileOptions.get(baseProfile));
            featureQueue = new ArrayList<>();
            if (best >= 0 && best < PROFILES.length - 1) {
                Map<String, String> next = profileOptions.get(PROFILES[best + 1]);
                for (String[] group : GROUPS) {
                    boolean differs = false;
                    for (String key : group) {
                        if (next.containsKey(key) && !next.get(key).equals(current.get(key))) differs = true;
                    }
                    if (differs) featureQueue.add(group);
                }
            }
            featureIndex = 0;
            nextFeatureOrFinish(client);
            return;
        }
        if (finalCheck) {
            finish(client, avg, low);
            return;
        }
        String label = changedKey(featureQueue.get(featureIndex));
        boolean ok = passes(avg, low);
        featureRuns.add(new Run(label, avg, low, ok));
        if (ok) {
            current = candidate;
            added.add(label);
        }
        featureIndex++;
        nextFeatureOrFinish(client);
    }

    /** The first option of a group that the candidate changes: "GOD_RAYS" when sun rays get switched on,
     *  "GOD_RAYS_SAMPLES" when they were on already and only get better. */
    private static String changedKey(String[] group) {
        for (String key : group) {
            if (candidate.containsKey(key) && !candidate.get(key).equals(current.get(key))) return key;
        }
        return group[0];
    }

    private static void nextFeatureOrFinish(MinecraftClient client) {
        stage = PROFILES.length + 1 + featureIndex;
        if (featureQueue != null && featureIndex < featureQueue.size()) {
            String[] group = featureQueue.get(featureIndex);
            Map<String, String> next = profileOptions.get(PROFILES[Arrays.asList(PROFILES).indexOf(baseProfile) + 1]);
            candidate = new LinkedHashMap<>(current);
            for (String key : group) {
                if (next.containsKey(key)) candidate.put(key, next.get(key));
            }
            return;
        }
        finalCheck = true;
    }

    private static void finish(MinecraftClient client, double avg, double low) throws Exception {
        boolean potatoTooSlow = profileRuns.stream().noneMatch(Run::pass);
        // The final check is noisy too: if it ends clearly under the target (not just under the headroom), fall back.
        if (!added.isEmpty() && avg < target) {
            current = new LinkedHashMap<>(profileOptions.get(baseProfile));
            added.clear();
            writeOptions(current);
            requestReload();
            Run base = profileRuns.get(Arrays.asList(PROFILES).indexOf(baseProfile));
            avg = base.avg();
            low = base.low();
        }
        running = false;
        restoreLimits(client);
        status = "";
        lastResult = new Result(target, baseline, List.copyOf(profileRuns), List.copyOf(featureRuns), baseProfile, List.copyOf(added), avg, low, potatoTooSlow);
        writeReport(lastResult);
        client.setScreen(new ShaderTuneScreen(null));
    }

    private static void writeOptions(Map<String, String> options) throws Exception {
        StringBuilder text = new StringBuilder();
        options.forEach((k, v) -> text.append(k).append('=').append(v).append('\n'));
        Files.writeString(shaderpacks().resolve(pack + ".txt"), text.toString());
    }

    private static double[] stats() {
        if (frameCount < 5) return new double[]{0, 0};
        long[] sorted = Arrays.copyOf(frames, frameCount);
        long total = 0;
        for (long t : sorted) total += t;
        Arrays.sort(sorted);
        int slow = Math.max(1, frameCount / 100);
        long slowTotal = 0;
        for (int i = frameCount - slow; i < frameCount; i++) slowTotal += sorted[i];
        return new double[]{frameCount * 1e9 / total, slow * 1e9 / slowTotal};
    }

    /** One profile's options (for tests). */
    public static Map<String, String> readProfilesFor(Path zipPath, String profile) throws Exception {
        return readProfiles(zipPath).get(profile);
    }

    /** profile name -> options ("!X" = false, "X" = true, "X=v"), from the pack's shaders.properties. */
    static Map<String, Map<String, String>> readProfiles(Path zipPath) throws Exception {
        Map<String, Map<String, String>> out = new LinkedHashMap<>();
        try (ZipFile zip = new ZipFile(zipPath.toFile())) {
            String props = new String(zip.getInputStream(zip.getEntry("shaders/shaders.properties")).readAllBytes(), StandardCharsets.UTF_8);
            for (String line : props.split("\n")) {
                line = line.trim();
                if (!line.startsWith("profile.") || !line.contains("=")) continue;
                String name = line.substring("profile.".length(), line.indexOf('=')).trim();
                Map<String, String> opts = new LinkedHashMap<>();
                for (String token : line.substring(line.indexOf('=') + 1).trim().split("\\s+")) {
                    if (token.startsWith("!")) opts.put(token.substring(1), "false");
                    else if (token.contains("=")) opts.put(token.substring(0, token.indexOf('=')), token.substring(token.indexOf('=') + 1));
                    else opts.put(token, "true");
                }
                out.put(name, opts);
            }
        }
        for (String p : PROFILES) {
            if (!out.containsKey(p)) throw new IllegalStateException("profile " + p + " missing in " + zipPath.getFileName());
        }
        return out;
    }

    private static void writeReport(Result r) {
        StringBuilder md = new StringBuilder("# mine-shader tuned for this PC\n\n");
        md.append(String.format("Target: **%d FPS** (%s). Without shaders: %.0f FPS.%n%n", r.target(), chosenTarget == 0 ? "automatic" : "chosen", r.baseline()));
        md.append("A setting passes with 15% headroom over the target and a 1% low above 60% of it (standing still is lighter than playing).\n\n");
        md.append("| Profile | Avg FPS | 1% low | Passes |\n|---|---|---|---|\n");
        for (Run run : r.profiles()) md.append(String.format("| %s | %.1f | %.1f | %s |%n", run.label(), run.avg(), run.low(), run.pass() ? "yes" : "no"));
        if (!r.features().isEmpty()) {
            md.append("\nEffects of the next profile, tried one by one on top of ").append(r.base()).append(":\n\n| Effect | Avg FPS | 1% low | Kept |\n|---|---|---|---|\n");
            for (Run run : r.features()) md.append(String.format("| %s | %.1f | %.1f | %s |%n", run.label(), run.avg(), run.low(), run.pass() ? "yes" : "no"));
        }
        md.append(String.format("%nResult: **%s%s**, %.0f FPS (1%% low %.0f).%n", r.base(), r.added().isEmpty() ? "" : " + " + String.join(", ", r.added()), r.finalAvg(), r.finalLow()));
        if (r.potatoTooSlow()) md.append("\nEven Potato stays under the target: shaders cost too much on this PC. Play without shaders, or with Potato.\n");
        try {
            Path dir = FabricLoader.getInstance().getConfigDir().resolve("minemeboost");
            Files.createDirectories(dir);
            Files.writeString(dir.resolve("shader-tune.md"), md.toString());
        } catch (Exception ignored) {
            // The result screen shows it anyway.
        }
    }

    private static void drawStatus(DrawContext context) {
        if (!running) return;
        MinecraftClient client = MinecraftClient.getInstance();
        String what;
        if (stage == 0) what = Text.translatable("minemeboost.shader_tune.step.off").getString();
        else if (stage <= PROFILES.length) what = Text.translatable("minemeboost.shader_tune.step.profile", PROFILES[stage - 1]).getString();
        else if (finalCheck) what = Text.translatable("minemeboost.shader_tune.step.final").getString();
        else what = Text.translatable("minemeboost.shader_tune.step.feature", optionName(changedKey(featureQueue.get(featureIndex))).getString()).getString();
        int x = context.getScaledWindowWidth() / 2;
        context.drawCenteredTextWithShadow(client.textRenderer, Text.translatable("minemeboost.shader_tune.hud", what).formatted(Formatting.LIGHT_PURPLE), x, 40, 0xFFFFFF);
        String targetText = target > 0 ? Text.translatable("minemeboost.shader_tune.hud_target", target).getString() : Text.translatable("minemeboost.shader_tune.hud_auto").getString();
        context.drawCenteredTextWithShadow(client.textRenderer, Text.literal(client.getCurrentFps() + " FPS · " + targetText).formatted(Formatting.GRAY), x, 52, 0xFFFFFF);
        context.drawCenteredTextWithShadow(client.textRenderer, Text.translatable("minemeboost.shader_tune.hud_hint").formatted(Formatting.DARK_GRAY), x, 64, 0xFFFFFF);
    }

    public static Text optionName(String key) {
        return Text.translatableWithFallback("minemeboost.shader_tune.opt." + key, key);
    }

    /** Iris, through reflection (it's optional). */
    static final class Iris {
        private static Object config() throws Exception {
            return Class.forName("net.irisshaders.iris.Iris").getMethod("getIrisConfig").invoke(null);
        }

        static boolean enabled() throws Exception {
            Object c = config();
            return (Boolean) c.getClass().getMethod("areShadersEnabled").invoke(c);
        }

        static String pack() throws Exception {
            Object c = config();
            Object name = c.getClass().getMethod("getShaderPackName").invoke(c);
            return name instanceof Optional<?> o ? (String) o.orElse(null) : (String) name;
        }

        static void setEnabled(boolean on) throws Exception {
            Object c = config();
            c.getClass().getMethod("setShadersEnabled", boolean.class).invoke(c, on);
            c.getClass().getMethod("save").invoke(c);
        }

        static void setPack(String name) throws Exception {
            Object c = config();
            c.getClass().getMethod("setShaderPackName", String.class).invoke(c, name);
            c.getClass().getMethod("save").invoke(c);
        }

        static void reload(MinecraftClient client) throws Exception {
            Class.forName("net.irisshaders.iris.Iris").getMethod("reload").invoke(null);
        }
    }
}
