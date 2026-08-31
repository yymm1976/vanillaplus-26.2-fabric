package com.vanillaplus.wither;

import com.vanillaplus.config.VanillaPlusConfig;
import com.vanillaplus.crisis.CrisisManager;
import com.vanillaplus.crisis.LeaderHelper;
import com.vanillaplus.effect.ModEffectIds;
import com.vanillaplus.effect.ModEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Wither crisis behaviours (blueprint v0.10): the charge that breaks the
 * tunnel meta, the half-health guard squad with leader auras, and the blue
 * skull riding the crisis curve.
 *
 * <p>All state lives on one wither at a time and every hook is event driven —
 * the only per-tick work is the state machine of a wither that is actually
 * charging, nothing scans the world.
 */
public final class WitherCrisisHandler {
	private WitherCrisisHandler() {
	}

	/** Charge state per wither; entries die with the entity via {@link #forget}. */
	private static final Map<UUID, ChargeState> CHARGES = new HashMap<>();

	/** Withered that already triggered their one-time half-health phase. */
	private static final Set<UUID> HALF_HEALTH_TRIGGERED = new HashSet<>();

	private static final double GUARD_SUMMON_RADIUS = 12.0;
	/** Crisis beyond this summons four leader guards instead of three (user ruling). */
	private static final double LEADER_GUARD_CRISIS_THRESHOLD = 70.0;

	// ---------------------------------------------------------------- curves

	/**
	 * Blue-skull chance at the current crisis: base plus a step per crisis
	 * point, clamped to the configured ceiling. Vanilla's own chance is 1/1000;
	 * this replaces it (user ruling: the chance rides the crisis curve).
	 */
	public static double blueSkullChance(double crisis) {
		return Math.min(VanillaPlusConfig.witherBlueSkullMaxChance,
				VanillaPlusConfig.witherBlueSkullBaseChance + crisis * VanillaPlusConfig.witherBlueSkullCrisisPerPoint);
	}

	/**
	 * Bonus magic damage for a blue-skull hit: one configured step per full 20
	 * crisis points (vanilla's blue skull deals a flat 5.0 before this).
	 */
	public static double blueSkullBonusDamage(double crisis) {
		return Math.floor(crisis / 20.0) * VanillaPlusConfig.witherBlueSkullExtraDamagePer20;
	}

	/**
	 * Blue skulls also apply a short 抗性降低 (user ruling), peeling beacon
	 * resistance: the wither becomes the crisis-side applicator of the same
	 * budget the sundering potion uses.
	 */
	public static int blueSkullVulnerabilityTicks() {
		return (int) Math.round(VanillaPlusConfig.witherBlueSkullVulnerabilitySeconds * 20.0);
	}

	/**
	 * The charge cooldown shrinks as the world gets angrier:
	 * {@code base * (1 - crisis * perPoint)}, floored at one second so the
	 * curve can never collapse into a permanent dash.
	 */
	public static double chargeIntervalSeconds(double crisis) {
		double scaled = VanillaPlusConfig.witherChargeIntervalSeconds
				* (1.0 - crisis * VanillaPlusConfig.witherChargeCrisisPerPoint);
		return Math.max(1.0, scaled);
	}

	// ---------------------------------------------------------------- charge

	public static void tick(WitherBoss wither) {
		if (wither.level().isClientSide()) {
			return;
		}
		if (!wither.isAlive()) {
			// The removal hook lives on tick, not on Entity#remove: a dead wither
			// still ticks once before discard, and its charge/phase state can be
			// retired here without an extra injection target.
			forget(wither.getUUID());
			return;
		}
		tickHalfHealth(wither);

		ChargeState state = CHARGES.get(wither.getUUID());
		if (state != null) {
			tickCharge(wither, state);
			return;
		}
		tickChargeStart(wither);
	}

