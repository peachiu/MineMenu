package com.mineboost.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mineboost.BoostConfig;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Smooth Fog Edge: on land the fog starts at 60% of the render distance instead of near the end, so chunks that
 * load fade in instead of popping. Minecraft 1.21.11: the terrain fog start is FogData.renderDistanceStart, handed
 * to FogRenderer's fog buffer writer.
 */
@Mixin(FogRenderer.class)
public class SmoothFogMixin {
    @ModifyArg(method = "applyFog(Lnet/minecraft/client/render/Camera;ILnet/minecraft/client/render/RenderTickCounter;FLnet/minecraft/client/world/ClientWorld;)Lorg/joml/Vector4f;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/fog/FogRenderer;applyFog(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V"),
            index = 5)
    private float mineboost$smoothFog(float start, @Local(argsOnly = true) Camera camera, @Local(argsOnly = true) int viewDistance) {
        if (BoostConfig.get().smoothFog && camera.getSubmersionType() == CameraSubmersionType.NONE) {
            return Math.min(start, viewDistance * 16 * 0.6f);
        }
        return start;
    }
}
