package com.vanillaplus.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * 荆棘反伤护盾：5 秒内近战攻击者受到等量伤害。
 * Blueprint section 3.2.
 */
public class ThornsAuraEffect extends MobEffect {
	public ThornsAuraEffect() {
		super(MobEffectCategory.BENEFICIAL, 0x88AA55);
	}
}
