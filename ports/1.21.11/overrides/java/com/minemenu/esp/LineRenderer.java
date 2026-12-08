package com.minemenu.esp;

import com.minemenu.core.Guard;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws coloured line boxes in the world, visible through walls: chest/ore boxes, slime chunks, light levels, the
 * build selection and paste preview.
 *
 * <p>Minecraft 1.21.11 version: the boxes are vanilla gizmos ({@link GizmoDrawing}) that ignore occlusion, so
 * Minecraft draws them on top of the world itself (no custom shaders or GL state, works with Sodium and Iris).
 * They're sent once per client tick: vanilla keeps drawing them every frame until the next tick.
 */
public final class LineRenderer {
    /** Something that adds boxes every tick. */
    public interface Provider {
        void draw(Sink sink, Vec3d camera);
    }

    /** Where providers put their boxes and lines. Colours are 0xRRGGBB. */
    public static final class Sink {
        private static final int ALPHA = 0xE6000000;
        private static final float WIDTH = 2.0f;

        public void box(double x1, double y1, double z1, double x2, double y2, double z2, int color) {
            GizmoDrawing.box(new Box(x1, y1, z1, x2, y2, z2), DrawStyle.stroked(ALPHA | (color & 0xFFFFFF), WIDTH)).ignoreOcclusion();
        }

        /** A block-sized box, a hair bigger than the block. */
        public void block(int x, int y, int z, int color) {
            box(x - 0.002, y - 0.002, z - 0.002, x + 1.002, y + 1.002, z + 1.002, color);
        }

        public void line(double x1, double y1, double z1, double x2, double y2, double z2, int color) {
            GizmoDrawing.line(new Vec3d(x1, y1, z1), new Vec3d(x2, y2, z2), ALPHA | (color & 0xFFFFFF), WIDTH).ignoreOcclusion();
        }
    }

    private static final List<Provider> providers = new ArrayList<>();
    private static final Sink sink = new Sink();

    private LineRenderer() {
    }

    public static void register(Provider provider) {
        providers.add(provider);
    }

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> Guard.run("line renderer", () -> tick(client)));
    }

    /** True when vanilla will collect this tick's gizmos (not while the game is paused: they'd pile up). */
    public static boolean canDraw(MinecraftClient client) {
        return client.world != null && client.world.getTickManager().shouldTick();
    }

    private static void tick(MinecraftClient client) {
        if (providers.isEmpty() || !canDraw(client)) {
            return;
        }
        Vec3d camera = client.gameRenderer.getCamera().getCameraPos();
        for (Provider provider : providers) {
            provider.draw(sink, camera);
        }
    }
}
