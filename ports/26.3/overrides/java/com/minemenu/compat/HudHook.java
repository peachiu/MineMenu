package com.minemenu.compat;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.Identifier;

/** Minecraft 26.x: HUD drawing is a HUD element (HudRenderCallback is gone). */
public final class HudHook {
    private static int count;

    private HudHook() {
    }

    public static void register(HudElement element) {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("minemeboost", "hud_" + count++), element);
    }
}
