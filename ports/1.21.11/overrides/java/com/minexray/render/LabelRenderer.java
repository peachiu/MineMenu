package com.minexray.render;

import com.minexray.MineXrayClient;
import com.minexray.XrayActions;
import com.minexray.XrayConfig;
import com.minexray.XrayHost;
import com.minexray.XrayMode;
import com.minexray.scan.VeinMerger;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;
import net.minecraft.world.debug.gizmo.TextGizmo;

import java.util.List;

/**
 * Vein labels ("Diamond Ore ×6 · 14m"). Minecraft 1.21.11 version: vanilla text gizmos that ignore occlusion,
 * sent every client tick, scaled with the distance so they stay readable.
 */
public final class LabelRenderer {
    private static final int MAX_LABELS = 24;
    /** For tests: labels sent last tick. */
    public static int drawn;

    private LabelRenderer() {
    }

    /** Every client tick (MineXrayClient). */
    public static void tick(MinecraftClient client) {
        boolean esp = MineXrayClient.active(XrayMode.ORE_ESP) || MineXrayClient.active(XrayMode.BLOCK_ESP);
        if (!esp || !XrayConfig.get().labels || client.options.hudHidden || !com.minemenu.esp.LineRenderer.canDraw(client)) {
            drawn = 0;
            return;
        }
        Vec3d camera = client.gameRenderer.getCamera().getCameraPos();
        List<VeinMerger.Vein> veins = VeinMerger.veins();
        int count = 0;
        for (int i = 0; i < veins.size() && count < MAX_LABELS; i++) {
            VeinMerger.Vein vein = veins.get(i);
            Vec3d at = new Vec3d(vein.cx(), vein.cy() + 0.8, vein.cz());
            float scale = (float) Math.max(0.32, at.distanceTo(camera) * 0.025);
            String label = XrayHost.trf("minexray.label", "%s ×%d · %dm", XrayActions.name(vein), vein.count(), Math.round(vein.distance()));
            GizmoDrawing.text(label, at, TextGizmo.Style.centered(0xFF000000 | vein.color()).scaled(scale)).ignoreOcclusion();
            count++;
        }
        drawn = count;
    }

    /** 1.21.1 drew the labels on the HUD; in 1.21.11 they're world gizmos (see tick). */
    public static void render(DrawContext context) {
    }
}
