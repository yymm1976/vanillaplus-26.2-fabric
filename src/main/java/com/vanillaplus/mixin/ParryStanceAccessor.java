package com.vanillaplus.mixin;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Static read of the synced parry-stance slot defined inside
 * {@code AvatarMixin}'s target class init (same pattern as
 * {@code AbstractArrowAccessor}): the body never runs, the mixin processor
 * replaces it. This is the cross-class channel that lets the client poll ANY
 * tracked player's stance, not just the local one.
 */
@Mixin(Avatar.class)
public interface ParryStanceAccessor {
	@Accessor("VANILLAPLUS$PARRY_STANCE")
	static EntityDataAccessor<Integer> vanillaplus$parryStance() {
		throw new AssertionError("mixin static accessor body must not run");
	}
}
