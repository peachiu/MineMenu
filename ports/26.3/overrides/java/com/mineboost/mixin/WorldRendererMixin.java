package com.mineboost.mixin;

import com.mineboost.BoostConfig;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** "Hide Sky": no sky, sun, moon or stars. (Rain and snow: WeatherRenderingMixin.) */
@Mixin(LevelRenderer.class)
public class WorldRendererMixin {
    @Inject(method = "addSkyPass", at = @At("HEAD"), cancellable = true)
    private void mineboost$hideSky(CallbackInfo ci) {
        if (BoostConfig.get().hideSky) {
            ci.cancel();
        }
    }

}
