package com.mineboost.mixin;

import com.mineboost.BoostConfig;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** "Hide Rain & Snow": the rain and snow aren't drawn (26.x: WeatherEffectRenderer draws them). */
@Mixin(WeatherEffectRenderer.class)
public class WeatherRenderingMixin {
    @Inject(method = {"render", "renderOit"}, at = @At("HEAD"), cancellable = true)
    private void mineboost$hideWeather(CallbackInfo ci) {
        if (BoostConfig.get().hideWeather) {
            ci.cancel();
        }
    }
}
