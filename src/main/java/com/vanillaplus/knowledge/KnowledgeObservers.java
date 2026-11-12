package com.vanillaplus.knowledge;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * "亲眼看见" for the knowledge line (design 6.3).
 *
 * <p>A witness is decided on the server: within 32 blocks, unobstructed, and
 * inside the player's current view cone. A player standing nearby but facing
 * away, behind a wall, or not meeting the real sight line gets nothing — and
 * because the server is the one looking down the ray, a client cannot claim to
 * have seen anything.
 */
public final class KnowledgeObservers {
	private KnowledgeObservers() {
	}

	/** 32 格 (design 3.2 / 3.5). */
	public static final double WITNESS_RANGE = 32.0;

	/**
	 * Cosine of the half-angle of the view cone. Vanilla's default vertical
	 * field of view is 70 degrees and the horizontal one is wider, so 60 degrees
	 * of half-angle accepts everyone actually looking at the target while still
	 * rejecting anyone with their back turned.
	 */
	private static final double VIEW_COS = Math.cos(Math.toRadians(60.0));

	/** Every player who really sees {@code target} from {@code range} blocks away. */
	public static List<ServerPlayer> witnesses(ServerLevel level, Vec3 target, double range) {
		AABB area = new AABB(target.x - range, target.y - range, target.z - range,
				target.x + range, target.y + range, target.z + range);
		List<ServerPlayer> result = new ArrayList<>(4);
		for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, area)) {
			if (!player.isAlive() || player.isSpectator()) {
				continue;
			}
			if (player.getEyePosition().distanceTo(target) > range) {
				continue;
			}
			if (!hasLineOfSight(level, player, target)) {
				continue;
			}
			if (!inView(player, target)) {
				continue;
			}
			result.add(player);
		}
		return result;
	}

	/** A conversion that really happened: record it for each qualified witness. */
	public static void conversion(ServerLevel level, Entity converted, String reasonEvent) {
		Vec3 centre = converted.position().add(0.0, converted.getBbHeight() * 0.5, 0.0);
		for (ServerPlayer player : witnesses(level, centre, WITNESS_RANGE)) {
			KnowledgeManager.record(player, reasonEvent);
		}
	}

	/** 催发体吸收死亡经验 (design 3.5 留住余息). */
	public static void catalystAbsorbed(ServerLevel level, BlockPos catalyst, Entity dead) {
		Vec3 centre = new Vec3(catalyst.getX() + 0.5, catalyst.getY() + 0.5, catalyst.getZ() + 0.5);
		for (ServerPlayer player : level.players()) {
			if (!player.isAlive() || player.isSpectator() || player.getEyePosition().distanceTo(centre) > WITNESS_RANGE
					|| !inView(player, centre)) continue;
			BlockHitResult hit = level.clip(new ClipContext(player.getEyePosition(), centre,
					ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
			if (hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(catalyst)) {
				KnowledgeManager.record(player, KnowledgeIds.EVENT_CATALYST_ABSORB_SEEN);
			}
		}
	}

	/** 望远镜观察 (design 6.8): 64 blocks, unobstructed, in the lens. */
	public static boolean lookingAt(ServerLevel level, ServerPlayer player, Entity target, double range) {
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getViewVector(1).scale(range));
		var hit = target.getBoundingBox().inflate(.15).clip(eye, end);
		return hit.isPresent() && hasLineOfSight(level, player, hit.get());
	}

	private static boolean hasLineOfSight(ServerLevel level, ServerPlayer player, Vec3 target) {
		Vec3 eye = player.getEyePosition();
		BlockHitResult hit = level.clip(new ClipContext(eye, target, ClipContext.Block.COLLIDER,
				ClipContext.Fluid.NONE, player));
		// Only a real block in between counts as an obstruction.
		return hit.getType() == HitResult.Type.MISS;
	}

	private static boolean inView(ServerPlayer player, Vec3 target) {
		Vec3 direction = target.subtract(player.getEyePosition());
		if (direction.lengthSqr() < 1.0E-6) {
			return true;
		}
		return player.getViewVector(1.0f).normalize().dot(direction.normalize()) >= VIEW_COS;
	}
}
