package com.mineboost.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mineboost.BoostConfig;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Fog;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Smooth Fog Edge (Minecraft 1.21.5: applyFog returns the fog): on land the fog starts at 60% of the render
 * distance instead of about 90%, so chunks that load fade in instead of popping. Costs nothing.
 */
@Mixin(BackgroundRenderer.class)
public class SmoothFogMixin {
    @ModifyReturnValue(method = "applyFog", at = @At("RETURN"))
    private static Fog mineboost$smoothFog(Fog fog, Camera camera, BackgroundRenderer.FogType fogType, Vector4f color,
                                           float viewDistance, boolean thickFog, float tickDelta) {
        if (BoostConfig.get().smoothFog && fogType == BackgroundRenderer.FogType.FOG_TERRAIN && !thickFog
                && camera.getSubmersionType() == CameraSubmersionType.NONE && fog.start() > viewDistance * 0.6f) {
            return new Fog(viewDistance * 0.6f, fog.end(), fog.shape(), fog.red(), fog.green(), fog.blue(), fog.alpha());
        }
        return fog;
    }
}
