package com.minemenu.mixin;

import net.minecraft.client.Keyboard;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.KeyInput;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every key press goes to MineMenu's keys (a key per hack, macros, Ctrl+K), also keys with only a scancode.
 *  Minecraft 1.21.11: onKey(window, action, KeyInput). */
@Mixin(Keyboard.class)
public class KeyboardMixin {
    @Shadow
    @Final
    private MinecraftClient client;

    @Inject(method = "onKey", at = @At("HEAD"))
    private void minemenu$keys(long window, int action, KeyInput input, CallbackInfo ci) {
        if (window == this.client.getWindow().getHandle()) {
            com.minemenu.core.Keys.onKey(this.client, input.key(), input.scancode(), action, input.modifiers());
        }
    }
}
