package com.minemenu.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.minemenu.ClientCheats;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Zoom: a narrower field of view while the zoom key is held (26.x: the camera works out its own FOV). */
@Mixin(Camera.class)
public class GameRendererMixin {
    @ModifyReturnValue(method = "calculateFov", at = @At("RETURN"))
    private float minemenu$zoom(float fov) {
        return ClientCheats.isZooming() ? (float) (fov / ClientCheats.zoomFactor()) : fov;
    }
}
