package com.vanillaplus.world;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * Containers whose loot table has been consumed by a real roll, per dimension.
 *
 * <p>The moment vanilla consumes a loot table ({@code unpackLootTable}) is the
 * one moment a structure treasure chest and a player-placed container are
 * distinguishable: player containers never roll loot, so they are never
 * recorded and a goat-horn reset can never touch them, whatever they hold.
 * Recorded containers inside a reset structure are re-armed even when the
 * player only partially emptied them (user ruling 2026-08-30).
 *
 * <p>The set is bounded like every other tracker here; a chest re-armed by a
 * reset leaves the set and re-enters it on the next open, so horn cycles work
 * forever.
 */
public class OpenedChestData extends SavedData {
	private static final int MAX_KEYS = 4096;

	public static final Codec<OpenedChestData> CODEC = Codec.list(BlockPos.CODEC)
			.xmap(OpenedChestData::new, data -> new ArrayList<>(data.positions))
			.fieldOf("opened_loot_containers")
			.codec();

	public static final SavedDataType<OpenedChestData> TYPE = new SavedDataType<>(
			Identifier.fromNamespaceAndPath("vanillaplus", "opened_loot_containers"),
			OpenedChestData::new,
			CODEC,
			DataFixTypes.LEVEL
	);

	private final LinkedHashSet<BlockPos> positions;

	public OpenedChestData() {
		this(new ArrayList<>());
	}

	public OpenedChestData(List<BlockPos> positions) {
		this.positions = new LinkedHashSet<>(positions);
	}

	public static void record(ServerLevel level, BlockPos pos) {
		OpenedChestData data = level.getDataStorage().computeIfAbsent(TYPE);
		if (data.positions.add(pos)) {
			data.setDirty();
		}
		while (data.positions.size() > MAX_KEYS) {
			data.positions.remove(data.positions.iterator().next());
			data.setDirty();
		}
	}

	/** Recorded containers inside the given structure box, oldest first. */
	public List<BlockPos> containedIn(BoundingBox box) {
		List<BlockPos> found = new ArrayList<>();
		for (BlockPos pos : positions) {
			if (box.isInside(pos)) {
				found.add(pos);
			}
		}
		return found;
	}

	public boolean contains(BlockPos pos) {
		return positions.contains(pos);
	}

	public void remove(BlockPos pos) {
		if (positions.remove(pos)) {
			setDirty();
		}
	}
}
