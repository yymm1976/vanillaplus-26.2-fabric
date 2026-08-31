package com.vanillaplus.effect;

import com.vanillaplus.VanillaPlusMod;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * 虚空潜行：彻底丢失仇恨，生命上限锁定 5 颗心。
 * Blueprint section 7.1.
 */
public class VoidCloakEffect extends MobEffect {
	public VoidCloakEffect() {
		super(MobEffectCategory.BENEFICIAL, 0x4400AA);
		addAttributeModifier(
				Attributes.MAX_HEALTH,
				VanillaPlusMod.id("effect.void_cloak.max_health"),
				-10.0,
				AttributeModifier.Operation.ADD_VALUE
		);
	}
}
