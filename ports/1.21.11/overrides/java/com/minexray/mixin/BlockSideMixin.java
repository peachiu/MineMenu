package com.minexray.mixin;

import com.minexray.BlockFilter;
import com.minexray.mode.ClassicXray;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Classic X-Ray: a shown block draws every side that faces a hidden block (else ores would look hollow).
 *  Minecraft 1.21.11: shouldDrawSide(state, otherState, side). */
@Mixin(Block.class)
public class BlockSideMixin {
    @Inject(method = "shouldDrawSide", at = @At("HEAD"), cancellable = true)
    private static void minexray$sideNextToHidden(BlockState state, BlockState otherState, Direction side, CallbackInfoReturnable<Boolean> cir) {
        if (ClassicXray.active() && BlockFilter.get().isVisible(state) && !BlockFilter.get().isVisible(otherState)) {
            cir.setReturnValue(true);
        }
    }
}
