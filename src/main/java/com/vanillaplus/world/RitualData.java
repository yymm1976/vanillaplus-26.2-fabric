package com.vanillaplus.world;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.List;

/**
 * The opening payload of the goat horn ritual chooser (design 5).
 *
 * <p>It carries only the rituals the server just decided are knowledge-legal
 * <em>and</em> environment-legal, in a stable order. Everything else — the
 * structure, its reset record, the monsters, the temple's sponge room, the horn
 * itself — is re-read when the player confirms, so a stale window can never
 * consume an item or clear a dungeon.
 */
public record RitualData(List<Integer> rituals, List<String> targets) {
	public RitualData(List<Integer> rituals) { this(rituals, java.util.Collections.nCopies(rituals.size(), "")); }
	public RitualData {
		rituals = List.copyOf(rituals);
		targets = List.copyOf(targets);
		if (rituals.size() > 3 || targets.size() != rituals.size()) throw new IllegalArgumentException("Invalid ritual choices");
	}
	/** 常规结构重置（design 5）. */
	public static final int REGULAR = 0;
	/** 超载结构重置：稀有尖叫角，仍需清空怪物（design 5）. */
	public static final int OVERLOAD = 1;
	/** 神殿唤醒：海绵房与潮涌核心的现有环境规则（design 5）. */
	public static final int TEMPLE = 2;

	public static final StreamCodec<RegistryFriendlyByteBuf, RitualData> STREAM_CODEC = StreamCodec.of(
			(buf, data) -> {
				buf.writeVarInt(data.rituals().size());
				for (int i = 0; i < data.rituals().size(); i++) {
					buf.writeVarInt(data.rituals().get(i));
					buf.writeUtf(data.targets().get(i), 128);
				}
			},
			buf -> {
				int size = buf.readVarInt();
				if (size < 0 || size > 3) throw new IllegalArgumentException("Invalid ritual choice count");
				List<Integer> rituals = new ArrayList<>(Math.max(0, size));
				List<String> targets = new ArrayList<>(size);
				for (int i = 0; i < size; i++) {
					rituals.add(buf.readVarInt());
					targets.add(buf.readUtf(128));
				}
				return new RitualData(rituals, targets);
			});
}
