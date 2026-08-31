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
 * again. Refreshed positions leave the tracker and re-enter it on the next
 * open, so a horn cycle works forever.
 *
 * <p>Only chunks that are already loaded are visited, so a reset of a very
 * large structure covers its reachable part rather than force-loading the
 * whole thing; the rest of its recorded chests stay tracked for the next
 * reset.
 *
 * <p>The returned positions are the containers an overload reset doubles.
 */
public final class StructureChestRefresher {
	private StructureChestRefresher() {
	}

	private static final int MAX_CONTAINERS = 64;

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
			if (refilled.size() >= MAX_CONTAINERS) {
				break;
			}
			ChunkPos chunk = ChunkPos.containing(pos);
			LevelChunk levelChunk = level.getChunkSource().getChunkNow(chunk.x(), chunk.z());
			if (levelChunk == null) {
				continue;
			}
			if (!(levelChunk.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity container)) {
				// The container is gone (broken, replaced): forget the spot.
				opened.remove(pos);
				continue;
			}
			container.clearContent();
			container.setLootTable(pickTableFor(container, tables, level.getRandom()));
			container.setLootTableSeed(level.getRandom().nextLong());
			container.setChanged();
			refilled.add(pos);
			// Re-arming hands the chest a fresh table; the next open rolls and
			// records it again, so repeated resets keep working.
			opened.remove(pos);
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
		if (container instanceof net.minecraft.world.level.block.entity.DispenserBlockEntity) {
			List<ResourceKey<LootTable>> dispenserTables = tables.stream()
					.filter(table -> table.identifier().getPath().endsWith("dispenser"))
					.toList();
			if (!dispenserTables.isEmpty()) {
				return dispenserTables.get(random.nextInt(dispenserTables.size()));
			}
		}
		return tables.get(random.nextInt(tables.size()));
	}

	/** Every loot table id the reset maps to, for the self-test resolution check. */
	public static List<String> mappedLootTableIds() {
		return STRUCTURE_LOOT.values().stream().flatMap(List::stream).distinct().sorted().toList();
	}
}
