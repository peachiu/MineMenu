package com.mineboost.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.profiler.TickTimeTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lag Doctor: each frame's profiler result. Minecraft 1.21.11: read from the tick time tracker (the field the
 *  1.21.1 version used is gone; the result now goes to the F3 pie chart). */
@Mixin(MinecraftClient.class)
public interface ProfilerResultAccessor {
    @Accessor("tickTimeTracker")
    TickTimeTracker mineboost$getTickTimeTracker();
}
