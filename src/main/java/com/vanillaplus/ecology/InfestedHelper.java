package com.vanillaplus.ecology;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.Collections;

/**
 * Infested possession and arthropod web-breaking behaviours.
 *
 * <p>Blueprint section 6.2:
 * <ul>
 *   <li>Silverfish can possess nearby hostile mobs, giving Infested.</li>
 *   <li>Arthropod swords clear Infested and webs.</li>
 * </ul>
 */
public final class InfestedHelper {
	private InfestedHelper() {
	}

	private static final Map<Silverfish, Integer> COOLDOWNS = Collections.synchronizedMap(new WeakHashMap<>());

	public static int getCooldown(Silverfish silverfish) {
		return COOLDOWNS.getOrDefault(silverfish, 0);
	}

	public static void setCooldown(Silverfish silverfish, int ticks) {
		COOLDOWNS.put(silverfish, ticks);
	}

	public static void tryPossess(Silverfish silverfish) {
		if (silverfish.level().isClientSide()) {
			return;
		}
		if (getCooldown(silverfish) > 0) {
			return;
		}

		ServerLevel level = (ServerLevel) silverfish.level();
		AABB area = new AABB(silverfish.blockPosition()).inflate(3.0);
		List<Monster> targets = level.getEntitiesOfClass(Monster.class, area,
				mob -> mob != silverfish && mob.isAlive() && !(mob instanceof Silverfish));

		if (!targets.isEmpty()) {
			LivingEntity target = targets.get(level.getRandom().nextInt(targets.size()));
			// addEffect answers false for effect-immune targets (bosses): the
			// silverfish must not be spent on a failed possession.
			if (target.addEffect(new MobEffectInstance(MobEffects.INFESTED, 6000, 0, false, true))) {
				silverfish.discard();
				return;
			}
		}

		// Try again after 5 seconds.
		setCooldown(silverfish, 100);
	}

	public static void clearInfested(LivingEntity target) {
		target.removeEffect(MobEffects.INFESTED);
	}

	public static void breakNearbyWebs(LivingEntity entity) {
		BlockPos.betweenClosed(
				entity.blockPosition().offset(-1, -1, -1),
				entity.blockPosition().offset(1, 1, 1)
		).forEach(pos -> {
			BlockState state = entity.level().getBlockState(pos);
			if (state.is(Blocks.COBWEB)) {
				entity.level().destroyBlock(pos, true, entity);
			}
		});
	}

	/**
	 * Blueprint 6.2 sweep web-breaking: clear every cobweb inside a swept region
	 * on the same tick, at no cost (no tool durability rules beyond vanilla's
	 * own block-break handling apply to cobwebs).
	 */
	public static void breakWebsInBox(Level level, AABB box, Entity source) {
		if (level.isClientSide()) {
			return;
		}
		BlockPos.betweenClosed(
				BlockPos.containing(box.minX, box.minY, box.minZ),
				BlockPos.containing(box.maxX, box.maxY, box.maxZ)
		).forEach(pos -> {
			if (level.getBlockState(pos).is(Blocks.COBWEB)) {
				level.destroyBlock(pos, true, source);
			}
		});
	}

	/** Blueprint 6.2: the web an entity is actually inside breaks on contact. */
	public static void breakTouchingWebs(LivingEntity entity) {
		AABB box = entity.getBoundingBox();
		BlockPos.betweenClosed(
				BlockPos.containing(box.minX, box.minY, box.minZ),
				BlockPos.containing(box.maxX, box.maxY, box.maxZ)
		).forEach(pos -> {
			if (entity.level().getBlockState(pos).is(Blocks.COBWEB)) {
				entity.level().destroyBlock(pos, true, entity);
			}
		});
	}
}
