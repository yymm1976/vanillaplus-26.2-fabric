package com.vanillaplus.world;

import com.vanillaplus.crisis.CrisisEvent;
import com.vanillaplus.crisis.CrisisManager;
import com.vanillaplus.crisis.LeaderHelper;
import com.vanillaplus.expansion.OceanRelic;
import com.vanillaplus.item.ModItems;
import com.vanillaplus.knowledge.KnowledgeIds;
import com.vanillaplus.knowledge.KnowledgeManager;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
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

public final class GoatHornHandler {
	private GoatHornHandler() {
	}

	/** How far from a structure's bounding box the horn still counts as "next to" it. */
	private static final int MAX_DISTANCE = 64;
	private static final int LEADER_SQUAD_SIZE = 3;

	public static void init() {
		// Loading bookkeeping is per level instance; a restarted world must not
		// inherit ticket counts from the previous session.
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> StructureRitualLoading.clear());
		UseItemCallback.EVENT.register((Player player, Level world, InteractionHand hand) -> {
			if (world.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
				return InteractionResult.PASS;
			}
			if (!isHorn(player.getItemInHand(hand))) {
				return InteractionResult.PASS;
			}
			// 普通使用只吹奏：不消费、不重置（design 5）。Vanilla keeps playing
			// the instrument because this handler passes.
			if (!serverPlayer.isShiftKeyDown()) {
				return InteractionResult.PASS;
			}
			List<Integer> available = availableRituals(serverPlayer, hand);
			if (available.isEmpty()) {
				return InteractionResult.PASS;
			}
			openChooser(serverPlayer, available, hand);
			return InteractionResult.SUCCESS;
		});
	}

	private static boolean isHorn(ItemStack stack) {
		return stack.is(Items.GOAT_HORN) || stack.is(ModItems.RARE_GOAT_HORN);
	}

	/** The horn a player is holding right now, or {@code null}. */
	private static ItemStack heldHorn(ServerPlayer player) {
		ItemStack main = player.getMainHandItem();
		if (isHorn(main)) {
			return main;
		}
		ItemStack off = player.getOffhandItem();
		return isHorn(off) ? off : null;
	}

	/**
	 * 只列出当前知识与环境都允许执行的仪式（design 5）. Knowledge decides the
	 * first two, the environment decides all three, and the two resets share the
	 * single "this structure was already reset" record.
	 */
	public static List<Integer> availableRituals(ServerPlayer player) {
		return availableRituals(player, isHorn(player.getMainHandItem()) ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
	}

	public static List<Integer> availableRituals(ServerPlayer player, InteractionHand hand) {
		List<Integer> result = new ArrayList<>(3);
		if (!(player.level() instanceof ServerLevel level)) {
			return result;
		}
		ItemStack horn = player.getItemInHand(hand);
		if (!isHorn(horn)) {
			return result;
		}
		boolean screaming = horn.is(ModItems.RARE_GOAT_HORN) || isScreaming(horn);
		boolean regularReset = KnowledgeManager.hasPermission(player, KnowledgeIds.PERM_REGULAR_RESET);
		boolean overloadReset = KnowledgeManager.hasPermission(player, KnowledgeIds.PERM_OVERLOAD_RESET)
				&& horn.is(ModItems.RARE_GOAT_HORN);
		if (regularReset || overloadReset) {
			NearbyStructure nearby = findNearbyStructure(level, player.blockPosition());
			if (nearby != null
					&& !level.getDataStorage().computeIfAbsent(StructureResetData.TYPE).wasReset(nearby.resetKey())) {
				if (regularReset) {
					result.add(RitualData.REGULAR);
				}
				if (overloadReset && level.getEntitiesOfClass(Mob.class, nearby.monsterArea(),
						mob -> mob instanceof Enemy && mob.isAlive()).isEmpty()) {
					result.add(RitualData.OVERLOAD);
				}
			}
		}
		if (screaming && KnowledgeManager.hasPermission(player, KnowledgeIds.PERM_TEMPLE_RITUAL)
				&& OceanRelic.templeAwakeable(level, player)) {
			result.add(RitualData.TEMPLE);
		}
		return result;
	}

	private static boolean isScreaming(ItemStack horn) {
		var instrument = horn.get(net.minecraft.core.component.DataComponents.INSTRUMENT);
		return instrument != null && instrument.instrument().unwrapKey()
				.map(key -> java.util.Set.of("admire_goat_horn", "call_goat_horn", "yearn_goat_horn",
						"dream_goat_horn").contains(key.identifier().getPath()))
				.orElse(false);
	}

	public record Target(String key, BlockPos pos) { }

	/** The exact object the confirmation applies to, independently of the player's later position. */
	public static Target target(ServerPlayer player, int ritual) {
		if (!(player.level() instanceof ServerLevel level)) return null;
		if (ritual == RitualData.TEMPLE) {
			var target = OceanRelic.templeTarget(level, player);
			return target == null ? null : new Target(target.key() + ":" + target.conduit().asLong(), target.conduit());
		}
		NearbyStructure nearby = findNearbyStructure(level, player.blockPosition());
		return nearby == null ? null : new Target(nearby.resetKey(), nearby.start().getBoundingBox().getCenter());
	}

	private static void openChooser(ServerPlayer player, List<Integer> rituals, InteractionHand hand) {
		List<Target> targets = rituals.stream().map(ritual -> target(player, ritual)).toList();
		if (targets.stream().anyMatch(java.util.Objects::isNull)) return;
		RitualData data = new RitualData(rituals, targets.stream().map(target ->
				target.pos().getX() + ", " + target.pos().getY() + ", " + target.pos().getZ()).toList());
		MenuProvider provider = new net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider<RitualData>() {
			@Override
			public net.minecraft.world.inventory.AbstractContainerMenu createMenu(int id,
					net.minecraft.world.entity.player.Inventory inventory,
					net.minecraft.world.entity.player.Player menuPlayer) {
				return new RitualMenu(id, inventory, data, hand, targets.stream().map(Target::key).toList());
			}

			@Override
			public RitualData getScreenOpeningData(ServerPlayer who) {
				return data;
			}

			@Override
			public net.minecraft.network.chat.Component getDisplayName() {
				return net.minecraft.network.chat.Component.translatable("vanillaplus.ritual.title");
			}
		};
		player.openMenu(provider);
	}

	/**
	 * Runs one chosen ritual, re-reading every condition first. A ritual whose
	 * conditions no longer hold does nothing at all: no horn is consumed, no
	 * structure is touched, and no reason is printed (design 5 and ruling A5).
	 */
	public static boolean performRitual(ServerPlayer player, int ritual) {
		return performRitual(player, ritual, isHorn(player.getMainHandItem()) ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
	}

	public static boolean performRitual(ServerPlayer player, int ritual, InteractionHand hand) {
		if (!(player.level() instanceof ServerLevel level) || !player.isAlive() || player.isSpectator()
				|| !isHorn(player.getItemInHand(hand)) || !availableRituals(player, hand).contains(ritual)) {
			return false;
		}
		return switch (ritual) {
			case RitualData.REGULAR -> resetStructure(player, level, false, hand);
			case RitualData.OVERLOAD -> resetStructure(player, level, true, hand);
			case RitualData.TEMPLE -> OceanRelic.wakeTemple(player, player.getItemInHand(hand));
			default -> false;
		};
	}

	/**
	 * Resolves the structure a confirmed refresh ritual targets and returns the
	 * box whose chunks have to be loaded before it may run (or {@code null}
	 * when the target no longer matches the one the player chose). Called once
	 * from the menu when the player confirms, so its chunk range can be held by
	 * temporary loading tickets instead of a synchronous load.
	 */
	public static BoundingBox prepareReset(ServerPlayer player, int ritual, InteractionHand hand, String targetKey) {
		if (ritual != RitualData.REGULAR && ritual != RitualData.OVERLOAD) {
			return null;
		}
		if (!(player.level() instanceof ServerLevel level) || !player.isAlive() || player.isSpectator()
				|| !isHorn(player.getItemInHand(hand)) || !availableRituals(player, hand).contains(ritual)) {
			return null;
		}
		NearbyStructure nearby = findNearbyStructure(level, player.blockPosition());
		if (nearby == null || !nearby.resetKey().equals(targetKey)) {
			return null;
		}
		return nearby.start().getBoundingBox();
	}

	/**
	 * Cheap "the player still stands beside that structure" test for the wait
	 * between confirmation and execution. It applies the same rule
	 * {@link #findNearbyStructure} does, against the already resolved box, so a
	 * player who walks away stops a load in progress without any world scan.
	 */
	public static boolean stillByTargetStructure(ServerPlayer player, BoundingBox box) {
		if (box == null) {
			return false;
		}
		BlockPos pos = player.blockPosition();
		return !box.isInside(pos) && box.inflatedBy(MAX_DISTANCE).isInside(pos);
	}

	/**
	 * The structure reset itself, unchanged except for its opening conditions:
	 * the player must hold the matching knowledge, stand outside the structure,
	 * and — for an overload — have cleared it of monsters. Both resets share the
	 * same "once per structure" record, and only a real success consumes a horn.
	 */
	private static boolean resetStructure(ServerPlayer player, ServerLevel level, boolean overload, InteractionHand hand) {
		if (overload) {
			if (!KnowledgeManager.hasPermission(player, KnowledgeIds.PERM_OVERLOAD_RESET)) {
				return false;
			}
		} else if (!KnowledgeManager.hasPermission(player, KnowledgeIds.PERM_REGULAR_RESET)) {
			return false;
		}
		ItemStack horn = player.getItemInHand(hand);
		if (!isHorn(horn) || (overload && !horn.is(ModItems.RARE_GOAT_HORN))) {
			return false;
		}

		BlockPos playerPos = player.blockPosition();
		NearbyStructure nearby = findNearbyStructure(level, playerPos);
		if (nearby == null) {
			return false;
		}

		StructureResetData resetData = level.getDataStorage().computeIfAbsent(StructureResetData.TYPE);
		if (resetData.wasReset(nearby.resetKey())) {
			return false;
		}
		// The once-only decision covers the complete structure, including its far rooms.
		BoundingBox bounds = nearby.start().getBoundingBox();
		// Readiness only: the confirmed-reset menu already holds loading tickets
		// for exactly this box and waited for it. Force-loading here would stall
		// the server thread and could not satisfy the entity half of the check
		// in the same tick, so a reset that is not ready simply does nothing.
		if (!StructureRitualLoading.ready(level, bounds)) {
			return false;
		}

		List<Mob> monsters = level.getEntitiesOfClass(Mob.class, nearby.monsterArea(), mob -> mob instanceof Enemy && mob.isAlive());
		if (overload && !monsters.isEmpty()) {
			// Overload reset requires the structure to be clear of monsters.
			return false;
		}
		List<Monster> defenders = prepareDefenders(level, nearby, overload);
		if (defenders.isEmpty() || overload && defenders.size() < LEADER_SQUAD_SIZE) {
			return false;
		}

		for (Mob monster : monsters) {
			monster.discard();
		}

		List<BlockPos> refilled = StructureChestRefresher.refresh(level, nearby.start());
		StructureChestRefresher.refreshVehicles(level, nearby.start(), overload);

		if (overload) {
			level.getDataStorage().computeIfAbsent(OverloadResetData.TYPE).markDoubled(refilled);
		}
		for (Monster defender : defenders) level.addFreshEntity(defender);

		resetData.markReset(nearby.resetKey());
		CrisisManager.onEvent(CrisisEvent.STRUCTURE_RESET);
		horn.shrink(1);
		return true;
	}

	/**
	 * A structure the player is outside of but close to: found through the
	 * references of the player's own chunk, so it does not depend on the
	 * player's height, which horizontal sampling at ground level did.
	 */
	private static NearbyStructure findNearbyStructure(ServerLevel level, BlockPos playerPos) {
		StructureManager manager = level.structureManager();
		Map<Structure, LongSet> references = new java.util.HashMap<>();
		for (int x = -MAX_DISTANCE; x <= MAX_DISTANCE; x += 16) {
			for (int z = -MAX_DISTANCE; z <= MAX_DISTANCE; z += 16) {
				BlockPos sample = playerPos.offset(x, 0, z);
				if (!level.hasChunkAt(sample)) continue;
				manager.getAllStructuresAt(sample).forEach((structure, starts) ->
						references.computeIfAbsent(structure, ignored -> new it.unimi.dsi.fastutil.longs.LongOpenHashSet()).addAll(starts));
			}
		}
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
				if (!start.isValid() || start.getBoundingBox().isInside(playerPos)) {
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
	 * The area the reset reaches: the structure's whole bounding box with a
	 * one-block margin, not a player-local clip. The once-only decision covers
	 * the complete structure, and the confirmed-reset path holds loading
	 * tickets for every chunk of it before the reset runs.
	 */
	private static AABB searchArea(BoundingBox box, BlockPos playerPos) {
		return new AABB(box.minX(), box.minY(), box.minZ(), box.maxX() + 1.0, box.maxY() + 1.0, box.maxZ() + 1.0);
	}

	/**
	 * The overload squad spawns around the player, so it always lands in
	 * loaded terrain instead of a structure centre nobody has visited.
	 */
	private static List<Monster> prepareDefenders(ServerLevel level, NearbyStructure nearby, boolean overload) {
		List<Monster> result = new ArrayList<>();
		var pieces = nearby.start().getPieces();
		if (pieces.isEmpty()) return result;
		int count = overload ? LEADER_SQUAD_SIZE : 3 + (int) Math.min(5, CrisisManager.get() / 20);
		for (int i = 0; i < count; i++) {
			Monster mob = switch (nearby.structure().identifier().getPath()) {
				case "fortress" -> EntityTypes.WITHER_SKELETON.create(level, EntitySpawnReason.MOB_SUMMONED);
				case "pillager_outpost", "woodland_mansion" -> EntityTypes.VINDICATOR.create(level, EntitySpawnReason.MOB_SUMMONED);
				default -> EntityTypes.ZOMBIE.create(level, EntitySpawnReason.MOB_SUMMONED);
			};
			if (mob == null) continue;
			boolean placed = false;
			for (int attempt = 0; attempt < 256 && !placed; attempt++) {
				BoundingBox box = pieces.get(level.getRandom().nextInt(pieces.size())).getBoundingBox();
				int x = box.minX() + level.getRandom().nextInt(box.maxX() - box.minX() + 1);
				int z = box.minZ() + level.getRandom().nextInt(box.maxZ() - box.minZ() + 1);
				for (int y = box.minY(); y <= box.maxY(); y++) {
					BlockPos pos = new BlockPos(x, y, z);
					if (!level.getBlockState(pos.below()).isSolid() || !level.getFluidState(pos).isEmpty()) continue;
					mob.setPos(x + .5, y, z + .5);
					if (level.noCollision(mob) && result.stream().noneMatch(other -> other.getBoundingBox().intersects(mob.getBoundingBox()))) {
						placed = true; break;
					}
				}
			}
			if (!placed) continue;
			mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), EntitySpawnReason.MOB_SUMMONED, null);
			com.vanillaplus.util.EntityDataHelper.putBoolean(mob, "vp_spawn_equipment", false);
			WorldEventHandler.applyEquipment(mob, level, overload ? 1000.0 : CrisisManager.get());
			if (overload) LeaderHelper.forceMakeLeader(mob, level, i % 3);
			else LeaderHelper.tryMakeLeader(mob, level, EntitySpawnReason.NATURAL);
			mob.setPersistenceRequired();
			result.add(mob);
		}
		return result;
	}

	private record NearbyStructure(ResourceKey<Structure> structure,
			StructureStart start,
			String resetKey,
			AABB monsterArea) {
	}
}
