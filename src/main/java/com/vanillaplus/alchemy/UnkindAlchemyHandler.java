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

	public static void applyWaterWeakness(LivingEntity entity) {
		if (!hasLavaBlood(entity)) {
			return;
		}
		boolean inWater = entity.isInWater() || entity.level().isRainingAt(entity.blockPosition());
		if (inWater) {
			if (entity.getEffect(MobEffects.SLOWNESS) == null) {
				entity.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1, false, false));
			}
			if (entity.getEffect(MobEffects.WEAKNESS) == null) {
				entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0, false, false));
			}
		}
	}
}
