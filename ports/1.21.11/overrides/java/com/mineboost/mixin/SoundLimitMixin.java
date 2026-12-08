package com.mineboost.mixin;

import com.mineboost.BoostConfig;
import net.minecraft.client.sound.Channel;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundSystem;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

/** Max Sounds: new sounds are skipped while this many are already playing (1.21.11: play returns a PlayResult). */
@Mixin(SoundSystem.class)
public class SoundLimitMixin {
    @Shadow
    @Final
    private Map<SoundInstance, Channel.SourceManager> sources;

    @Inject(method = "play(Lnet/minecraft/client/sound/SoundInstance;)Lnet/minecraft/client/sound/SoundSystem$PlayResult;", at = @At("HEAD"), cancellable = true)
    private void mineboost$limitSounds(SoundInstance sound, CallbackInfoReturnable<SoundSystem.PlayResult> cir) {
        int limit = BoostConfig.get().maxSounds;
        if (limit > 0 && sources.size() >= limit) {
            cir.setReturnValue(SoundSystem.PlayResult.NOT_STARTED);
        }
    }
}
