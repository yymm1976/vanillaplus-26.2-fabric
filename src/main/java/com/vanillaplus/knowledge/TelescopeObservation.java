package com.vanillaplus.knowledge;

import com.vanillaplus.util.EntityDataHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 望远镜观察 (design 6.8 and section 8).
 *
 * <p>Holding a spyglass on one of the initial subjects for a continuous three
 * seconds — 64 blocks away at most, unobstructed and inside the lens — updates
 * the knowledge record and the related preview and nothing else: no crosshair
 * text, no crisis number, and never a whole group of abilities at once.
 *
 * <p>Lowering the spyglass or switching subject restarts the count. The whole
 * decision is server-side, so a client cannot report "I looked".
 */
public final class TelescopeObservation {
	private TelescopeObservation() {
	}

	private static final double RANGE = 64.0;
	/** Every tick must still point at the same visible subject. */
	private static final int SAMPLE_INTERVAL = 1;
	private static final int TRANSIENT_CAP = 4096;

	private static final Map<UUID, Watch> WATCHING = new ConcurrentHashMap<>();

	private record Watch(UUID entity, String dimension, long began, long last) {
	}
	public static void forget(UUID player) { WATCHING.remove(player); }
	public static void clear() { WATCHING.clear(); }

	public static void tick(ServerPlayer player) {
		if (!isWatching(player)) {
			WATCHING.remove(player.getUUID());
			return;
		}
		if (player.tickCount % SAMPLE_INTERVAL != 0 || !(player.level() instanceof ServerLevel level)) {
			return;
		}
		Entity target = subject(level, player);
		if (target == null) {
			WATCHING.remove(player.getUUID());
			return;
		}
		Watch previous = WATCHING.get(player.getUUID());
		long now = level.getGameTime();
		String dimension = level.dimension().identifier().toString();
		long began = previous != null && previous.entity().equals(target.getUUID())
				&& previous.dimension().equals(dimension) && now - previous.last() == SAMPLE_INTERVAL ? previous.began() : now;
		if (now - began < 60) {
			if (WATCHING.size() > TRANSIENT_CAP) {
				WATCHING.clear();
			}
			WATCHING.put(player.getUUID(), new Watch(target.getUUID(), dimension, began, now));
			return;
		}
		WATCHING.remove(player.getUUID());
		observed(player, target);
	}

	private static boolean isWatching(ServerPlayer player) {
		ItemStack using = player.getUseItem();
		return player.isAlive() && !player.isSpectator() && player.isUsingItem() && using.is(Items.SPYGLASS);
	}

	/** The nearest initial subject in the lens, or {@code null}. */
	private static Entity subject(ServerLevel level, ServerPlayer player) {
		var eye = player.getEyePosition();
		var end = eye.add(player.getViewVector(1).scale(RANGE));
		var blockHit = level.clip(new net.minecraft.world.level.ClipContext(eye, end,
				net.minecraft.world.level.ClipContext.Block.COLLIDER,
				net.minecraft.world.level.ClipContext.Fluid.NONE, player));
		end = blockHit.getLocation();
		var area = new net.minecraft.world.phys.AABB(eye, end).inflate(1);
		Entity nearest = null;
		double nearestDistance = eye.distanceToSqr(end);
		for (Entity candidate : level.getEntities(player, area, e -> e.isAlive() && e.isPickable())) {
			var intersection = candidate.getBoundingBox().inflate(candidate.getPickRadius()).clip(eye, end);
			if (intersection.isEmpty()) continue;
			double distance = eye.distanceToSqr(intersection.get());
			if (distance < nearestDistance) {
				nearestDistance = distance;
				nearest = candidate;
			}
		}
		return nearest != null && isSubject(nearest) ? nearest : null;
	}

	/**
	 * Initial subjects are redstone, gold and emerald leaders plus the awakened guardian.
	 */
	private static boolean isSubject(Entity entity) {
		if (!entity.isAlive()) {
			return false;
		}
		if (entity instanceof Mob && EntityDataHelper.getBoolean(entity, "vanillaplus_leader", false))
			return true;
		return entity instanceof ElderGuardian && com.vanillaplus.expansion.OceanRelic.awakened(entity);
	}

	/** Reveals the adjacent node's preview; never completes anything. */
	private static void observed(ServerPlayer player, Entity target) {
		String node = adjacentNode(target);
		if (node != null) {
			KnowledgeManager.grantPreview(player, node);
		}
		KnowledgeManager.record(player, observedEvent(target));
	}

	private static String adjacentNode(Entity target) {
		if (target instanceof ElderGuardian guardian && EntityDataHelper.getBoolean(guardian, "vp_ocean_relic", false)) {
			return "abyss/temple";
		}
		return switch (EntityDataHelper.getInt(target, "vanillaplus_leader_type", -1)) {
			case 0 -> "enchant/motion";
			case 1 -> "acoustics/bulwark";
			case 2 -> "settlement/village";
			default -> null;
		};
	}

	private static String observedEvent(Entity target) {
		return target instanceof ElderGuardian && com.vanillaplus.expansion.OceanRelic.awakened(target)
				? "observation/relic_guardian"
				: "observation/leader/" + EntityDataHelper.getInt(target, "vanillaplus_leader_type", -1);
	}
}
