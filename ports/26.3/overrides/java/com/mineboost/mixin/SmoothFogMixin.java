package com.mineboost.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mineboost.BoostConfig;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Smooth Fog Edge: on land the fog starts at 60% of the render distance instead of near the end, so chunks that
 * load fade in instead of popping. Minecraft 26.x: setupFog returns the FogData the fog buffer is written from.
 */
@Mixin(FogRenderer.class)
public class SmoothFogMixin {
    @ModifyReturnValue(method = "setupFog", at = @At("RETURN"))
    private FogData mineboost$smoothFog(FogData fog, Camera camera, int viewDistance, DeltaTracker deltaTracker, float darkness, ClientLevel level) {
        if (BoostConfig.get().smoothFog && camera.getFluidInCamera() == FogType.NONE) {
            fog.renderDistanceStart = Math.min(fog.renderDistanceStart, viewDistance * 16 * 0.6f);
        }
        return fog;
    }
}
