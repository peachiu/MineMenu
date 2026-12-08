package com.mineboost.mixin;

import com.mineboost.SectionCulling;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.extract.LevelExtractor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Section Culling: right before the entities are collected, take the list of sections drawn this frame (26.x: LevelExtractor). */
@Mixin(LevelExtractor.class)
public class SectionCullingMixin {
    @Shadow
    @Final
    private LevelRenderer levelRenderer;

    @Inject(method = "extractVisibleEntities", at = @At("HEAD"))
    private void mineboost$visibleSections(CallbackInfo ci) {
        if (SectionCulling.enabled()) {
            SectionCulling.rebuild(levelRenderer.visibleSections());
        } else {
            SectionCulling.clear();
        }
    }
}
