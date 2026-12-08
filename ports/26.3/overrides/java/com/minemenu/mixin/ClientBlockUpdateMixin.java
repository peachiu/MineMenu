package com.minemenu.mixin;

import com.minemenu.esp.SectionScanner;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A block changed on the client: that section is scanned again (26.x: ClientLevel.sendBlockUpdated). */
@Mixin(ClientLevel.class)
public class ClientBlockUpdateMixin {
    @Inject(method = "sendBlockUpdated", at = @At("TAIL"))
    private void minemenu$blockChanged(BlockPos pos, BlockState oldState, BlockState newState, int flags, CallbackInfo ci) {
        if (oldState != newState) {
            SectionScanner.markDirty(pos);
            com.minemenu.hud.MapColors.markDirty(pos);
        }
    }
}
