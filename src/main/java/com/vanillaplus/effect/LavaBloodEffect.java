package com.vanillaplus.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * 熔岩之血：免疫火焰，受击点燃敌人；水中/雨中受迟缓与虚弱。
 * Blueprint section 7.1.
 */
public class LavaBloodEffect extends MobEffect {
	public LavaBloodEffect() {
		super(MobEffectCategory.BENEFICIAL, 0xFF8800);
	}
}
