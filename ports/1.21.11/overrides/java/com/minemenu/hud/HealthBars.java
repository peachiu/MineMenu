package com.minemenu.hud;

import com.minemenu.CheatState;
import com.minemenu.Feature;
import com.minemenu.MineMenuClient;
import com.minemenu.core.FeatureSettings;
import com.minemenu.core.Guard;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAttachmentType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;
import net.minecraft.world.debug.gizmo.TextGizmo;

/**
 * Mob Health Bars: "❤ 12/20" above every mob within range, green to red. Minecraft 1.21.11: vanilla text gizmos
 * (they face the camera and are hidden behind blocks like name tags), sent every client tick.
 */
public final class HealthBars {
    public static volatile boolean on;
    private static double rangeSq;

    private HealthBars() {
    }

    /** Every client tick (Bootstrap): settings, then the labels. */
    public static void refresh(MinecraftClient client) {
        on = CheatState.isOn(Feature.MOB_HEALTH_BARS) && (MineMenuClient.isSingleplayer(client) || Feature.MOB_HEALTH_BARS.allowedInMultiplayer());
        double range = on ? FeatureSettings.get(Feature.MOB_HEALTH_BARS, "range") : 0;
        rangeSq = range * range;
        if (on && com.minemenu.esp.LineRenderer.canDraw(client)) {
            Guard.run(Feature.MOB_HEALTH_BARS, () -> draw(client));
        }
    }

    private static void draw(MinecraftClient client) {
        Vec3d camera = client.gameRenderer.getCamera().getCameraPos();
        for (Entity e : client.world.getEntities()) {
            if (!(e instanceof LivingEntity entity) || entity instanceof PlayerEntity || entity instanceof ArmorStandEntity || entity.isInvisible()
                    || entity.squaredDistanceTo(camera) > rangeSq) {
                continue;
            }
            Vec3d anchor = entity.getAttachments().getPointNullable(EntityAttachmentType.NAME_TAG, 0, entity.getYaw());
            if (anchor == null) {
                continue;
            }
            float health = entity.getHealth();
            float max = entity.getMaxHealth();
            float fraction = max <= 0 ? 0 : Math.min(1, health / max);
            int color = fraction > 0.6f ? 0xFF55FF55 : fraction > 0.3f ? 0xFFFFFF55 : 0xFFFF5555;
            boolean named = entity.hasCustomName() && entity.isCustomNameVisible();
            Vec3d at = entity.getEntityPos().add(anchor).add(0, named ? 0.75 : 0.5, 0);
            GizmoDrawing.text("❤ " + Math.round(health) + "/" + Math.round(max), at, TextGizmo.Style.centered(color).scaled(0.4f));
        }
    }
}
