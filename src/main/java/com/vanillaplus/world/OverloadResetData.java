package com.vanillaplus.world;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;

/**
 * Containers whose next opening rolls double loot after an overload reset
 * (blueprint section 6.3).
 *
 * <p>Positions are written per chest and removed as soon as that chest is
 * opened, so the bonus can never leak into other loot rolls or persist past
 * the reset that granted it. The set is bounded: oldest markers are dropped if
 * a refresh ever writes more containers than fit.
 */
public class OverloadResetData extends SavedData {
	private static final int MAX_PENDING = 512;

	public static final Codec<OverloadResetData> CODEC = Codec.list(BlockPos.CODEC)
			.xmap(OverloadResetData::new, data -> new ArrayList<>(data.pending))
			.fieldOf("doubled_containers")
			.codec();

	public static final SavedDataType<OverloadResetData> TYPE = new SavedDataType<>(
			Identifier.fromNamespaceAndPath("vanillaplus", "overload_doubled"),
			OverloadResetData::new,
			CODEC,
			DataFixTypes.LEVEL
	);

	private final LinkedHashSet<BlockPos> pending;

	public OverloadResetData() {
		this(new ArrayList<>());
	}

	public OverloadResetData(Collection<BlockPos> positions) {
		this.pending = new LinkedHashSet<>(positions);
	}

	public boolean isPending(BlockPos pos) {
		return pending.contains(pos);
	}

	public void markDoubled(Collection<BlockPos> positions) {
		if (positions.isEmpty()) {
			return;
		}
		pending.addAll(positions);
		while (pending.size() > MAX_PENDING) {
			pending.remove(pending.iterator().next());
		}
		setDirty();
	}

	public void consume(BlockPos pos) {
		if (pending.remove(pos)) {
			setDirty();
		}
	}
}
