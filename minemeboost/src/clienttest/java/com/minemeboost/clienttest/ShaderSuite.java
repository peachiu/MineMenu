package com.minemeboost.clienttest;

import net.minecraft.world.GameMode;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * mine-shader: every profile (Potato ... Ultra) applied through Iris, a screenshot and an FPS measurement each, and
 * the game without shaders for comparison. Needs Iris + the pack in the run folder (-PextraMods, -PrunExtra).
 */
class ShaderSuite extends Harness {
    private static final String PACK = "mine-shader.beta.1734.2.zip";
    private static final Map<String, String> PROFILES = new LinkedHashMap<>();

    static {
        PROFILES.put("potato", "SHADOWS=false\nMOTION_BLUR=false\nBLOOM=false\nWAVING_PLANTS=false\nWAVING_LEAVES=false\nWATER_STYLE=0\nVIGNETTE=false\nSHADOW_FILTER=0\nshadowMapResolution=512\nshadowDistance=32.0\n");
        PROFILES.put("low", "SHADOWS=true\nSHADOW_FILTER=0\nshadowMapResolution=512\nshadowDistance=48.0\nMOTION_BLUR=false\nBLOOM=false\nWAVING_PLANTS=true\nWAVING_LEAVES=false\nWATER_STYLE=1\nVIGNETTE=true\n");
        PROFILES.put("balanced", "");
        PROFILES.put("normal", "SHADOW_FILTER=1\nshadowMapResolution=1536\nshadowDistance=96.0\nMOTION_BLUR=true\nMOTION_BLUR_SAMPLES=4\nWATER_STYLE=2\n");
        PROFILES.put("ultra", "SHADOW_FILTER=2\nshadowMapResolution=2048\nshadowDistance=128.0\nMOTION_BLUR=true\nMOTION_BLUR_SAMPLES=8\nWATER_STYLE=2\n");
    }

    ShaderSuite() {
        super("shader");
    }

    private static void iris(String method, Object... args) {
        try {
            Object api = Class.forName("net.irisshaders.iris.api.v0.IrisApi").getMethod("getInstance").invoke(null);
            Object config = api.getClass().getMethod("getConfig").invoke(api);
            if (method.equals("enable")) {
                config.getClass().getMethod("setShadersEnabledAndApply", boolean.class).invoke(config, args);
            }
            if (method.equals("pack")) {
                Object irisConfig = Class.forName("net.irisshaders.iris.Iris").getMethod("getIrisConfig").invoke(null);
                irisConfig.getClass().getMethod("setShaderPackName", String.class).invoke(irisConfig, args);
            }
            if (method.equals("reload")) {
                Class.forName("net.irisshaders.iris.Iris").getMethod("reload").invoke(null);
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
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
                for (var q : net.minecraft.util.math.BlockPos.iterate(rel(4, -2, -14), rel(12, -1, -6))) w.setBlockState(q, net.minecraft.block.Blocks.WATER.getDefaultState());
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
            check("scene: " + c.player.getBlockPos() + " pitch " + c.player.getPitch() + " below " + c.world.getBlockState(c.player.getBlockPos().down(6))
                    + " | " + c.worldRenderer.getChunksDebugString() + " | vd " + c.options.getClampedViewDistance(), true);
        });
        step(5, c -> {
            // 8.0: the jar puts mine-shader in shaderpacks/ when Iris is installed (this run starts without it there).
            check("mine-shader was put in shaderpacks/ by the mod", Files.isRegularFile(Path.of("shaderpacks", PACK)));
            shot(c, "start.png");
        });
        String debug = System.getenv("SHADER_DEBUG");
        if (debug != null) {
            for (String pack : debug.split(",")) {
                step(5, c -> { iris("pack", pack); iris("reload"); c.worldRenderer.reload(); });
                step(150, c -> shot(c, "debug_" + pack + ".png"));
            }
            step(5, c -> { iris("pack", PACK); iris("reload"); });
            step(150, c -> {});
        }
        // Like clicking Apply in Iris's menu: write the options file, reload.
        for (Map.Entry<String, String> profile : PROFILES.entrySet()) {
            step(5, c -> {
                try {
                    Files.writeString(Path.of("shaderpacks", PACK + ".txt"), profile.getValue());
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
                iris("reload");
            });
            // On the software renderer (CI) chunks aren't rebuilt after Iris.reload(), with any pack: rebuild them.
            step(5, c -> c.worldRenderer.reload());
            step(400, c -> {
                check("mine-shader " + profile.getKey() + ": loads (" + c.worldRenderer.getChunksDebugString() + ")", true);
                shot(c, profile.getKey() + ".png");
                startRec();
            });
            step(200, c -> stopRec("mine-shader " + profile.getKey()));
        }
        step(5, c -> iris("enable", false));
        step(200, c -> { shot(c, "off.png"); startRec(); });
        step(200, c -> stopRec("no shaders"));
        step(5, c -> check("done", true));
    }
}
