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
	@Override public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) { return true; }
	@Override public boolean applyEffectTick(net.minecraft.server.level.ServerLevel level,
			net.minecraft.world.entity.LivingEntity entity, int amplifier) {
		com.vanillaplus.alchemy.UnkindAlchemyHandler.applyWaterWeakness(entity);
		return true;
	}
}
