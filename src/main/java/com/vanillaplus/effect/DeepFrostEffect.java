package com.vanillaplus.effect;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * 深层冰冻：由冰霜行者直读附加；使用原版细雪冻结行为并周期性造成冻结伤害。
 */
public class DeepFrostEffect extends MobEffect {
	public DeepFrostEffect() {
		super(MobEffectCategory.HARMFUL, 0x88DDFF);
		addAttributeModifier(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED,
				com.vanillaplus.VanillaPlusMod.id("effect.deep_frost.slow"), -0.5,
				net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
	}

	@Override
	public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
		return true;
	}

	@Override
	public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
		entity.setTicksFrozen(Math.max(entity.getTicksFrozen(), entity.getTicksRequiredToFreeze()));
		if (entity.tickCount % 20 == 0) {
			entity.hurtServer(level, entity.damageSources().freeze(), 1.0f);
		}
		return true;
	}
}
