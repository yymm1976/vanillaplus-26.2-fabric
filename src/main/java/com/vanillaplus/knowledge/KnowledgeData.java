package com.vanillaplus.knowledge;

import com.mojang.serialization.Codec;
import com.vanillaplus.VanillaPlusMod;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Server-wide store of per-player knowledge state.
 *
 * <p>Lives on the overworld's data storage so a player keeps one record across
 * dimensions, respawns and ordinary restarts (design 6.1: "重登、跨维度和正常
 * 重启后继续有效"). Loading happens before {@code flushDirty} ever speaks to the
 * client, so a save written by the previous round is understood on the first
 * login rather than after a re-login.
 */
public class KnowledgeData extends SavedData {
	public static final Codec<KnowledgeData> CODEC = CompoundTag.CODEC
			.xmap(KnowledgeData::new, KnowledgeData::toTag);

	public static final SavedDataType<KnowledgeData> TYPE = new SavedDataType<>(
			VanillaPlusMod.id("knowledge"),
			KnowledgeData::new,
			CODEC,
			DataFixTypes.LEVEL);

	private final CompoundTag players = new CompoundTag();
	private final Map<UUID, KnowledgeState> cache = new LinkedHashMap<>();

	public KnowledgeData() {
	}

	public KnowledgeData(CompoundTag tag) {
		for (String key : tag.keySet()) {
			players.put(key, tag.getCompoundOrEmpty(key));
		}
	}

	public KnowledgeState state(UUID player) {
		KnowledgeState state = cache.get(player);
		if (state == null) {
			state = KnowledgeState.load(players.getCompoundOrEmpty(player.toString()));
			cache.put(player, state);
		}
		return state;
	}

	public void flush(UUID player, KnowledgeState state) {
		players.put(player.toString(), state.save());
		setDirty();
	}

	/** Serialised form; {@code SavedData} takes it through {@link #CODEC}. */
	public CompoundTag toTag() {
		return players.copy();
	}

	public static KnowledgeData get(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(TYPE);
	}
}
