package com.vanillaplus.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Physical chest refresh for goat-horn structure resets.
 *
 * <p>Which containers to re-arm is answered by {@link OpenedChestData}: a
 * container is remembered at the moment vanilla consumes its loot table,
 * because that is the one moment a structure treasure chest and a
 * player-placed container are distinguishable. Player containers never roll
 * loot, so they are never recorded and can never be wiped, whatever they
 * hold. Recorded containers inside the structure's bounding box are re-armed
 * whether or not the player emptied them (user ruling 2026-08-30): the
 * leftovers are cleared and a fresh table plus seed make the next open roll
 * again. Refreshed positions leave the tracker and re-enter it when that chest
 * is opened again; the tracker stays bounded, but the reset itself remains
 * once per structure (blueprint 6.3).
 *
 * <p>Callers only reach this method once the structure's whole bounding box is
 * a loaded chunk with entities loaded (the confirmed-reset menu holds loading
 * tickets for it, {@link StructureRitualLoading#ready}), so every recorded
 * chest inside the box is visited. The {@code getChunkNow} check below is kept
 * as a defensive guard: a position it ever skipped would simply keep its
 * tracker entry rather than being forgotten.
 *
 * <p>The returned positions are the containers an overload reset doubles.
 */
public final class StructureChestRefresher {
	private StructureChestRefresher() {
	}

	public static void refreshVehicles(ServerLevel level, StructureStart start, boolean overload) {
		var box = start.getBoundingBox();
		var area = new net.minecraft.world.phys.AABB(box.minX(), box.minY(), box.minZ(), box.maxX() + 1, box.maxY() + 1, box.maxZ() + 1);
		for (var cart : level.getEntitiesOfClass(net.minecraft.world.entity.vehicle.minecart.AbstractMinecartContainer.class, area)) {
			var tag = com.vanillaplus.util.EntityDataHelper.getTag(cart);
			String original = tag.getStringOr("vp_original_loot", "");
			if (cart.getContainerLootTable() == null) {
				if (original.isEmpty()) continue;
				cart.getItemStacks().clear();
				cart.setContainerLootTable(ResourceKey.create(Registries.LOOT_TABLE, net.minecraft.resources.Identifier.parse(original)));
				cart.setContainerLootTableSeed(level.getRandom().nextLong());
			}
			if (overload) {
				tag.putBoolean("vp_double_loot", true);
				com.vanillaplus.util.EntityDataHelper.setTag(cart, tag);
			}
		}
	}

	private static final Map<String, List<String>> STRUCTURE_LOOT = Map.ofEntries(
			Map.entry("desert_pyramid", List.of("minecraft:chests/desert_pyramid")),
			Map.entry("jungle_pyramid", List.of("minecraft:chests/jungle_temple", "minecraft:chests/jungle_temple_dispenser")),
			Map.entry("stronghold", List.of("minecraft:chests/stronghold_corridor", "minecraft:chests/stronghold_crossing", "minecraft:chests/stronghold_library")),
			Map.entry("mineshaft", List.of("minecraft:chests/abandoned_mineshaft")),
			Map.entry("mineshaft_mesa", List.of("minecraft:chests/abandoned_mineshaft")),
			Map.entry("pillager_outpost", List.of("minecraft:chests/pillager_outpost")),
			Map.entry("shipwreck", List.of("minecraft:chests/shipwreck_supply", "minecraft:chests/shipwreck_map", "minecraft:chests/shipwreck_treasure")),
			Map.entry("shipwreck_beached", List.of("minecraft:chests/shipwreck_supply", "minecraft:chests/shipwreck_map", "minecraft:chests/shipwreck_treasure")),
			Map.entry("ocean_ruin_cold", List.of("minecraft:chests/underwater_ruin_small", "minecraft:chests/underwater_ruin_big")),
			Map.entry("ocean_ruin_warm", List.of("minecraft:chests/underwater_ruin_small", "minecraft:chests/underwater_ruin_big")),
			Map.entry("buried_treasure", List.of("minecraft:chests/buried_treasure")),
			Map.entry("woodland_mansion", List.of("minecraft:chests/woodland_mansion")),
			Map.entry("fortress", List.of("minecraft:chests/nether_bridge")),
			Map.entry("bastion_remnant", List.of("minecraft:chests/bastion_treasure", "minecraft:chests/bastion_other", "minecraft:chests/bastion_bridge", "minecraft:chests/bastion_hoglin_stable")),
			Map.entry("end_city", List.of("minecraft:chests/end_city_treasure")),
			Map.entry("ancient_city", List.of("minecraft:chests/ancient_city", "minecraft:chests/ancient_city_ice_box")),
			// Round-6 coverage: every remaining vanilla structure that ships a
			// loot chest. Without an entry the horn reset still clears monsters,
			// consumes the horn and pays crisis, but silently never refills.
			// All ruined-portal variants share one chest table.
			Map.entry("igloo", List.of("minecraft:chests/igloo_chest")),
			Map.entry("ruined_portal", List.of("minecraft:chests/ruined_portal")),
			Map.entry("ruined_portal_desert", List.of("minecraft:chests/ruined_portal")),
			Map.entry("ruined_portal_jungle", List.of("minecraft:chests/ruined_portal")),
			Map.entry("ruined_portal_mountain", List.of("minecraft:chests/ruined_portal")),
			Map.entry("ruined_portal_nether", List.of("minecraft:chests/ruined_portal")),
			Map.entry("ruined_portal_ocean", List.of("minecraft:chests/ruined_portal")),
			Map.entry("ruined_portal_swamp", List.of("minecraft:chests/ruined_portal")),
			Map.entry("trial_chambers", List.of("minecraft:chests/trial_chambers/corridor", "minecraft:chests/trial_chambers/intersection", "minecraft:chests/trial_chambers/entrance", "minecraft:chests/trial_chambers/supply"))
	);

	public static List<BlockPos> refresh(ServerLevel level, StructureStart start) {
		List<BlockPos> refilled = new ArrayList<>();
		Optional<ResourceKey<Structure>> key = level.registryAccess().lookupOrThrow(Registries.STRUCTURE)
				.getResourceKey(start.getStructure());
		if (key.isEmpty()) {
			return refilled;
		}
		List<String> lootIds = STRUCTURE_LOOT.get(key.get().identifier().getPath());
		if (lootIds == null || lootIds.isEmpty()) {
			return refilled;
		}

		List<ResourceKey<LootTable>> tables = lootIds.stream()
				.map(id -> ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, net.minecraft.resources.Identifier.fromNamespaceAndPath(
						id.substring(0, id.indexOf(':')), id.substring(id.indexOf(':') + 1))))
				.toList();

		OpenedChestData opened = level.getDataStorage().computeIfAbsent(OpenedChestData.TYPE);
		for (BlockPos pos : opened.containedIn(start.getBoundingBox())) {
			ChunkPos chunk = ChunkPos.containing(pos);
			LevelChunk levelChunk = level.getChunkSource().getChunkNow(chunk.x(), chunk.z());
			if (levelChunk == null) {
				// Defensive only: the shipped entry points guarantee the whole
				// bounding box is loaded before this runs (see class doc). The
				// position stays tracked instead of being forgotten.
				continue;
			}
			if (!(levelChunk.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity container)) {
				// The container is gone (broken, replaced): forget the spot.
				opened.remove(pos);
				continue;
			}
			container.clearContent();
			String original = com.vanillaplus.expansion.EcologyData.get(level).values.getStringOr("loot_" + pos.asLong(), "");
			container.setLootTable(original.isEmpty() ? pickTableFor(container, tables, level.getRandom())
					: ResourceKey.create(Registries.LOOT_TABLE, net.minecraft.resources.Identifier.parse(original)));
			container.setLootTableSeed(level.getRandom().nextLong());
			container.setChanged();
			refilled.add(pos);
			// Re-arming hands the chest a fresh table and drops it from the
			// tracker; the next open rolls and records it again.
			opened.remove(pos);
		}
		// Unopened generated containers also belong to an overload's doubled reward.
		var box = start.getBoundingBox();
		for (int x = box.minX() >> 4; x <= box.maxX() >> 4; x++) {
			for (int z = box.minZ() >> 4; z <= box.maxZ() >> 4; z++) {
				var chunk = level.getChunkSource().getChunkNow(x, z);
				if (chunk == null) continue;
				for (var block : chunk.getBlockEntities().values()) {
					if (box.isInside(block.getBlockPos()) && block instanceof RandomizableContainerBlockEntity container
							&& container.getLootTable() != null && !refilled.contains(block.getBlockPos())) refilled.add(block.getBlockPos());
				}
			}
		}
		return refilled;
	}

	/**
	 * Picks the loot table a re-armed container rolls on. A dispenser (9 slots)
	 * must not draw a chest table (27 slots): vanilla {@code fill} silently
	 * drops whatever no longer fits, so that mismatch would shrink the loot —
	 * in the jungle temple, the only vanilla structure with a dispenser table,
	 * the dispenser could roll the far richer chest table.
	 */
	public static ResourceKey<LootTable> pickTableFor(RandomizableContainerBlockEntity container,
			List<ResourceKey<LootTable>> tables, net.minecraft.util.RandomSource random) {
		boolean dispenser = container instanceof net.minecraft.world.level.block.entity.DispenserBlockEntity;
		List<ResourceKey<LootTable>> matchingTables = tables.stream()
				.filter(table -> table.identifier().getPath().endsWith("dispenser") == dispenser)
				.toList();
		if (!matchingTables.isEmpty()) {
			return matchingTables.get(random.nextInt(matchingTables.size()));
		}
		return tables.get(random.nextInt(tables.size()));
	}

	/** Every loot table id the reset maps to, for the self-test resolution check. */
	public static List<String> mappedLootTableIds() {
		return STRUCTURE_LOOT.values().stream().flatMap(List::stream).distinct().sorted().toList();
	}
}
