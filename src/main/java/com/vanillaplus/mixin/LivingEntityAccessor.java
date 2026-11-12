package com.vanillaplus.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Accessors for {@link LivingEntity} internals that callers cannot reach
 * directly.
 *
 * <p>Used by sword parry to apply the 10-tick attack recovery hard-stagger to
 * melee attackers (blueprint section 3.1), and by the ocean relic chain shock,
 * which saves and restores {@code lastHurt} around a shock landed inside an
 * active vanilla invulnerability window.
 */
@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
	@Accessor("attackStrengthTicker")
	void setAttackStrengthTicker(int value);

	@Accessor("lastHurt")
	float getLastHurt();

	@Accessor("lastHurt")
	void setLastHurt(float value);
}
