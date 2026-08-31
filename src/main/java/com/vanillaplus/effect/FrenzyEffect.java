package com.vanillaplus.effect;

import com.vanillaplus.VanillaPlusMod;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * 狂化：近战伤害 +100%；同时禁止举盾/剑格挡（由战斗 Mixin 检查此效果）。
 * Blueprint section 7.1.
 */
public class FrenzyEffect extends MobEffect {
	public FrenzyEffect() {
		super(MobEffectCategory.BENEFICIAL, 0xFF5555);
		addAttributeModifier(
				Attributes.ATTACK_DAMAGE,
				VanillaPlusMod.id("effect.frenzy.attack_damage"),
				1.0,
				AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
		);
	}
}
