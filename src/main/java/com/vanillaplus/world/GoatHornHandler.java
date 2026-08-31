package com.vanillaplus.world;

import com.vanillaplus.crisis.CrisisEvent;
import com.vanillaplus.crisis.CrisisManager;
import com.vanillaplus.crisis.LeaderHelper;
import com.vanillaplus.item.ModItems;
import com.vanillaplus.unlock.UnlockManager;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Goat horn structure reset (blueprint section 6.3).
 *
 * <p>The horn works on a structure you are standing next to but not inside:
 * it clears the monsters in the reachable part of its bounding box, refills
 * the chests that were already opened, and an overload (rare horn) reset
 * additionally marks those chests for double loot and spawns a leader squad.
 * Each structure can be reset once, which is tracked per structure start.
 */
public final class GoatHornHandler {
	private GoatHornHandler() {
	}

	/** How far from a structure's bounding box the horn still counts as "next to" it. */
	private static final int MAX_DISTANCE = 64;
	private static final int LEADER_SQUAD_SIZE = 3;

	public static void init() {
		UseItemCallback.EVENT.register((Player player, Level world, InteractionHand hand) -> {
			if (world.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
				return InteractionResult.PASS;
			}
			ItemStack stack = player.getItemInHand(hand);
			if (!stack.is(Items.GOAT_HORN) && !stack.is(ModItems.RARE_GOAT_HORN)) {
				return InteractionResult.PASS;
			}
			boolean overload = stack.is(ModItems.RARE_GOAT_HORN);
			// Blueprint 4.2: the overload reset is a 【结束了。】 reward. The regular
			// reset stays open to any goat horn.
			if (overload && !UnlockManager.hasVanillaAdvancement(serverPlayer, "end/kill_dragon")) {
				return InteractionResult.PASS;
			}

			ServerLevel level = serverPlayer.level();
			BlockPos playerPos = serverPlayer.blockPosition();
			NearbyStructure nearby = findNearbyStructure(level, playerPos);
			if (nearby == null) {
				return InteractionResult.PASS;
			}

			StructureResetData resetData = level.getDataStorage().computeIfAbsent(StructureResetData.TYPE);
			if (resetData.wasReset(nearby.resetKey())) {
				return InteractionResult.PASS;
			}

			List<Monster> monsters = level.getEntitiesOfClass(Monster.class, nearby.monsterArea(), Entity::isAlive);
			if (overload && !monsters.isEmpty()) {
				// Overload reset requires the structure to be clear of monsters.
				return InteractionResult.PASS;
			}

			for (Monster monster : monsters) {
				monster.discard();
			}

			List<BlockPos> refilled = StructureChestRefresher.refresh(level, nearby.start());

			if (overload) {
				level.getDataStorage().computeIfAbsent(OverloadResetData.TYPE).markDoubled(refilled);
				spawnLeaderSquad(level, serverPlayer);
			}

			resetData.markReset(nearby.resetKey());
			CrisisManager.onEvent(CrisisEvent.STRUCTURE_RESET);
			stack.shrink(1);
			return InteractionResult.SUCCESS;
		});
	}

	/**
	 * A structure the player is outside of but close to: found through the
	 * references of the player's own chunk, so it does not depend on the
	 * player's height, which horizontal sampling at ground level did.
	 */
	private static NearbyStructure findNearbyStructure(ServerLevel level, BlockPos playerPos) {
		StructureManager manager = level.structureManager();
		Map<Structure, LongSet> references = manager.getAllStructuresAt(playerPos);
		if (references.isEmpty()) {
			return null;
		}

		List<NearbyStructure> candidates = new ArrayList<>();
		for (Map.Entry<Structure, LongSet> entry : references.entrySet()) {
			Optional<ResourceKey<Structure>> key = level.registryAccess()
					.lookupOrThrow(Registries.STRUCTURE).getResourceKey(entry.getKey());
			if (key.isEmpty()) {
				continue;
			}
			ResourceKey<Structure> structureKey = key.get();
			manager.fillStartsForStructure(entry.getKey(), entry.getValue(), start -> {
				if (!start.isValid() || manager.structureHasPieceAt(playerPos, start)) {
					return;
				}
				BoundingBox box = start.getBoundingBox();
				if (!box.inflatedBy(MAX_DISTANCE).isInside(playerPos)) {
					return;
				}
				candidates.add(new NearbyStructure(structureKey, start,
						StructureResetData.startKey(structureKey, start), searchArea(box, playerPos)));
			});
		}

		NearbyStructure nearest = null;
		double nearestDistance = Double.MAX_VALUE;
		for (NearbyStructure candidate : candidates) {
			double distance = candidate.start().getBoundingBox().getCenter().distSqr(playerPos);
			if (distance < nearestDistance) {
				nearestDistance = distance;
				nearest = candidate;
			}
		}
		return nearest;
	}

	/**
	 * The part of the structure the reset reaches: its bounding box clipped to
	 * the neighbourhood of the player. Without the clip, a fortress or trial
	 * chamber bounding box would turn one horn use into a world-column scan.
	 */
	private static AABB searchArea(BoundingBox box, BlockPos playerPos) {
		int minX = Math.max(box.minX(), playerPos.getX() - MAX_DISTANCE);
		int minY = Math.max(box.minY(), playerPos.getY() - MAX_DISTANCE);
		int minZ = Math.max(box.minZ(), playerPos.getZ() - MAX_DISTANCE);
		int maxX = Math.min(box.maxX(), playerPos.getX() + MAX_DISTANCE);
		int maxY = Math.min(box.maxY(), playerPos.getY() + MAX_DISTANCE);
		int maxZ = Math.min(box.maxZ(), playerPos.getZ() + MAX_DISTANCE);
		return new AABB(minX, minY, minZ, maxX + 1.0, maxY + 1.0, maxZ + 1.0);
	}

	/**
	 * The overload squad spawns around the player, so it always lands in
	 * loaded terrain instead of a structure centre nobody has visited.
	 */
	private static void spawnLeaderSquad(ServerLevel level, ServerPlayer player) {
		BlockPos origin = player.blockPosition();
		for (int i = 0; i < LEADER_SQUAD_SIZE; i++) {
			Zombie zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.MOB_SUMMONED);
			if (zombie == null) {
				continue;
			}
			BlockPos pos = origin.offset(level.getRandom().nextInt(9) - 4, 0, level.getRandom().nextInt(9) - 4);
			zombie.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
			LeaderHelper.forceMakeLeader(zombie, level, i);
			level.addFreshEntity(zombie);
		}
	}

	private record NearbyStructure(ResourceKey<Structure> structure,
			StructureStart start,
			String resetKey,
			AABB monsterArea) {
	}
}
