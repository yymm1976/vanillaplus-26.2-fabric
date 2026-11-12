package com.vanillaplus.knowledge;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side capture of the events design 3 and 6 rely on: a real trial round,
 * a real raid participation, a conduit switched on by a player's own hands, and
 * a real structure entered.
 *
 * <p>Participation is decided from damage the player really dealt to this
 * event's own targets (design 7: "由玩家控制的投射物、驯服生物的伤害计给所属
 * 玩家"), and completion still requires the player to be online, in the same
 * dimension and inside the event area. Nothing here scans the whole world: the
 * only periodic work is the structure check, which runs once a second and only
 * after the player actually moved.
 */
public final class KnowledgeProgress {
	private KnowledgeProgress() {
	}

	/** 普通试炼以刷怪笼为中心 32 格（design 7）. */
	private static final double TRIAL_RANGE = 32.0;
	/** 结构检查间隔与"移动过才检查"的阈值. */
	private static final int STRUCTURE_CHECK_INTERVAL = 20;
	private static final double STRUCTURE_MOVE_SQR = 16.0 * 16.0;
	/** 安全阀：临时表只装活动中的试炼/劫掠，异常时整体清空而不是无限增长. */
	private static final int TRANSIENT_CAP = 8192;

	/** 生物实体 → 它所属的那座试炼刷怪笼. */
	private static final Map<String, String> TRIAL_MOBS = new ConcurrentHashMap<>();
	/** 试炼刷怪笼 → 对它目标造成过伤害的玩家. */
	private static final Map<String, Set<UUID>> TRIAL_DAMAGERS = new ConcurrentHashMap<>();
	/** 劫掠 → 对本次劫掠成员造成过伤害的玩家. */
	private static final Map<String, Set<UUID>> RAID_DAMAGERS = new ConcurrentHashMap<>();
	/** 潮涌核心框体放置记录（用于确定是谁激活的）. */
	private static final Map<String, Map<Long, FramePlacement>> CONDUIT_PLACEMENTS = new ConcurrentHashMap<>();
	/** 上次结构检查的位置. */
	private static final Map<UUID, net.minecraft.core.GlobalPos> STRUCTURE_CURSOR = new ConcurrentHashMap<>();

	private static long placementSequence;
	private record FramePlacement(UUID player, long tick, long sequence) {
	}

