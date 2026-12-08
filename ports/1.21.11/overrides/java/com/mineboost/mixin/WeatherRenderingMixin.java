package com.mineboost.mixin;

import com.mineboost.BoostConfig;
import net.minecraft.client.render.WeatherRendering;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** "Hide Rain & Snow": no rain splash particles or sounds either. Minecraft 1.21.11: WeatherRendering. */
@Mixin(WeatherRendering.class)
public class WeatherRenderingMixin {
    @Inject(method = "addParticlesAndSound", at = @At("HEAD"), cancellable = true)
    private void mineboost$hideSplashes(CallbackInfo ci) {
        if (BoostConfig.get().hideWeather) {
            ci.cancel();
        }
    }
}
