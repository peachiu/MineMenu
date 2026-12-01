package com.minemeboost.clienttest;

import net.minecraft.block.Blocks;
import net.minecraft.world.GameMode;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipFile;

/**
 * mine-shader: every profile (Potato ... Ultra, read from the pack's own shaders.properties) applied through Iris,
 * a check that Iris really uses the pack, a screenshot and an FPS measurement each, the game without shaders for
 * comparison, and Ultra's effects in their own scenes (sunset sun rays, night sky, rain, water, under water, glow).
 * Needs Iris + Sodium (-PextraMods) and a run folder (-PrunExtra) whose config/iris.properties picks an older
 * mine-shader: the mod has to put the new pack in shaderpacks/ and switch Iris over before the game starts.
 */
class ShaderSuite extends Harness {
    private static final String PACK = packName();

    ShaderSuite() {
        super("shader");
    }

    private static String packName() {
        try (InputStream in = ShaderSuite.class.getResourceAsStream("/assets/minemeboost/shaderpack.txt")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).trim() + ".zip";
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /** profile name -> the options file Iris would write for it ("!X" = false, "X" = true, "X=v"). */
    private static Map<String, String> profiles() {
        Map<String, String> out = new LinkedHashMap<>();
        try (ZipFile zip = new ZipFile(Path.of("shaderpacks", PACK).toFile())) {
            String props = new String(zip.getInputStream(zip.getEntry("shaders/shaders.properties")).readAllBytes(), StandardCharsets.UTF_8);
            for (String line : props.split("\n")) {
                line = line.trim();
                if (!line.startsWith("profile.") || !line.contains("=")) continue;
                String name = line.substring("profile.".length(), line.indexOf('=')).trim().toLowerCase();
                StringBuilder file = new StringBuilder();
                for (String token : line.substring(line.indexOf('=') + 1).trim().split("\\s+")) {
                    if (token.startsWith("!")) file.append(token.substring(1)).append("=false\n");
                    else if (token.contains("=")) file.append(token).append("\n");
                    else file.append(token).append("=true\n");
                }
                out.put(name, file.toString());
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return out;
    }

    private static Object iris(String method, Object... args) {
        try {
            Class<?> irisClass = Class.forName("net.irisshaders.iris.Iris");
            Object api = Class.forName("net.irisshaders.iris.api.v0.IrisApi").getMethod("getInstance").invoke(null);
            switch (method) {
                case "enable" -> {
                    Object config = api.getClass().getMethod("getConfig").invoke(api);
                    config.getClass().getMethod("setShadersEnabledAndApply", boolean.class).invoke(config, args);
                }
                case "pack" -> {
                    Object irisConfig = irisClass.getMethod("getIrisConfig").invoke(null);
                    irisConfig.getClass().getMethod("setShaderPackName", String.class).invoke(irisConfig, args);
                    irisConfig.getClass().getMethod("save").invoke(irisConfig); // reload() reads it back from disk
                }
                case "reload" -> irisClass.getMethod("reload").invoke(null);
                case "inUse" -> { return api.getClass().getMethod("isShaderPackInUse").invoke(api); }
                case "name" -> { return String.valueOf(irisClass.getMethod("getCurrentPackName").invoke(null)); }
                default -> throw new IllegalArgumentException(method);
            }
            return null;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static void writeOptions(String text) {
        try {
            Files.writeString(Path.of("shaderpacks", PACK + ".txt"), text);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void scene(String name, int wait, Runnable server, float dx, float dy, float dz, float yaw, float pitch) {
        // step(w, a) runs a, then waits w ticks: so the wait sits after the move, before the screenshot.
        step(wait, c -> {
            run(server);
            tp(dx, dy, dz, yaw, pitch);
        });
        step(5, c -> shot(c, name + ".png"));
    }

    @Override
    protected void build() {
        // A small garden in the sky (the same every run): grass, trees, flowers, a pond and stone walls that cast shadows.
        step(100, c -> { c.options.getViewDistance().setValue(8); setupArena(c); });
        step(40, c -> {
            run(() -> {
                var w = sw();
                server.getGameRules().get(net.minecraft.world.GameRules.DO_DAYLIGHT_CYCLE).set(false, server);
                server.getGameRules().get(net.minecraft.world.GameRules.DO_WEATHER_CYCLE).set(false, server);
                w.setTimeOfDay(2500); // morning sun: long shadows
                w.setWeather(12000, 0, false, false);
                for (var q : net.minecraft.util.math.BlockPos.iterate(rel(-24, -3, -36), rel(24, -1, 12))) w.setBlockState(q,
                        (q.getY() == base.getY() - 1 ? net.minecraft.block.Blocks.GRASS_BLOCK : net.minecraft.block.Blocks.DIRT).getDefaultState());
                for (var q : net.minecraft.util.math.BlockPos.iterate(rel(-24, 0, -36), rel(24, 20, 12))) w.setBlockState(q, net.minecraft.block.Blocks.AIR.getDefaultState());
                // A pond 4 deep with a sand floor (for the reflections and the caustics under water).
                for (var q : net.minecraft.util.math.BlockPos.iterate(rel(3, -6, -15), rel(13, -1, -5))) w.setBlockState(q, net.minecraft.block.Blocks.SAND.getDefaultState());
                for (var q : net.minecraft.util.math.BlockPos.iterate(rel(4, -5, -14), rel(12, -1, -6))) w.setBlockState(q, net.minecraft.block.Blocks.WATER.getDefaultState());
                for (var q : net.minecraft.util.math.BlockPos.iterate(rel(-10, 0, -16), rel(-4, 4, -16))) w.setBlockState(q, net.minecraft.block.Blocks.STONE_BRICKS.getDefaultState());
                for (var q : net.minecraft.util.math.BlockPos.iterate(rel(-10, 0, -16), rel(-10, 4, -10))) w.setBlockState(q, net.minecraft.block.Blocks.STONE_BRICKS.getDefaultState());
                java.util.Random random = new java.util.Random(7);
                for (int i = 0; i < 260; i++) {
                    var q = rel(random.nextInt(48) - 24, 0, random.nextInt(48) - 36);
                    if (w.getBlockState(q.down()).isOf(net.minecraft.block.Blocks.GRASS_BLOCK) && w.isAir(q)) {
                        w.setBlockState(q, (i % 7 == 0 ? net.minecraft.block.Blocks.POPPY : i % 11 == 0 ? net.minecraft.block.Blocks.DANDELION
                                : net.minecraft.block.Blocks.SHORT_GRASS).getDefaultState());
                    }
                }
                var source = server.getCommandSource().withLevel(4);
                int[][] trees = {{-14, -26}, {-2, -30}, {14, -24}, {18, -4}, {-18, -6}, {2, -20}};
                for (int[] t : trees) {
                    var q = rel(t[0], 0, t[1]);
                    w.setBlockState(q, net.minecraft.block.Blocks.AIR.getDefaultState());
                    server.getCommandManager().executeWithPrefix(source, "place feature minecraft:" + (t[0] % 2 == 0 ? "oak" : "birch") + " " + q.getX() + " " + q.getY() + " " + q.getZ());
                }
                host().changeGameMode(GameMode.SPECTATOR);
            });
            tp(0, 5, 10, 180, 22);
            c.options.hudHidden = true;
        });
        step(300, c -> {
            check("scene: " + c.player.getBlockPos() + " | " + c.worldRenderer.getChunksDebugString(), true);
        });
        step(5, c -> {
            // The mod put the pack in shaderpacks/ and switched Iris from the older mine-shader before the game started.
            check("mine-shader was put in shaderpacks/ by the mod", Files.isRegularFile(Path.of("shaderpacks", PACK)));
            check("Iris was switched to " + PACK + " (it was set to an older mine-shader): " + iris("name"), PACK.equals(iris("name")));
            check("the older mine-shader's options came along", Files.isRegularFile(Path.of("shaderpacks", PACK + ".txt")));
            check("Iris uses the pack", Boolean.TRUE.equals(iris("inUse")));
            check("the older mine-shader zip was removed from shaderpacks/", !Files.exists(Path.of("shaderpacks", "mine-shader.beta.1734.2.zip")));
            shot(c, "start.png");
            try {
                c.setScreen((net.minecraft.client.gui.screen.Screen) Class.forName("net.irisshaders.iris.gui.screen.ShaderPackScreen")
                        .getConstructor(net.minecraft.client.gui.screen.Screen.class).newInstance((Object) null));
            } catch (Exception e) {
                check("Iris's Shader Packs screen opens (" + e + ")", false);
            }
        });
        step(20, c -> {
            var button = net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(c.currentScreen).stream()
                    .filter(b -> b.getMessage().getString().contains("mine-shader")).findFirst();
            check("Iris's Shader Packs screen has the Tune button", button.isPresent());
            shot(c, "iris_screen.png");
            button.ifPresent(b -> ((net.minecraft.client.gui.widget.PressableWidget) b).onPress());
        });
        step(20, c -> {
            check("the Tune button opens the tuner", c.currentScreen instanceof com.minemeboost.ShaderTuneScreen);
            shot(c, "iris_tune.png");
            c.setScreen(null);
        });
        if (System.getenv("SHADER_QUICK") != null) {
            step(5, c -> check("done", true));
            return;
        }
        String debug = System.getenv("SHADER_DEBUG"); // other packs to look at, e.g. debug variants
        if (debug != null) {
            for (String pack : debug.split(",")) {
                step(400, c -> { iris("pack", pack); iris("reload"); c.worldRenderer.reload(); });
                step(5, c -> shot(c, "debug_" + pack + ".png"));
            }
            step(5, c -> { iris("pack", PACK); iris("reload"); });
            if (System.getenv("SHADER_DEBUG_ONLY") != null) {
                step(5, c -> check("done", true));
                return;
            }
        }
        // Like clicking Apply in Iris's menu: write the options file, reload.
        for (Map.Entry<String, String> profile : profiles().entrySet()) {
            step(5, c -> {
                writeOptions(profile.getValue());
                iris("reload");
            });
            // On the software renderer (CI) chunks aren't rebuilt after Iris.reload(), with any pack: rebuild them.
            step(400, c -> c.worldRenderer.reload());
            step(200, c -> {
                check("mine-shader " + profile.getKey() + ": Iris uses it (no compile errors) [" + c.worldRenderer.getChunksDebugString() + "]",
                        Boolean.TRUE.equals(iris("inUse")) && PACK.equals(iris("name")));
                shot(c, profile.getKey() + ".png");
                startRec();
            });
            step(200, c -> stopRec("mine-shader " + profile.getKey()));
        }

        // Ultra's effects, each in a scene that shows it (Ultra is still on from the loop above).
        var w = (java.util.function.Supplier<net.minecraft.server.world.ServerWorld>) this::sw;
        step(5, c -> run(() -> {
            // Torches and ores on the wall, for the glow.
            for (int y = 0; y < 4; y++) {
                sw().setBlockState(rel(-7, y, -16), (y % 2 == 0 ? Blocks.DIAMOND_ORE : Blocks.GOLD_ORE).getDefaultState());
            }
            sw().setBlockState(rel(-6, 2, -15), Blocks.TORCH.getDefaultState());
            sw().setBlockState(rel(-8, 0, -15), Blocks.LANTERN.getDefaultState());
            sw().setBlockState(rel(-5, 0, -15), Blocks.GLOWSTONE.getDefaultState());
        }));
        scene("ultra_sunset", 200, () -> w.get().setTimeOfDay(12300), 22, 3, -18, 90, -6);
        scene("ultra_water", 200, () -> w.get().setTimeOfDay(3000), 8, 3, -1, 180, 32);
        // Low over the water, looking across it at the trees: their reflection should be in the pond.
        scene("ultra_water_low", 150, () -> {}, 8, 0.6f, -4, 180, 10);
        scene("ultra_night_sky", 200, () -> w.get().setTimeOfDay(18000), 0, 3, 0, 20, -55);
        scene("ultra_night_glow", 120, () -> {}, -7, 2, -9, 180, 8);
        scene("ultra_underwater", 160, () -> w.get().setTimeOfDay(4000), 8, -1.6f, -8, 180, 55);
        scene("ultra_rain", 700, () -> w.get().setWeather(0, 12000, true, false), 0, 3, 4, 180, 38);
        scene("ultra_rain_low", 100, () -> {}, 8, 0.8f, 0, 180, 14);
        step(600, c -> {
            check("Ultra scenes: Iris still uses the pack", Boolean.TRUE.equals(iris("inUse")));
            run(() -> w.get().setWeather(12000, 0, false, false));
            tp(0, 5, 10, 180, 22);
        });

        // 8.0: the tuner. On this machine's software renderer even vanilla is ~20 FPS, so a 6 FPS target exercises
        // every path: some profiles pass, some don't, then the next profile's effects are tried one by one.
        int[] limitsBefore = new int[2];
        step(20, c -> c.setScreen(new com.mineboost.tools.BoostToolsScreen(null)));
        step(20, c -> { shot(c, "tools_screen.png"); c.setScreen(new com.minemeboost.ShaderTuneScreen(null)); });
        step(20, c -> {
            shot(c, "tune_screen.png");
            check("Tuner: available (Iris, pack, world)", com.minemeboost.ShaderTuner.unavailable(c) == null);
            c.setScreen(null);
            limitsBefore[0] = c.options.getMaxFps().getValue();
            limitsBefore[1] = c.options.getEnableVsync().getValue() ? 1 : 0;
            com.minemeboost.ShaderTuner.start(c, 6);
            check("Tuner: started", com.minemeboost.ShaderTuner.running());
        });
        for (int i = 0; i < 400; i++) {
            step(40, c -> { if (!com.minemeboost.ShaderTuner.running()) skipWait(); });
        }
        step(40, c -> {
            var r = com.minemeboost.ShaderTuner.lastResult();
            check("Tuner: finished", !com.minemeboost.ShaderTuner.running() && r != null);
            if (r != null) {
                log.add(String.format("TUNE target %d, without shaders %.1f FPS", r.target(), r.baseline()));
                for (var run : r.profiles()) log.add(String.format("TUNE profile %-9s %5.1f FPS 1%% %5.1f %s", run.label(), run.avg(), run.low(), run.pass() ? "pass" : "fail"));
                for (var run : r.features()) log.add(String.format("TUNE effect  %-22s %5.1f FPS 1%% %5.1f %s", run.label(), run.avg(), run.low(), run.pass() ? "kept" : "left off"));
                log.add(String.format("TUNE result %s + %s: %.1f FPS (1%% low %.1f)", r.base(), r.added(), r.finalAvg(), r.finalLow()));
                check("Tuner: measured the game without shaders and all 5 profiles", r.baseline() > 0 && r.profiles().size() == 5);
                check("Tuner: picked the best passing profile", r.profiles().stream().filter(x -> x.pass()).reduce((a, b) -> b).map(x -> x.label().equals(r.base())).orElse(true));
                try {
                    String opts = Files.readString(Path.of("shaderpacks", PACK + ".txt"));
                    // Iris rewrites the file without the values that equal the defaults (Balanced): check a setting
                    // that differs from Balanced in the chosen profile.
                    var chosen = com.minemeboost.ShaderTuner.readProfilesFor(Path.of("shaderpacks", PACK), r.base());
                    var balanced = com.minemeboost.ShaderTuner.readProfilesFor(Path.of("shaderpacks", PACK), "BALANCED");
                    String probe = chosen.entrySet().stream().filter(e -> !e.getValue().equals(balanced.get(e.getKey())))
                            .map(e -> e.getKey() + "=" + e.getValue()).findFirst().orElse("");
                    check("Tuner: saved its settings as mine-shader's options (" + probe + ")", probe.isEmpty() || opts.contains(probe));
                } catch (Exception e) {
                    check("Tuner: options file readable (" + e + ")", false);
                }
                check("Tuner: wrote config/minemeboost/shader-tune.md", Files.isRegularFile(Path.of("config", "minemeboost", "shader-tune.md")));
            }
            check("Tuner: Iris uses the pack afterwards", Boolean.TRUE.equals(iris("inUse")));
            check("Tuner: shows its results", c.currentScreen instanceof com.minemeboost.ShaderTuneScreen);
            shot(c, "tune_result.png");
            check("Tuner: Max FPS and VSync put back", c.options.getMaxFps().getValue() == limitsBefore[0]
                    && (c.options.getEnableVsync().getValue() ? 1 : 0) == limitsBefore[1]);
        });
        step(200, c -> c.setScreen(null));
        step(5, c -> shot(c, "tuned.png"));

        step(5, c -> iris("enable", false));
        step(200, c -> { shot(c, "off.png"); startRec(); });
        step(200, c -> stopRec("no shaders"));
        step(5, c -> check("done", true));
    }
}
