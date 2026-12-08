package com.mineboost.mixin;

import com.mineboost.SectionCulling;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.chunk.ChunkBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Section Culling (Minecraft 1.21.6-1.21.8): right before the entities to draw are picked, take the list of
 * sections that will be drawn this frame. Not loaded with Sodium (MineBoostMixinPlugin): Sodium doesn't fill this list.
 */
@Mixin(WorldRenderer.class)
public class SectionCullingMixin {
    @Shadow
    @Final
    private ObjectArrayList<ChunkBuilder.BuiltChunk> builtChunks;

    @Inject(method = "getEntitiesToRender", at = @At("HEAD"))
    private void mineboost$visibleSections(CallbackInfoReturnable<Boolean> cir) {
        if (SectionCulling.enabled()) {
            SectionCulling.rebuild(builtChunks);
        } else {
            SectionCulling.clear();
        }
    }
}
