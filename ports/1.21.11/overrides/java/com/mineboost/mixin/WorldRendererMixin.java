package com.mineboost.mixin;

import com.mineboost.BoostConfig;
import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** "Hide Rain & Snow" (the splashes: WeatherRenderingMixin) and "Hide Sky". Minecraft 1.21.11 frame graph passes. */
@Mixin(WorldRenderer.class)
public class WorldRendererMixin {
    @Inject(method = "renderWeather", at = @At("HEAD"), cancellable = true)
    private void mineboost$hideWeather(CallbackInfo ci) {
        if (BoostConfig.get().hideWeather) {
            ci.cancel();
        }
    }

    /** Hide Sky: no sky, sun, moon or stars; the background is just the fog colour. */
    @Inject(method = "renderSky", at = @At("HEAD"), cancellable = true)
    private void mineboost$hideSky(CallbackInfo ci) {
        if (BoostConfig.get().hideSky) {
            ci.cancel();
        }
    }
}
