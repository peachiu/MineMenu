package com.minexray.mixin;

import com.minexray.mode.ClassicXray;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Classic X-Ray: no smooth-lighting shadows while it's on (26.x: the chunk compiler gets the setting when it's made). */
@Mixin(LevelRenderer.class)
public class AmbientOcclusionMixin {
    @ModifyArg(method = "invalidateCompiledGeometry", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/chunk/SectionCompiler;<init>(ZZLnet/minecraft/client/renderer/block/BlockStateModelSet;Lnet/minecraft/client/renderer/block/FluidStateModelSet;Lnet/minecraft/client/color/block/BlockColors;)V"),
            index = 0)
    private boolean minexray$noAo(boolean ambientOcclusion) {
        return ambientOcclusion && !ClassicXray.active();
    }
}
