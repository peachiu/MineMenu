package com.minemenu.compat;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** Minecraft 26.x: day time lives in world clocks and the weather belongs to the server. */
public final class WorldTime {
    private WorldTime() {
    }

    public static long get(Level level) {
        return level.getDefaultClockTime();
    }

    public static void set(ServerLevel level, long ticks) {
        level.dimensionType().defaultClock().ifPresent(clock -> level.getServer().clockManager().setTotalTicks(clock, ticks));
    }

    public static void weather(ServerLevel level, int clearTime, int rainTime, boolean raining, boolean thundering) {
        level.getServer().setWeatherParameters(clearTime, rainTime, raining, thundering);
    }
}
