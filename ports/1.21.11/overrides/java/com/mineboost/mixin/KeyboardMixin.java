package com.mineboost.mixin;

import com.mineboost.Idle;
import net.minecraft.client.Keyboard;
import net.minecraft.client.input.KeyInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Idle Mode: any key press counts as "you're playing". Minecraft 1.21.11: onKey(window, action, KeyInput). */
@Mixin(Keyboard.class)
public class KeyboardMixin {
    @Inject(method = "onKey", at = @At("HEAD"))
    private void mineboost$key(long window, int action, KeyInput input, CallbackInfo ci) {
        Idle.poke();
    }
}
