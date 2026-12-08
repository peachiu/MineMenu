package com.minexray.mixin;

import net.minecraft.client.renderer.chunk.SectionCompiler;
import org.spongepowered.asm.mixin.Mixin;

/** 26.x: block layers come from the baked quads now; see-through Classic X-Ray isn't on this version yet. */
@Mixin(SectionCompiler.class)
public class RenderLayersMixin {
}
