package com.minexray.mixin;

import java.util.Map;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Minecraft 1.21.6-1.21.8 give a key to one binding only, and G is vanilla's Quick Actions there, so MineXray's
 * Ore ESP key (G) would never fire. Like 1.21.9+, a press also reaches the other bindings on that key.
 */
@Mixin(KeyBinding.class)
public abstract class SharedKeysMixin {
    @Shadow @Final private static Map<String, KeyBinding> KEYS_BY_ID;
    @Shadow @Final private static Map<InputUtil.Key, KeyBinding> KEY_TO_BINDINGS;
    @Shadow private InputUtil.Key boundKey;
    @Shadow private int timesPressed;

    @Shadow public abstract void setPressed(boolean pressed);

    @Inject(method = "onKeyPressed", at = @At("TAIL"))
    private static void minexray$pressShared(InputUtil.Key key, CallbackInfo ci) {
        KeyBinding first = KEY_TO_BINDINGS.get(key);
        for (KeyBinding binding : KEYS_BY_ID.values()) {
            SharedKeysMixin other = (SharedKeysMixin) (Object) binding;
            if (binding != first && key.equals(other.boundKey)) other.timesPressed++;
        }
    }

    @Inject(method = "setKeyPressed", at = @At("TAIL"))
    private static void minexray$holdShared(InputUtil.Key key, boolean pressed, CallbackInfo ci) {
        KeyBinding first = KEY_TO_BINDINGS.get(key);
        for (KeyBinding binding : KEYS_BY_ID.values()) {
            SharedKeysMixin other = (SharedKeysMixin) (Object) binding;
            if (binding != first && key.equals(other.boundKey)) other.setPressed(pressed);
        }
    }
}
