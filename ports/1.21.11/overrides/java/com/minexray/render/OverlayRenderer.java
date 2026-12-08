package com.minexray.render;

import com.minexray.MineXrayClient;
import com.minexray.XrayConfig;
import com.minexray.XrayMode;
import com.minexray.mode.LavaWarning;
import com.minexray.scan.VeinMerger;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

import java.util.ArrayList;
import java.util.List;

/**
 * Tracers to the nearest veins, Entity ESP, the scanner's "Show" highlights and the Lava Warning box.
 * Minecraft 1.21.11 version: vanilla gizmos that ignore occlusion, sent every client tick.
 */
public final class OverlayRenderer {
    private static final int MAX_ENTITIES = 300;
    private record Highlight(BlockPos pos, int color, long until) {
    }

    private static final List<Highlight> highlights = new ArrayList<>();
    /** For tests. */
    public static int drawnEntities;

    private OverlayRenderer() {
    }

    public static void highlight(BlockPos pos, int color, long millis) {
        highlights.removeIf(h -> h.pos().equals(pos));
        highlights.add(new Highlight(pos, color, System.currentTimeMillis() + millis));
    }

    public static int highlights() {
        return highlights.size();
    }

    public static void reset() {
        highlights.clear();
        drawnEntities = 0;
    }

    /** Every client tick (MineXrayClient). */
    public static void render(MinecraftClient client) {
        XrayConfig config = XrayConfig.get();
        boolean esp = MineXrayClient.active(XrayMode.ORE_ESP) || MineXrayClient.active(XrayMode.BLOCK_ESP);
        boolean entities = MineXrayClient.active(XrayMode.ENTITY_ESP);
        boolean lava = MineXrayClient.active(XrayMode.LAVA_WARNING) && LavaWarning.showing() && LavaWarning.lavaAt() != null;
        long now = System.currentTimeMillis();
        highlights.removeIf(h -> h.until() < now);
        if (!esp && !entities && !lava && highlights.isEmpty()) {
            drawnEntities = 0;
            return;
        }
        if (!com.minemenu.esp.LineRenderer.canDraw(client)) {
            return;
        }
        Camera camera = client.gameRenderer.getCamera();
        Vec3d cam = camera.getCameraPos();
        float width = Math.max(1f, config.lineWidth);
        Vec3d start = cam.add(Vec3d.fromPolar(camera.getPitch(), camera.getYaw()).multiply(0.6));
        if (esp && config.tracers) {
            List<VeinMerger.Vein> veins = VeinMerger.veins();
            int count = Math.min(veins.size(), MineXrayClient.tracerCount());
            for (int i = 0; i < count; i++) {
                VeinMerger.Vein vein = veins.get(i);
                line(start, new Vec3d(vein.cx(), vein.cy(), vein.cz()), vein.color(), 200, width);
            }
        }
        if (entities) {
            drawEntities(client, cam, config, width);
        } else {
            drawnEntities = 0;
        }
        for (Highlight h : highlights) {
            float pulse = 0.6f + 0.4f * (float) Math.sin(now / 150.0);
            int alpha = (int) (255 * pulse);
            box(new Box(h.pos()).expand(0.05), h.color(), alpha, width);
            line(start, Vec3d.ofCenter(h.pos()), h.color(), alpha, width);
        }
        if (lava) {
            box(new Box(LavaWarning.lavaAt()).expand(0.02), 0xFF3000, 255, width);
        }
    }

    private static void drawEntities(MinecraftClient client, Vec3d cam, XrayConfig config, float width) {
        if (client.world == null) {
            return;
        }
        double r2 = Math.pow(MineXrayClient.radius(config.entityRadius), 2);
        boolean filled = "BOX".equals(config.entityStyle);
        int drawn = 0;
        for (Entity entity : client.world.getEntities()) {
            if (drawn >= MAX_ENTITIES) {
                break;
            }
            if (entity == client.player || entity == client.getCameraEntity() || entity.squaredDistanceTo(cam) > r2) {
                continue;
            }
            int color = color(entity, config);
            if (color < 0) {
                continue;
            }
            Box box = entity.getBoundingBox();
            if (filled) {
                GizmoDrawing.box(box, DrawStyle.filledAndStroked(0xE6000000 | color, width, 0x40000000 | color)).ignoreOcclusion();
            } else {
                box(box, color, 230, width);
            }
            drawn++;
        }
        drawnEntities = drawn;
    }

    /** Hostile red, passive green, players blue, items yellow; -1 = not shown. */
    static int color(Entity entity, XrayConfig config) {
        if (!config.entityOnly.isEmpty() && !config.entityOnly.contains(Registries.ENTITY_TYPE.getId(entity.getType()).toString())) {
            return -1;
        }
        if (entity instanceof PlayerEntity) {
            return config.entityPlayers ? 0x4080FF : -1;
        }
        if (entity instanceof ItemEntity) {
            return config.entityItems ? 0xFFE040 : -1;
        }
        if (entity instanceof Monster) {
            return config.entityHostile ? 0xFF3030 : -1;
        }
        if (entity instanceof LivingEntity) {
            return config.entityPassive ? 0x40FF40 : -1;
        }
        return -1;
    }

    private static void line(Vec3d a, Vec3d b, int color, int alpha, float width) {
        GizmoDrawing.line(a, b, alpha << 24 | (color & 0xFFFFFF), width).ignoreOcclusion();
    }

    private static void box(Box b, int color, int alpha, float width) {
        GizmoDrawing.box(b, DrawStyle.stroked(alpha << 24 | (color & 0xFFFFFF), width)).ignoreOcclusion();
    }
}
