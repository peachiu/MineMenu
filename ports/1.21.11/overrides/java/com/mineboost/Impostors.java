package com.mineboost;

import net.minecraft.client.MinecraftClient;

/**
 * Impostors on Minecraft 1.21.11: not available yet. Entities are drawn from render states since 1.21.2, which the
 * 1.21.1 picture-taking code doesn't fit; the option is greyed out and mobs are drawn normally. Same API.
 */
public final class Impostors {
    public static final boolean ON_THIS_VERSION = false;

    private Impostors() {
    }

    public static boolean enabled() {
        return false;
    }

    public static void tick(MinecraftClient client) {
    }

    public static void clear() {
    }

    public static int waiting() {
        return 0;
    }

    public static int count() {
        return 0;
    }

    public static void savePictures(java.nio.file.Path dir) {
    }
}
