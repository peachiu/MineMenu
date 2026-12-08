package com.mineboost.mixin;

import com.mineboost.BoostConfig;
import com.mineboost.Idle;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.InactivityFpsLimiter;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Menu FPS, Battery Saver, Idle Mode and Background FPS. Minecraft 1.21.11: the frame rate limit comes from
 * InactivityFpsLimiter.update() (MinecraftClient.getFramerateLimit is gone).
 */
@Mixin(InactivityFpsLimiter.class)
public class InactivityFpsLimiterMixin {
    @Shadow
    @Final
    private MinecraftClient client;

    @Inject(method = "update", at = @At("RETURN"), cancellable = true)
    private void mineboost$fpsCaps(CallbackInfoReturnable<Integer> cir) {
        MinecraftClient self = this.client;
        // Menu FPS: while an inventory or the pause menu is open there's nothing moving that needs full speed.
        int menuCap = BoostConfig.get().menuFps;
        if (menuCap > 0 && self.world != null && self.currentScreen != null
                && !(self.currentScreen instanceof net.minecraft.client.gui.screen.ChatScreen)) {
            cir.setReturnValue(Math.min(cir.getReturnValueI(), menuCap));
        }
        // Battery Saver: 30 FPS.
        if (BoostConfig.get().batterySaver) {
            cir.setReturnValue(Math.min(cir.getReturnValueI(), 30));
        }
        // Idle Mode: nobody has touched the keyboard or mouse for a while.
        int idleCap = Idle.cap(self);
        if (idleCap > 0) {
            cir.setReturnValue(Math.min(cir.getReturnValueI(), idleCap));
        }
        int cap = BoostConfig.get().backgroundFps;
        if (cap <= 0) {
            return;
        }
        if (self.getWindow().isMinimized()) {
            cir.setReturnValue(1); // minimized: nothing is visible at all
        } else if (!self.isWindowFocused()) {
            cir.setReturnValue(Math.min(cir.getReturnValueI(), cap));
        }
    }
}