	private static void tickChargeStart(WitherBoss wither) {
		LivingEntity target = wither.getTarget();
		if (target == null || !target.isAlive()) {
			return;
		}
		// The invulnerable spawn phase must stay a cinematic: no charging
		// before the wither is actually attackable.
		if (wither.getInvulnerableTicks() > 0) {
			return;
		}
		double crisis = CrisisManager.get();
		double distance = wither.distanceTo(target);
		if (distance < VanillaPlusConfig.witherChargeMinDistance
				|| distance > VanillaPlusConfig.witherChargeMaxDistance) {
			return;
		}
		if (wither.getRandom().nextDouble()
				> 1.0 / (WitherCrisisHandler.chargeIntervalSeconds(crisis) * 20.0)) {
			return;
		}
		CHARGES.put(wither.getUUID(), new ChargeState(VanillaPlusConfig.witherChargeDurationTicks));
	}

	private static void tickCharge(WitherBoss wither, ChargeState state) {
		LivingEntity target = wither.getTarget();
		// Charging moves the wither, so the world may have moved the target
		// out of reach mid-dash; the dash itself continues to its budget.
		if (state.ticksLeft-- <= 0) {
			CHARGES.remove(wither.getUUID());
			return;
		}
		Vec3 direction;
		if (target != null && target.isAlive()) {
			direction = target.getEyePosition().subtract(wither.getEyePosition()).normalize();
		} else {
			direction = wither.getLookAngle().normalize();
		}
		wither.setDeltaMovement(direction.scale(VanillaPlusConfig.witherChargeSpeed));
		wither.hurtMarked = true;

		breakBlocksAlong(wither, direction);
		impactEntities(wither);

		if (state.ticksLeft <= 0) {
			CHARGES.remove(wither.getUUID());
		}
	}

