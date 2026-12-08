package com.mineboost.mixin;

import com.mineboost.SectionCulling;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Section Culling: right before the entity loop (its getEntities() call) take the list of sections that will be
 * drawn this frame. Not loaded with Sodium (MineBoostMixinPlugin): Sodium doesn't fill this list.
 */
@Mixin(LevelRenderer.class)
public class SectionCullingMixin {
    @Shadow
    @Final
    private ObjectArrayList<SectionRenderDispatcher.RenderSection> visibleSections;

    @Inject(method = "extractVisibleEntities", at = @At("HEAD"))
    private void mineboost$visibleSections(CallbackInfo ci) {
        if (SectionCulling.enabled()) {
            SectionCulling.rebuild(visibleSections);
        } else {
            SectionCulling.clear();
        }
    }
}
