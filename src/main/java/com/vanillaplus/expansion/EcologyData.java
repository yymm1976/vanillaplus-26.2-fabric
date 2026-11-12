package com.vanillaplus.expansion;

import com.mojang.serialization.Codec;
import com.vanillaplus.VanillaPlusMod;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Per-dimension escrow and liquid XP; survives reloads and unloaded chunks. */
public class EcologyData extends SavedData {
	public static final Codec<EcologyData> CODEC = CompoundTag.CODEC.xmap(EcologyData::new, d -> d.values);
	public static final SavedDataType<EcologyData> TYPE = new SavedDataType<>(
			VanillaPlusMod.id("ecology"), EcologyData::new, CODEC, DataFixTypes.LEVEL);
	public final CompoundTag values;
	public final java.util.Set<String> orders = new java.util.HashSet<>();
	public final java.util.Set<Long> liquidPots = new java.util.HashSet<>();
	public EcologyData() { this(new CompoundTag()); }
	public EcologyData(CompoundTag values) {
		this.values = values.copy();
		for (String key : this.values.keySet()) {
			if (key.startsWith("order_")) orders.add(key);
			if (key.startsWith("xp_") && this.values.getIntOr(key, 0) > 0) {
				try { liquidPots.add(Long.parseLong(key.substring(3))); } catch (NumberFormatException ignored) {}
			}
		}
	}
	public static EcologyData get(ServerLevel level) { return level.getDataStorage().computeIfAbsent(TYPE); }
}
