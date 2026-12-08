package com.minexray.mixin;

import com.minemenu.compat.WorldFrame;
import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Minecraft 1.21.9: the end of the main world pass (after its last buffer flush), see WorldFrame. */
@Mixin(WorldRenderer.class)
public class WorldFrameMixin {
    @Inject(method = "method_62214", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/VertexConsumerProvider$Immediate;draw()V", ordinal = 2, shift = At.Shift.AFTER))
    private void minexray$endMain(CallbackInfo ci) {
        WorldFrame.endMain();
    }
}
