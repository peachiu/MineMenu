package com.minexray.compat;

/**
 * Classic X-Ray's see-through opacity with Fabric's renderer. Minecraft 1.21.11: Fabric's block model API was
 * rewritten (block state models), so this isn't available yet; Classic X-Ray hides blocks fully (opacity 0).
 */
public final class XrayModels {
    private XrayModels() {
    }

    public static void register() {
    }
}
