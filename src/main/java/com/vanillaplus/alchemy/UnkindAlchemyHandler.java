package com.vanillaplus.alchemy;

import com.vanillaplus.effect.ModEffectIds;
import com.vanillaplus.effect.ModEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Behaviours for the four unkind alchemy effects (blueprint section 7.1).
 */
public final class UnkindAlchemyHandler {
	private UnkindAlchemyHandler() {
	}

	public static boolean isMeleeDamage(net.minecraft.world.damagesource.DamageSource source) {
		return source.is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK)
				|| source.is(net.minecraft.world.damagesource.DamageTypes.MOB_ATTACK)
				|| source.is(net.minecraft.world.damagesource.DamageTypes.MOB_ATTACK_NO_AGGRO)
				|| source.is(net.minecraft.world.damagesource.DamageTypes.STING)
				|| source.is(net.minecraft.world.damagesource.DamageTypes.SPEAR)
				|| source.is(net.minecraft.world.damagesource.DamageTypes.MACE_SMASH);
	}

	public static boolean hasFrenzy(LivingEntity entity) {
		return entity.hasEffect(ModEffects.holder(ModEffectIds.FRENZY));
	}

	public static boolean hasLavaBlood(LivingEntity entity) {
		return entity.hasEffect(ModEffects.holder(ModEffectIds.LAVA_BLOOD));
	}

	public static boolean hasVoidCloak(LivingEntity entity) {
		return entity.hasEffect(ModEffects.holder(ModEffectIds.VOID_CLOAK));
	}

	public static boolean hasGravityShift(LivingEntity entity) {
		return entity.hasEffect(ModEffects.holder(ModEffectIds.GRAVITY_SHIFT));
	}

	public static boolean shouldCancelFireDamage(LivingEntity entity) {
		return hasLavaBlood(entity);
	}

	public static boolean shouldCancelFallDamage(LivingEntity entity) {
		return hasGravityShift(entity);
	}

	public static void onGravityLand(LivingEntity entity) {
		if (!hasGravityShift(entity) || entity.level().isClientSide()) {
			return;
		}

		Level level = entity.level();
		AABB area = new AABB(entity.blockPosition()).inflate(3.0);
		List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, area,
				e -> e != entity && e.isAlive());
		Vec3 center = entity.position();
		for (LivingEntity target : targets) {
			Vec3 away = target.position().subtract(center).normalize().add(0, 0.5, 0);
			target.push(away);
		}
	}

	public static void onMeleeAttack(LivingEntity attacker, LivingEntity target) {
		// Player#attack also runs on the client as the swing prediction; igniting
		// there would flash and then be rolled back by the server state (P1-3).
		if (attacker.level().isClientSide()) {
			return;
		}
		if (hasLavaBlood(attacker)) {
			target.igniteForSeconds(4.0f);
		}
	}

	/**
	 * Lava blood's price (blueprint 7.1): slowness and weakness while wet.
	 * The effects are applied server-side every tick while the condition
	 * holds; they are visible particles on purpose — the price must be
	 * perceptible to the player paying it (round-14 field report principle 1).
	 */
	public static void applyWaterWeakness(LivingEntity entity) {
		if (!hasLavaBlood(entity)) {
			return;
		}
		boolean inWater = entity.isInWater() || entity.level().isRainingAt(entity.blockPosition());
		if (inWater) {
			if (entity.getEffect(MobEffects.SLOWNESS) == null || entity.getEffect(MobEffects.SLOWNESS).getDuration() < 4) {
				entity.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 4, 1, false, true));
			}
			if (entity.getEffect(MobEffects.WEAKNESS) == null || entity.getEffect(MobEffects.WEAKNESS).getDuration() < 4) {
				entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 4, 0, false, true));
			}
			// A wet-lava sizzle, both audible and visible: the debuff should
			// announce itself the moment it lands, not only show in the HUD.
			if (entity.level() instanceof net.minecraft.server.level.ServerLevel level
					&& entity.tickCount % 40 == 0) {
				level.playSound(null, entity.blockPosition(),
						net.minecraft.sounds.SoundEvents.LAVA_EXTINGUISH,
						net.minecraft.sounds.SoundSource.PLAYERS, 0.6f, 1.0f);
				level.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE,
						entity.getX(), entity.getY() + entity.getBbHeight() * 0.5, entity.getZ(),
						6, 0.3, 0.3, 0.3, 0.02);
			}
		}
	}
}