	/**
	 * Block breaking uses vanilla's own {@code WitherBoss#canDestroy} whitelist
	 * — bedrock, barriers and end portal frames refuse, so "breaks the tunnel"
	 * never becomes a custom block table. No drops (vanilla's wither breaking
	 * drops nothing either), so charging cannot be farmed for materials.
	 */
	private static void breakBlocksAlong(WitherBoss wither, Vec3 direction) {
		if (!(wither.level() instanceof ServerLevel level)) {
			return;
		}
		AABB sweep = wither.getBoundingBox().expandTowards(direction.scale(VanillaPlusConfig.witherChargeSpeed));
		BlockPos min = BlockPos.containing(sweep.minX - 0.5, sweep.minY - 0.5, sweep.minZ - 0.5);
		BlockPos max = BlockPos.containing(sweep.maxX + 0.5, sweep.maxY + 0.5, sweep.maxZ + 0.5);
		for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
			BlockState state = level.getBlockState(pos);
			if (!state.isAir() && WitherBoss.canDestroy(state)) {
				level.destroyBlock(pos, false, wither);
			}
		}
	}

	private static void impactEntities(WitherBoss wither) {
		if (!(wither.level() instanceof ServerLevel level)) {
			return;
		}
		double damage = VanillaPlusConfig.witherChargeImpactDamage;
		if (damage <= 0.0) {
			return;
		}
		AABB reach = wither.getBoundingBox().inflate(1.0);
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, reach,
				e -> e != wither && e.isAlive() && !(e instanceof WitherBoss))) {
			victim.hurtServer(level, wither.damageSources().mobAttack(wither), (float) damage);
			Vec3 away = victim.position().subtract(wither.position()).normalize().add(0, 0.4, 0);
			victim.push(away.scale(1.5));
		}
	}

	// ------------------------------------------------------------ half health

	/**
	 * One-shot per fight: the first time the wither is at or below half health
	 * (exactly where vanilla's armor phase begins), the guard squad spawns.
	 * Vanilla already granted arrow/wind-charge immunity at this point; this
	 * adds the squad on top of that vanilla moment.
	 */
	private static void tickHalfHealth(WitherBoss wither) {
		if (HALF_HEALTH_TRIGGERED.contains(wither.getUUID())) {
			return;
		}
		if (wither.getHealth() > wither.getMaxHealth() / 2.0f) {
			return;
		}
		HALF_HEALTH_TRIGGERED.add(wither.getUUID());
		summonGuards(wither);
	}

	/**
	 * The guard squad (user ruling): every guard carries a leader aura via the
	 * existing {@code forceMakeLeader} path — the same trimmed helmet, aura
	 * effects and leader-kill crisis credit the goat-horn overload squad uses.
	 * Crisis at or below 70 summons three guards, above it four.
	 */
	private static void summonGuards(WitherBoss wither) {
		if (!(wither.level() instanceof ServerLevel level)) {
			return;
		}
		int count = CrisisManager.get() > LEADER_GUARD_CRISIS_THRESHOLD ? 4 : 3;
		BlockPos origin = wither.blockPosition();
		for (int i = 0; i < count; i++) {
			Monster guard = net.minecraft.world.entity.EntityTypes.WITHER_SKELETON.create(level, EntitySpawnReason.MOB_SUMMONED);
			if (guard == null) {
				continue;
			}
			// Spiral placement so four guards never stack on one spot.
			double angle = (Math.PI * 2 * i) / count;
			BlockPos pos = origin.offset(
					(int) Math.round(Math.cos(angle) * GUARD_SUMMON_RADIUS),
					0,
					(int) Math.round(Math.sin(angle) * GUARD_SUMMON_RADIUS));
			guard.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
			LeaderHelper.forceMakeLeader(guard, level, i % 3);
			level.addFreshEntity(guard);
		}
	}

	// ------------------------------------------------------- blue skull hits

	/**
	 * Called from the skull's entity-hit path before vanilla damage. Bytecode
	 * note: blue and black skulls deal the same entity damage in 26.2 (8.0
	 * before difficulty scaling when the owner is alive) — "dangerous" only
	 * changes ballistics and block breaking. So the crisis bonus and the
	 * 抗性降低 (user ruling) apply on top of that 8.0, keyed off the skull's
	 * own {@code isDangerous()} flag.
	 */
	public static void onSkullHit(net.minecraft.world.entity.projectile.hurtingprojectile.WitherSkull skull,
			LivingEntity victim) {
		if (!skull.isDangerous()) {
			return;
		}
		if (skull.level() instanceof ServerLevel level) {
			double bonus = blueSkullBonusDamage(CrisisManager.get());
			if (bonus > 0.0) {
				victim.hurtServer(level, skull.damageSources().magic(), (float) bonus);
			}
		}
		int ticks = blueSkullVulnerabilityTicks();
		if (ticks > 0) {
			victim.addEffect(new MobEffectInstance(ModEffects.holder(ModEffectIds.VULNERABILITY),
					ticks, 0, false, true), skull.getOwner());
		}
	}

	public static void forget(UUID witherId) {
		CHARGES.remove(witherId);
		HALF_HEALTH_TRIGGERED.remove(witherId);
	}

	// ------------------------------------------------------------ arrow reflection

	/**
	 * Vanilla already makes an armored (sub-half-health) wither immune to
	 * arrows; this adds the reflection on top of that immunity. The arrow is
	 * mirrored back at its shooter with its original speed, and its owner is
	 * rewritten to the wither so the returning arrow can neither re-trigger
	 * this check nor be blocked by the wither's own immunity again.
	 *
	 * @return true when the caller must cancel vanilla's hit handling
	 */
	public static boolean reflectArrow(net.minecraft.world.entity.projectile.arrow.AbstractArrow arrow,
			net.minecraft.world.entity.Entity hitEntity) {
		if (!(hitEntity instanceof WitherBoss wither) || arrow.level().isClientSide()
				|| !wither.isAlive() || !wither.isPowered()) {
			return false;
		}
		// Rewrite ownership before mirroring: the returning arrow is the
		// wither's attack, not a stray projectile.
		arrow.setOwner(wither);
		Vec3 velocity = arrow.getDeltaMovement();
		arrow.setDeltaMovement(velocity.scale(-1.0));
		arrow.hurtMarked = true;
		return true;
	}

	private static final class ChargeState {
		private int ticksLeft;

		private ChargeState(int ticksLeft) {
			this.ticksLeft = ticksLeft;
		}
	}
}
