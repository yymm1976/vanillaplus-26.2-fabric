package com.vanillaplus.crisis;

import com.mojang.serialization.Codec;
import net.minecraft.resources.Identifier;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Server-wide crisis value persisted in the overworld.
 */
public class CrisisSavedData extends SavedData {
	public static final Codec<CrisisSavedData> CODEC = Codec.DOUBLE
			.xmap(CrisisSavedData::new, data -> data.value)
			.fieldOf("crisis")
			.codec();

	public static final SavedDataType<CrisisSavedData> TYPE = new SavedDataType<>(
			Identifier.fromNamespaceAndPath("vanillaplus", "crisis"),
			CrisisSavedData::new,
			CODEC,
			DataFixTypes.LEVEL
	);

	public double value;

	public CrisisSavedData() {
		this(0.0);
	}

	public CrisisSavedData(double value) {
		this.value = value;
	}
}
