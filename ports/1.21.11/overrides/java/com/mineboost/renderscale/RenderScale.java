package com.mineboost.renderscale;

import net.minecraft.client.MinecraftClient;

/**
 * Render Scale on Minecraft 1.21.11: not available yet. 1.21.5+ replaced the framebuffer and shader code it uses
 * (GpuDevice / RenderPipeline), so for now the option is greyed out with an explanation and the game renders at full
 * resolution. Same API as the 1.21.1 class.
 */
public final class RenderScale {
    private RenderScale() {
    }

    public static String unavailableReason(MinecraftClient client) {
        return com.mineboost.Tr.get("mineboost.lock.not_on_this_version", "Not available on this Minecraft version yet.");
    }

    public static int currentScale() {
        return 100;
    }

    public static boolean active(MinecraftClient client) {
        return false;
    }

    public static void renderWorld(MinecraftClient client, Runnable renderWorld) {
        renderWorld.run();
    }

    public static void release() {
    }

    public static void tick(MinecraftClient client) {
    }
}
