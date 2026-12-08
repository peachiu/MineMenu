package com.minemenu.mixin;

import net.minecraft.entity.projectile.PersistentProjectileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Bow Aimbot / Trident Storm: whether an arrow or trident is stuck in a block. Minecraft 1.21.11: isInGround(). */
@Mixin(PersistentProjectileEntity.class)
public interface ProjectileAccessor {
    @Invoker("isInGround")
    boolean minemenu$isInGround();
}
