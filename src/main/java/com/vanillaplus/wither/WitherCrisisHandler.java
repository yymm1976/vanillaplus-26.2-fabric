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

	private static final double GUARD_SUMMON_RADIUS = 12.0;
	/** Crisis beyond this summons four leader guards instead of three (user ruling). */
	private static final double LEADER_GUARD_CRISIS_THRESHOLD = 70.0;
	/** How far upward a guard spawn column is scanned for free space (P2-新2). */
	private static final int GUARD_SCAN_HEIGHT = 6;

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
	 * crisis points, clamped so a single hit can never more than double
	 * vanilla's own 8.0 (P2-新1, round-12 audit: the other crisis curves cap
	 * out, this one must too — an unbounded crisis × per-20 product one-shots
	 * full netherite in a long world).
	 */
	public static double blueSkullBonusDamage(double crisis) {
		double bonus = Math.floor(crisis / 20.0) * VanillaPlusConfig.witherBlueSkullExtraDamagePer20;
		return Math.min(bonus, VanillaPlusConfig.witherBlueSkullMaxBonusDamage);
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
			// retired here without an extra injection target. Known leak
			// (round-12 audit, P3, accepted): a wither removed via /kill
			// mid-charge or another mod's discard() skips this path and drops
			// one UUID per map — bounded by the tiny wither population.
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
		long now = wither.level().getGameTime();
		var tag = com.vanillaplus.util.EntityDataHelper.getTag(wither);
		long ready = tag.getLongOr("vp_charge_ready", -1);
		if (ready < 0) {
			tag.putLong("vp_charge_ready", now + (long) (chargeIntervalSeconds(crisis) * 20));
			com.vanillaplus.util.EntityDataHelper.setTag(wither, tag);
			return;
		}
		if (now < ready) return;
		tag.putLong("vp_charge_ready", now + (long) (chargeIntervalSeconds(crisis) * 20));
		com.vanillaplus.util.EntityDataHelper.setTag(wither, tag);
		CHARGES.put(wither.getUUID(), new ChargeState(VanillaPlusConfig.witherChargeDurationTicks,
				target.getEyePosition().subtract(wither.getEyePosition()).normalize()));
	}

	private static void tickCharge(WitherBoss wither, ChargeState state) {
		LivingEntity target = wither.getTarget();
		// Charging moves the wither, so the world may have moved the target
		// out of reach mid-dash; the dash itself continues to its budget.
		// This decrement is the state's only removal point: the re-check that
		// used to follow impactEntities was an unreachable twin (cleaned
		// round 12, P3 item 1).
		if (state.ticksLeft-- <= 0) {
			CHARGES.remove(wither.getUUID());
			return;
		}
		Vec3 direction = state.direction;
		wither.setDeltaMovement(direction.scale(VanillaPlusConfig.witherChargeSpeed));
		wither.hurtMarked = true;

		breakBlocksAlong(wither, direction);
		impactEntities(wither);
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
		if (wither.getInvulnerableTicks() > 0 || com.vanillaplus.util.EntityDataHelper.getBoolean(wither, "vp_guards_summoned", false)) {
			return;
		}
		if (wither.getHealth() > wither.getMaxHealth() / 2.0f) {
			return;
		}
		var tag = com.vanillaplus.util.EntityDataHelper.getTag(wither);
		int wanted = tag.getIntOr("vp_guards_wanted", CrisisManager.get() > LEADER_GUARD_CRISIS_THRESHOLD ? 4 : 3);
		int summoned = tag.getIntOr("vp_guards_count", 0);
		if (tag.contains("vp_guards_wanted") && wither.tickCount % 20 != 0) return;
		summoned += summonGuards(wither, summoned, wanted);
		tag.putInt("vp_guards_wanted", wanted); tag.putInt("vp_guards_count", summoned);
		tag.putBoolean("vp_guards_summoned", summoned >= wanted);
		com.vanillaplus.util.EntityDataHelper.setTag(wither, tag);
	}

	/**
	 * The guard squad (user ruling): every guard carries a leader aura via the
	 * existing {@code forceMakeLeader} path — the same trimmed helmet, aura
	 * effects and leader-kill crisis credit the goat-horn overload squad uses.
	 * Crisis at or below 70 summons three guards, above it four.
	 *
	 * <p>Spawn placement (P2-新2, round-12 audit): the ring position is only a
	 * request — the 12-block ring around a tunnelling wither is almost always
	 * inside rock, and a guard sealed in stone suffocates before it fights.
	 * Each candidate column is scanned upward for the entity's height in free
	 * space (with a small upward bias so cave ceilings help rather than
	 * hinder); failing that the guard scatters around the wither itself, which
	 * just carved its own pocket.
	 */
	private static int summonGuards(WitherBoss wither, int alreadySummoned, int count) {
		if (!(wither.level() instanceof ServerLevel level)) {
			return 0;
		}
		int added = 0;
		BlockPos origin = wither.blockPosition();
		for (int i = alreadySummoned; i < count; i++) {
			Monster guard = net.minecraft.world.entity.EntityTypes.WITHER_SKELETON.create(level, EntitySpawnReason.MOB_SUMMONED);
			if (guard == null) {
				continue;
			}
			// Spiral placement so four guards never stack on one spot.
			double angle = (Math.PI * 2 * i) / count;
			BlockPos ring = origin.offset(
					(int) Math.round(Math.cos(angle) * GUARD_SUMMON_RADIUS),
					0,
					(int) Math.round(Math.sin(angle) * GUARD_SUMMON_RADIUS));
			BlockPos pos = findFreeSpawnColumn(level, ring, guard);
			if (pos == null) {
				// Fallback: the wither's own position, scattered by one block
				// per guard so a full squad never lands on the same feet.
				pos = findFreeSpawnColumn(level, origin.offset(i % 3 - 1, 0, i / 3 % 2), guard);
				for (int radius = 2; pos == null && radius <= 6; radius++) {
					for (int side = 0; pos == null && side < 8; side++) {
						double fallbackAngle = angle + Math.PI * side / 4;
						pos = findFreeSpawnColumn(level, origin.offset((int) Math.round(Math.cos(fallbackAngle) * radius),
								0, (int) Math.round(Math.sin(fallbackAngle) * radius)), guard);
					}
				}
				if (pos == null) continue;
			}
			guard.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
			guard.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.MOB_SUMMONED, null);
			com.vanillaplus.util.EntityDataHelper.putBoolean(guard, "vp_spawn_equipment", false);
			LeaderHelper.forceMakeLeader(guard, level, i % 3);
			guard.setTarget(wither.getTarget());
			guard.setPersistenceRequired();
			if (level.addFreshEntity(guard)) added++;
		}
		return added;
	}

	/** Vertical room a guard needs: its own height rounded up. */
	private static int guardClearance(Monster guard) {
		return Math.max(1, net.minecraft.util.Mth.ceil(guard.getBbHeight()));
	}

	/**
	 * Scans {@code base} upward (and two blocks downward) for the first Y with
	 * {@code clearance} blocks of head-room and a solid floor, i.e. air at the
	 * body and feet and something to stand on. Returns null when the column is
	 * fully sealed.
	 */
	private static BlockPos findFreeSpawnColumn(ServerLevel level, BlockPos base, Monster guard) {
		int clearance = guardClearance(guard);
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos(base.getX(), base.getY() - 2, base.getZ());
		BlockPos best = null;
		for (int dy = 0; dy <= GUARD_SCAN_HEIGHT; dy++) {
			if (isSpawnableSpot(level, cursor, clearance) && level.noCollision(guard,
					guard.getBoundingBox().move(cursor.getX() + .5 - guard.getX(), cursor.getY() - guard.getY(), cursor.getZ() + .5 - guard.getZ()))) {
				best = cursor.immutable();
				// Prefer the lowest workable spot near the requested Y: keep
				// scanning a little for the original Y before committing.
				if (cursor.getY() >= base.getY()) {
					return best;
				}
			}
			cursor.move(0, 1, 0);
		}
		return best;
	}

	private static boolean isSpawnableSpot(ServerLevel level, BlockPos pos, int clearance) {
		if (!level.hasChunkAt(pos) || pos.getY() <= level.getMinY() || pos.getY() + clearance >= level.getMaxY()) return false;
		for (int dy = 0; dy < clearance; dy++) {
			if (!level.getBlockState(pos.above(dy)).getCollisionShape(level, pos.above(dy)).isEmpty()
					|| !level.getFluidState(pos.above(dy)).isEmpty()) {
				return false;
			}
		}
		BlockState floor = level.getBlockState(pos.below());
		return !floor.getCollisionShape(level, pos.below()).isEmpty();
	}

	// ------------------------------------------------------- blue skull hits

	/**
	 * The crisis damage bonus for one blue-skull entity hit, or 0 below the
	 * threshold. Called from {@code WitherSkullMixin}'s {@code @ModifyConstant}
	 * on the {@code ldc 8.0f} in {@code onHitEntity} (bytecode: exactly one
	 * 8.0f site, owner-is-living branch; the 5.0f sites are the owner-dead
	 * heal and the non-living branch and are left alone).
	 *
	 * <p>History (P1-新2, round-12 audit): the bonus used to be a second
	 * {@code hurtServer} call fired at HEAD, but the same tick's vanilla hit
	 * collides with the invulnerability window — {@code hurtServer} then only
	 * settles the {@code amount − lastHurt} overflow, so the bonus was a no-op
	 * at any reachable crisis and a full replacement of the 8.0 above the
	 * damage cap. Folding it into the constant settles everything in one hit:
	 * invulnerability-compatible, difficulty-scaled like vanilla's 8.0, and
	 * amplified by the freshly-applied 抗性降低 window as intended.
	 */
	public static float blueSkullEntityDamage() {
		double bonus = blueSkullBonusDamage(CrisisManager.get());
		return (float) (8.0 + bonus);
	}

	/**
	 * Called from the skull's entity-hit path before vanilla damage. Bytecode
	 * note: blue and black skulls deal the same entity damage in 26.2 (8.0
	 * before difficulty scaling when the owner is alive) — "dangerous" only
	 * changes ballistics and block breaking. The crisis bonus rides the same
	 * constant via {@code blueSkullEntityDamage}; this hook now only applies
	 * the short 抗性降低 (user ruling), peeling beacon resistance: the wither
	 * stays the crisis-side applicator of the same budget the sundering
	 * potion uses.
	 */
	public static void onSkullHit(net.minecraft.world.entity.projectile.hurtingprojectile.WitherSkull skull,
			LivingEntity victim) {
		if (!skull.isDangerous()) {
			return;
		}
		int ticks = blueSkullVulnerabilityTicks();
		if (ticks > 0) {
			victim.addEffect(new MobEffectInstance(ModEffects.holder(ModEffectIds.VULNERABILITY),
					ticks, 0, false, true), skull.getOwner());
		}
	}

	public static void forget(UUID witherId) {
		CHARGES.remove(witherId);
	}

	/**
	 * Read-only probe for the AI side: true while this wither is mid-charge.
	 * Blueprint v0.10 4.1 keeps the dash free of skull fire, and every wither
	 * skull is built inside {@code WitherBoss#performRangedAttack(IDDDZ)V}
	 * (the targeting attack and the idle shots both funnel through it), so
	 * {@code WitherBossMixin} asks this question there and cancels only that
	 * one call — the rest of the AI keeps running.
	 */
	public static boolean isCharging(WitherBoss wither) {
		return CHARGES.containsKey(wither.getUUID());
	}

	// ------------------------------------------------------------ arrow reflection

	/**
	 * Vanilla already makes an armored (sub-half-health) wither immune to
	 * arrows; this adds the reflection on top of that immunity. The arrow is
	 * mirrored back at its shooter with its original speed, and its owner is
	 * rewritten to the wither so the returning arrow can neither re-trigger
	 * this check nor be blocked by the wither's own immunity again.
	 *
	 * <p>Reflected slime arrows bouncing off a wall can hit the wither again
	 * and be reflected again; the round-4 bounce-speed threshold (below 0.15
	 * returns the arrow to its grounded state) guarantees that ping-pong
	 * converges, so this is a documented quirk, not a leak.
	 *
	 * @return true when the caller must cancel vanilla's hit handling
	 */
	public static boolean reflectArrow(net.minecraft.world.entity.projectile.arrow.AbstractArrow arrow,
			net.minecraft.world.entity.Entity hitEntity) {
		if (!(hitEntity instanceof WitherBoss wither) || arrow.level().isClientSide()
				|| !wither.isAlive() || !wither.isPowered() || arrow.getOwner() == null
				|| arrow.getOwner() == wither) {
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
		private final Vec3 direction;

		private ChargeState(int ticksLeft, Vec3 direction) {
			this.ticksLeft = ticksLeft;
			this.direction = direction;
		}
	}
}
