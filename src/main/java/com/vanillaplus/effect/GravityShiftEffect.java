package com.vanillaplus.effect;

import com.vanillaplus.VanillaPlusMod;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * 重力震荡：免疫摔落，落地 AoE 击退，移速下降 20%。
 * Blueprint section 7.1.
 */
public class GravityShiftEffect extends MobEffect {
	public GravityShiftEffect() {
		super(MobEffectCategory.BENEFICIAL, 0x88AA00);
		addAttributeModifier(
				Attributes.MOVEMENT_SPEED,
				VanillaPlusMod.id("effect.gravity_shift.movement_speed"),
				-0.2,
				AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
		);
	}
}
