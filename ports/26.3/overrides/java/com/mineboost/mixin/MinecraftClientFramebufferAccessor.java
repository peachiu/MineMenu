package com.mineboost.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Render Scale swaps the main framebuffer while the world is drawn (26.x: it belongs to the GameRenderer). */
@Mixin(GameRenderer.class)
public interface MinecraftClientFramebufferAccessor {
    @Mutable
    @Accessor("mainRenderTarget")
    void mineboost$setFramebuffer(RenderTarget framebuffer);
}
