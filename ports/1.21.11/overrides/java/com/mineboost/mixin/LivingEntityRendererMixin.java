package com.mineboost.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mineboost.BoostConfig;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.feature.EnergySwirlOverlayFeatureRenderer;
import net.minecraft.client.render.entity.feature.EyesFeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.SheepWoolFeatureRenderer;
import net.minecraft.client.render.entity.feature.SheepWoolUndercoatFeatureRenderer;
import net.minecraft.client.render.entity.feature.SlimeOverlayFeatureRenderer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 1.21.11: renderers draw a render state, and features are submitted to a command queue. */
@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin {
    @Inject(method = "hasLabel(Lnet/minecraft/entity/LivingEntity;D)Z", at = @At("RETURN"), cancellable = true)
    private void mineboost$hideNameTag(LivingEntity entity, double distance, CallbackInfoReturnable<Boolean> cir) {
        if (BoostConfig.get().hideNameTags) {
            cir.setReturnValue(false);
        }
    }

    /**
     * Simple Far Mobs: each "feature" (armor, held items, heads, saddles, elytras, stuck arrows, clothing...)
     * draws the mob's model again on top of itself. Far away you can't see them, so skip them there.
     * Sheep wool, glowing eyes, the slime's outer body and the charged creeper's swirl are kept. Players always keep theirs.
     */
    @WrapOperation(method = "render(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/render/state/CameraRenderState;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/entity/feature/FeatureRenderer;render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;ILnet/minecraft/client/render/entity/state/EntityRenderState;FF)V"))
    private void mineboost$skipFarFeatures(FeatureRenderer<?, ?> feature, MatrixStack matrices, OrderedRenderCommandQueue queue,
                                           int light, EntityRenderState state, float limbAngle, float limbDistance, Operation<Void> original) {
        int max = BoostConfig.get().farMobDetail;
        if (max > 0 && !(state instanceof PlayerEntityRenderState)
                && !(feature instanceof SheepWoolFeatureRenderer || feature instanceof SheepWoolUndercoatFeatureRenderer
                || feature instanceof EyesFeatureRenderer || feature instanceof SlimeOverlayFeatureRenderer
                || feature instanceof EnergySwirlOverlayFeatureRenderer)) {
            if (state.squaredDistanceToCamera > (double) max * max) {
                return;
            }
        }
        original.call(feature, matrices, queue, light, state, limbAngle, limbDistance);
    }
}
