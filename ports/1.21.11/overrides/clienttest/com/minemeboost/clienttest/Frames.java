package com.minemeboost.clienttest;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.util.ScreenshotRecorder;

/**
 * Minecraft 1.21.11 tests: screenshots are asynchronous (the picture arrives a frame or two later), so a picture is
 * requested every tick and the newest one kept. The pixel checks read a copy of it; they run a few ticks after the
 * scene changed, so it already shows the new state.
 */
final class Frames {
    private static NativeImage latest;
    private static boolean started;
    private static boolean pending;

    private Frames() {
    }

    static synchronized void start() {
        if (started) {
            return;
        }
        started = true;
        ClientTickEvents.END_CLIENT_TICK.register(c -> {
            synchronized (Frames.class) {
                if (pending || c.world == null) {
                    return;
                }
                pending = true;
            }
            ScreenshotRecorder.takeScreenshot(c.getFramebuffer(), image -> {
                synchronized (Frames.class) {
                    if (latest != null) {
                        latest.close();
                    }
                    latest = image;
                    pending = false;
                }
            });
        });
    }

    /** A copy of the newest picture (the caller closes it). */
    static synchronized NativeImage latest(MinecraftClient c) {
        start();
        if (latest == null) {
            return new NativeImage(1, 1, true);
        }
        NativeImage copy = new NativeImage(latest.getWidth(), latest.getHeight(), false);
        copy.copyFrom(latest);
        return copy;
    }

    /** The pixel in 1.21.1's order (ABGR), so the checks' colour maths stays the same. */
    static int abgr(NativeImage image, int x, int y) {
        int argb = image.getColorArgb(x, y);
        return (argb & 0xFF00FF00) | ((argb >> 16) & 0xFF) | ((argb & 0xFF) << 16);
    }
}