	public static void init() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register(KnowledgeProgress::afterDamage);
		// Capture fatal participation before Raider.die removes its raid association.
		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, damage) -> {
			afterDamage(entity, source, damage, damage, false);
			return true;
		});
		ServerLivingEntityEvents.AFTER_DEATH.register(KnowledgeProgress::afterDeath);
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			TRIAL_MOBS.clear(); TRIAL_DAMAGERS.clear(); RAID_DAMAGERS.clear();
			CONDUIT_PLACEMENTS.clear(); STRUCTURE_CURSOR.clear(); TelescopeObservation.clear();
			placementSequence = 0;
		});
		net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			if (handler.player != null) { STRUCTURE_CURSOR.remove(handler.player.getUUID()); TelescopeObservation.forget(handler.player.getUUID()); }
		});
	}

	// ------------------------------------------------------------------
	// 伤害归属（design 7）
	// ------------------------------------------------------------------

	private static void afterDamage(LivingEntity victim, DamageSource source, float baseDamage, float taken,
			boolean blockedByShield) {
		if (taken <= 0 || !(victim.level() instanceof ServerLevel level)) {
			return;
		}
		ServerPlayer attacker = attackerOf(source);
		if (attacker == null) {
			return;
		}

		String trial = TRIAL_MOBS.get(mobKey(level, victim.getUUID()));
		long trialPos = com.vanillaplus.util.EntityDataHelper.getTag(victim).getLongOr("vp_trial_spawner", Long.MIN_VALUE);
		if (trialPos != Long.MIN_VALUE) {
			var block = level.getBlockEntity(BlockPos.of(trialPos));
			if (!(block instanceof net.minecraft.world.level.block.entity.TrialSpawnerBlockEntity spawner)
					|| spawner.getState() != net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerState.ACTIVE
					|| !((com.vanillaplus.mixin.TrialSpawnerStateDataAccessor) spawner.getTrialSpawner().getStateData())
							.vanillaplus$currentMobs().contains(victim.getUUID())) {
				trial = null;
			} else if (trial == null) trial = trialKey(level, BlockPos.of(trialPos));
		}
		if (trial != null) {
			record(TRIAL_DAMAGERS, trial, attacker.getUUID());
			if (trialPos != Long.MIN_VALUE) {
				var data = com.vanillaplus.expansion.EcologyData.get(level);
				String key = "trial_hits_" + trialPos;
				var hits = data.values.getCompoundOrEmpty(key);
				hits.putBoolean(attacker.getUUID().toString(), true); data.values.put(key, hits); data.setDirty();
			}
		}
		if (victim instanceof Raider raider) {
			Raid raid = raider.getCurrentRaid();
			if (raid != null) {
				String key = raidKey(level, raid);
				record(RAID_DAMAGERS, key, attacker.getUUID());
				var data = com.vanillaplus.expansion.EcologyData.get(level);
				var hits = data.values.getCompoundOrEmpty("raid_hits_" + key);
				hits.putBoolean(attacker.getUUID().toString(), true);
				data.values.put("raid_hits_" + key, hits); data.setDirty();
			}
		}
		if (victim instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon
				|| victim instanceof net.minecraft.world.entity.monster.ElderGuardian) {
			var tag = com.vanillaplus.util.EntityDataHelper.getTag(victim);
			var participants = tag.getCompoundOrEmpty("vp_knowledge_participants");
			participants.putBoolean(attacker.getUUID().toString(), true);
			tag.put("vp_knowledge_participants", participants);
			com.vanillaplus.util.EntityDataHelper.setTag(victim, tag);
		}
	}

	private static void afterDeath(LivingEntity victim, DamageSource source) {
		if (!(victim.level() instanceof ServerLevel level)) return;
		// Fabric's nonlethal damage callback does not cover every fatal hit.
		afterDamage(victim, source, 1, 1, false);
		String event = null;
		if (victim instanceof net.minecraft.world.entity.monster.ElderGuardian
				&& level.structureManager().getStructureWithPieceAt(victim.blockPosition(),
					h -> h.is(net.minecraft.world.level.levelgen.structure.BuiltinStructures.OCEAN_MONUMENT)).isValid())
			event = KnowledgeIds.EVENT_MONUMENT_GUARDIAN_KILL;
		if (event == null) return;
		var participants = com.vanillaplus.util.EntityDataHelper.getTag(victim).getCompoundOrEmpty("vp_knowledge_participants");
		ServerPlayer last = attackerOf(source);
		if (last != null) participants.putBoolean(last.getUUID().toString(), true);
		creditBoss(level, victim, participants, event);
	}

	/** The dragon's killing blow starts an animation; completion happens at the arena's final callback. */
	public static void onDragonKilled(net.minecraft.world.entity.boss.enderdragon.EnderDragon dragon) {
		if (!(dragon.level() instanceof ServerLevel level)) return;
		var participants = com.vanillaplus.util.EntityDataHelper.getTag(dragon).getCompoundOrEmpty("vp_knowledge_participants");
		creditBoss(level, dragon, participants, KnowledgeIds.EVENT_DRAGON_KILLED);
	}

	private static void creditBoss(ServerLevel level, LivingEntity victim, net.minecraft.nbt.CompoundTag participants, String event) {
		for (ServerPlayer player : level.players()) {
			if (player.isAlive() && !player.isSpectator() && player.distanceToSqr(victim) <= 128 * 128
					&& participants.getBooleanOr(player.getUUID().toString(), false))
				KnowledgeManager.record(player, event);
		}
	}

	/**
	 * The player a hit belongs to: directly for melee, through the owner for a
	 * tamed animal and through {@code DamageSource#getEntity} for a player-fired
	 * projectile (vanilla stores the shooter there, not the arrow).
	 */
	private static ServerPlayer attackerOf(DamageSource source) {
		Entity causing = source.getEntity();
		if (causing instanceof ServerPlayer player) {
			return player;
		}
		if (causing instanceof OwnableEntity ownable
				&& ownable.getOwner() instanceof ServerPlayer owner) {
			return owner;
		}
		Entity direct = source.getDirectEntity();
		if (direct instanceof OwnableEntity ownable
				&& ownable.getOwner() instanceof ServerPlayer owner) {
			return owner;
		}
		return null;
	}

	// ------------------------------------------------------------------
	// 普通试炼（design 3.5 / 7）
	// ------------------------------------------------------------------

	public static void registerTrialMob(ServerLevel level, BlockPos spawner, UUID mob) {
		if (TRIAL_MOBS.size() > TRANSIENT_CAP) {
			TRIAL_MOBS.clear();
		}
		TRIAL_MOBS.put(mobKey(level, mob), trialKey(level, spawner));
		Entity entity = level.getEntity(mob);
		if (entity != null) {
			var tag = com.vanillaplus.util.EntityDataHelper.getTag(entity);
			tag.putLong("vp_trial_spawner", spawner.asLong()); com.vanillaplus.util.EntityDataHelper.setTag(entity, tag);
		}
	}

	private static String mobKey(ServerLevel level, UUID mob) {
		return level.dimension().identifier() + "#" + mob;
	}

	private static String trialKey(ServerLevel level, BlockPos spawner) {
		return level.dimension().identifier() + ":" + spawner.asLong();
	}

	private static String raidKey(ServerLevel level, Raid raid) {
		var id = level.getRaids().getId(raid);
		return level.dimension().identifier() + ":" + (id.isPresent() ? "id" + id.getAsInt() : "c" + raid.getCenter().asLong());
	}

	private static void record(Map<String, Set<UUID>> table, String key, UUID player) {
		if (table.size() > TRANSIENT_CAP) {
			table.clear();
		}
		table.computeIfAbsent(key, ignored -> ConcurrentHashMap.newKeySet()).add(player);
	}

	/** Called when a trial spawner leaves its ACTIVE state: one round really finished. */
	public static void onTrialRoundComplete(ServerLevel level, BlockPos spawner) {
		finishTrialRound(level, spawner, true);
	}
	public static void finishTrialRound(ServerLevel level, BlockPos spawner, boolean reward) {
		String key = trialKey(level, spawner);
		Set<UUID> damagers = TRIAL_DAMAGERS.remove(key);
		var data = com.vanillaplus.expansion.EcologyData.get(level);
		String savedKey = "trial_hits_" + spawner.asLong();
		var saved = data.values.getCompoundOrEmpty(savedKey);
		data.values.remove(savedKey); data.setDirty();
		forgetTrialMobs(key);
		if (!reward) {
			return;
		}
		for (ServerPlayer player : level.players()) {
			if (!player.isAlive() || player.isSpectator()
					|| !saved.getBooleanOr(player.getUUID().toString(), false) && (damagers == null || !damagers.contains(player.getUUID()))) {
				continue;
			}
			if (player.blockPosition().distSqr(spawner) > TRIAL_RANGE * TRIAL_RANGE) {
				continue;
			}
			KnowledgeManager.record(player, KnowledgeIds.EVENT_TRIAL_COMPLETED);
		}
	}

	private static void forgetTrialMobs(String trialKey) {
		TRIAL_MOBS.entrySet().removeIf(entry -> entry.getValue().equals(trialKey));
	}

	/** Called the moment a raid is won. */
	public static void onRaidWon(ServerLevel level, Raid raid) {
		String key = raidKey(level, raid);
		Set<UUID> damagers = RAID_DAMAGERS.remove(key);
		var data = com.vanillaplus.expansion.EcologyData.get(level);
		var saved = data.values.getCompoundOrEmpty("raid_hits_" + key);
		forgetRaid(level, raid);
		// Only this raid's saved damage participation qualifies; an unrelated hero effect does not.
		for (ServerPlayer player : level.players()) {
			boolean participated = saved.getBooleanOr(player.getUUID().toString(), false)
					|| damagers != null && damagers.contains(player.getUUID());
			if (player.isAlive() && !player.isSpectator() && participated
					&& player.blockPosition().distSqr(raid.getCenter()) <= Raid.VALID_RAID_RADIUS_SQR) {
				KnowledgeManager.record(player, KnowledgeIds.EVENT_RAID_WON);
			}
		}
	}

	public static void forgetRaid(ServerLevel level, Raid raid) {
		String key = raidKey(level, raid);
		RAID_DAMAGERS.remove(key);
		var data = com.vanillaplus.expansion.EcologyData.get(level);
		if (data.values.contains("raid_hits_" + key)) {
			data.values.remove("raid_hits_" + key); data.setDirty();
		}
	}

	// ------------------------------------------------------------------
	// 随身潮涌（design 3.5 水中之眼）
	// ------------------------------------------------------------------

	public static void recordFramePlacement(ServerPlayer player, BlockPos pos) {
		var placements = CONDUIT_PLACEMENTS.computeIfAbsent(
				player.level().dimension().identifier().toString(), ignored -> new ConcurrentHashMap<>());
		long now = player.level().getGameTime();
		placements.values().removeIf(placement -> now - placement.tick() > 60);
		if (placements.size() >= TRANSIENT_CAP) placements.clear();
		placements.put(pos.asLong(), new FramePlacement(player.getUUID(), now, ++placementSequence));
	}

	/**
	 * A conduit really switched on. The player who placed the frame block that
	 * completed it within the last three seconds is credited — not whoever
	 * happens to stand closest afterwards.
	 */
	public static void onConduitActivated(ServerLevel level, BlockPos conduit) {
		Map<Long, FramePlacement> placements = CONDUIT_PLACEMENTS.get(level.dimension().identifier().toString());
		if (placements == null || placements.isEmpty()) {
			return;
		}
		long now = level.getGameTime();
		UUID activator = null;
		long best = Long.MIN_VALUE;
		for (BlockPos candidate : BlockPos.betweenClosed(conduit.offset(-2, -2, -2), conduit.offset(2, 2, 2))) {
			int dx = Math.abs(candidate.getX() - conduit.getX());
			int dy = Math.abs(candidate.getY() - conduit.getY());
			int dz = Math.abs(candidate.getZ() - conduit.getZ());
			boolean waterCell = dx <= 1 && dy <= 1 && dz <= 1;
			boolean frameCell = (dx == 0 || dy == 0 || dz == 0) && (dx == 2 || dy == 2 || dz == 2);
			if (!waterCell && !frameCell) continue;
			var frame = level.getBlockState(candidate);
			boolean validWater = waterCell && frame.getFluidState().is(net.minecraft.tags.FluidTags.WATER);
			boolean validFrame = frameCell && (frame.is(Blocks.PRISMARINE) || frame.is(Blocks.PRISMARINE_BRICKS)
					|| frame.is(Blocks.DARK_PRISMARINE) || frame.is(Blocks.SEA_LANTERN));
			if (!validWater && !validFrame && !candidate.equals(conduit)) continue;
			FramePlacement placement = placements.get(candidate.asLong());
			if (placement == null || now - placement.tick() > 60 || now < placement.tick()) {
				continue;
			}
			if (placement.sequence() > best) {
				best = placement.sequence();
				activator = placement.player();
			}
		}
		if (activator == null) {
			return;
		}
		ServerPlayer player = level.getServer().getPlayerList().getPlayer(activator);
		if (player != null && player.level() == level) {
			KnowledgeManager.record(player, KnowledgeIds.EVENT_CONDUIT_ACTIVATED);
		}
	}

	// ------------------------------------------------------------------
	// 真实结构到访（design 3.4 走过的地方）
	// ------------------------------------------------------------------

	/** Called once a second per player; only does work after the player moved. */
	public static void trackStructureVisit(ServerPlayer player) {
		if (!(player.level() instanceof ServerLevel level) || player.isSpectator()) {
			return;
		}
		BlockPos pos = player.blockPosition();
		var previous = STRUCTURE_CURSOR.get(player.getUUID());
		if (previous != null && previous.dimension().equals(level.dimension()) && previous.pos().equals(pos)) {
			return;
		}
		if (STRUCTURE_CURSOR.size() > TRANSIENT_CAP) {
			STRUCTURE_CURSOR.clear();
		}
		STRUCTURE_CURSOR.put(player.getUUID(), net.minecraft.core.GlobalPos.of(level.dimension(), pos.immutable()));

		var manager = level.structureManager();
		var registry = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		for (Map.Entry<Structure, it.unimi.dsi.fastutil.longs.LongSet> entry : manager.getAllStructuresAt(pos).entrySet()) {
			ResourceKey<Structure> key = registry.getResourceKey(entry.getKey()).orElse(null);
			if (key == null) {
				continue;
			}
			// 必须进入真实生成结构的边界 (design 3.4): a chunk merely referencing a
			// structure is not a visit, so each start is checked for containing the
			// player's own block position.
			boolean[] inside = {false};
			manager.fillStartsForStructure(entry.getKey(), entry.getValue(), start -> {
				if (start.isValid() && start.getBoundingBox().isInside(pos)) {
					inside[0] = true;
				}
			});
			if (!inside[0]) {
				continue;
			}
			var id = key.identifier();
			String kind = id.getNamespace().equals("minecraft") ? structureKind(id.getPath()) : id.toString();
			KnowledgeManager.record(player, KnowledgeIds.eventStructureVisit(kind));
			if (id.equals(net.minecraft.resources.Identifier.withDefaultNamespace("ancient_city"))) {
				// 留住余息的第一项：真的到过远古城市（design 3.5）。
				KnowledgeManager.record(player, KnowledgeIds.EVENT_ANCIENT_CITY);
			}
		}
	}

	/**
	 * "三种结构按不同种类计，重复进入同类的不同建筑只算一种": variants of one
	 * structure family collapse to that family.
	 */
	private static String structureKind(String path) {
		for (String family : List.of("village", "mineshaft", "ruined_portal", "ocean_ruin", "shipwreck",
				"desert_well", "nether_fossil")) {
			if (path.equals(family) || path.startsWith(family + "_")) {
				return family;
			}
		}
		return path;
	}

	// ------------------------------------------------------------------
    // 酿造归属随方块所在维度保存，玩家离线及区块重载不会丢失。
    public static void rememberBrewer(ServerLevel level, BlockPos stand, UUID player) {
        var data = com.vanillaplus.expansion.EcologyData.get(level);
        data.values.putString("brewer_" + stand.asLong(), player.toString());
        data.setDirty();
    }

    public static void forgetBrewer(ServerLevel level, BlockPos stand) {
        var data = com.vanillaplus.expansion.EcologyData.get(level);
        String key = "brewer_" + stand.asLong();
        if (data.values.contains(key)) { data.values.remove(key); data.setDirty(); }
    }

    public static void recordBrew(ServerLevel level, BlockPos stand) {
        var data = com.vanillaplus.expansion.EcologyData.get(level);
        String key = "brewer_" + stand.asLong();
        String owner = data.values.getStringOr(key, "");
        if (owner.isEmpty()) return;
        data.values.remove(key);
        data.setDirty();
        try { KnowledgeManager.record(level.getServer(), UUID.fromString(owner), KnowledgeIds.EVENT_OMINOUS_BREWED); }
        catch (IllegalArgumentException ignored) { }
    }
	/** Exposed so the structure check interval stays in one place. */
	public static int structureCheckInterval() {
		return STRUCTURE_CHECK_INTERVAL;
	}
}
