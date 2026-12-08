package com.minemenu.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.minemenu.player.PlayerModules;
import net.minecraft.client.render.fog.LavaFogModifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Lava Swim: in lava you see as far as a spectator does. Minecraft 1.21.11: lava fog is LavaFogModifier. */
@Mixin(LavaFogModifier.class)
public class LavaFogMixin {
    @ModifyExpressionValue(method = "applyStartEndModifier", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/Entity;isSpectator()Z"))
    private boolean minemenu$clearLavaView(boolean spectator) {
        return spectator || PlayerModules.lavaSwimOn;
    }
}
