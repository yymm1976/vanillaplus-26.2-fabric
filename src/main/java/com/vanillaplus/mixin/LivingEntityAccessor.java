package com.vanillaplus.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Accessor for {@link LivingEntity#attackStrengthTicker}.
 *
 * <p>Used by sword parry to apply the 10-tick attack recovery hard-stagger to
 * melee attackers (blueprint section 3.1).
 */
@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
	@Accessor("attackStrengthTicker")
	void setAttackStrengthTicker(int value);
}
