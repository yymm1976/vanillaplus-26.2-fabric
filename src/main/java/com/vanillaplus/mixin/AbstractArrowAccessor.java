package com.vanillaplus.mixin;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Accesses private arrow members needed for special arrow spells.
 */
@Mixin(AbstractArrow.class)
public interface AbstractArrowAccessor {
	@Invoker("setPierceLevel")
	void invokeSetPierceLevel(byte level);

	/**
	 * Static read of the synced special-arrow slot that
	 * {@code AbstractArrowMixin} defines inside the target's class init. The
	 * body is replaced by the mixin processor; it must never run.
	 */
	@Accessor("VANILLAPLUS$ARROW_TYPE")
	static EntityDataAccessor<Integer> vanillaplus$arrowType() {
		throw new AssertionError("mixin static accessor body must not run");
	}
}
