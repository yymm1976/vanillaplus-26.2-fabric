package com.vanillaplus.world;

import com.mojang.serialization.Codec;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * Persistent record of structures that have already been reset once
 * (blueprint section 6.3: one reset per structure).
 *
 * <p>Entries identify a structure instance by its type plus the chunk its
 * start lives in. That pair is stable while pieces keep generating and unique
 * across neighbouring structures, so resetting one can never lock a different
 * one out the way distance matching did.
 */
public class StructureResetData extends SavedData {
	private static final int MAX_KEYS = 2048;

	public static final Codec<StructureResetData> CODEC = Codec.list(Codec.STRING)
			.xmap(StructureResetData::new, data -> new ArrayList<>(data.resetKeys))
			.fieldOf("reset_structures")
			.codec();

	public static final SavedDataType<StructureResetData> TYPE = new SavedDataType<>(
			Identifier.fromNamespaceAndPath("vanillaplus", "structure_resets"),
			StructureResetData::new,
			CODEC,
			DataFixTypes.LEVEL
	);

	private final LinkedHashSet<String> resetKeys;

	public StructureResetData() {
		this(new ArrayList<>());
	}

	public StructureResetData(List<String> keys) {
		this.resetKeys = new LinkedHashSet<>(keys);
	}

	public static String startKey(ResourceKey<Structure> structure, StructureStart start) {
		ChunkPos pos = start.getChunkPos();
		return structure.identifier() + "@" + pos.x() + "," + pos.z();
	}

	public boolean wasReset(String key) {
		return resetKeys.contains(key);
	}

	public void markReset(String key) {
		resetKeys.add(key);
		while (resetKeys.size() > MAX_KEYS) {
			resetKeys.remove(resetKeys.iterator().next());
		}
		setDirty();
	}
}
