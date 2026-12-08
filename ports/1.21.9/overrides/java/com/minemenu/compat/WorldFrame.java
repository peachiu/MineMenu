package com.minemenu.compat;

import java.util.ArrayList;
import java.util.List;

/**
 * Minecraft 1.21.9: Fabric API has no world render events on this version, so the end of the main world pass is
 * reported here by com.minexray.mixin.WorldFrameMixin (where Fabric's END_MAIN is on 1.21.10).
 */
public final class WorldFrame {
    private static final List<Runnable> listeners = new ArrayList<>();

    private WorldFrame() {
    }

    public static void add(Runnable listener) {
        listeners.add(listener);
    }

    public static void endMain() {
        for (Runnable listener : listeners) {
            listener.run();
        }
    }
}
