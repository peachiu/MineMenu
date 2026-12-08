package com.mineboost.mixin;

import com.mineboost.BoostConfig;
import com.mineboost.Compat;
import com.mineboost.Culling;
import net.minecraft.block.entity.BeaconBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.render.block.entity.BlockEntityRenderManager;
import net.minecraft.client.render.block.entity.state.BlockEntityRenderState;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Block entity render distance: chests, signs, banners, heads, beds... beyond the limit aren't drawn.
 * Minecraft 1.21.11: block entities are drawn from render states; no render state (null) = not drawn.
 */
@Mixin(BlockEntityRenderManager.class)
public class BlockEntityRenderDispatcherMixin {
    @Shadow
    private Vec3d cameraPos;

    @Inject(method = "getRenderState", at = @At("HEAD"), cancellable = true)
    private <E extends BlockEntity, S extends BlockEntityRenderState> void mineboost$limitDistance(E blockEntity, float tickProgress,
            net.minecraft.client.render.command.ModelCommandRenderer.CrumblingOverlayCommand crumbling, CallbackInfoReturnable<S> cir) {
        BoostConfig config = BoostConfig.get();
        if (cameraPos == null) {
            return;
        }
        // Hide Beacon Beams: the beacon block stays, only its beam isn't drawn.
        if (config.hideBeaconBeams && blockEntity instanceof BeaconBlockEntity) {
            cir.setReturnValue(null);
            return;
        }
        if (config.blockEntityDistance < BoostConfig.BLOCK_ENTITY_DISTANCE_VANILLA) {
            double max = config.blockEntityDistanceBlocks();
            if (Vec3d.ofCenter(blockEntity.getPos()).squaredDistanceTo(cameraPos) > max * max) {
                cir.setReturnValue(null);
                return;
            }
        }
        // Smart Culling: a chest or sign behind solid blocks isn't drawn.
        if (Compat.smartCulling() && !Culling.isBlockEntityVisible(blockEntity.getPos(), cameraPos)) {
            cir.setReturnValue(null);
        }
    }
}
