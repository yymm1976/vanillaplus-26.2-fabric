package com.vanillaplus.crisis;

import com.mojang.serialization.Codec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * Crisis events that already paid out, so a restart cannot farm them again.
 *
 * <p>Raids and trial spawners are reconstructed from the world save, which
 * means any in-memory "already reported" flag is lost exactly when it matters.
 * Keys are built from data vanilla itself persists: raid ids come from
 * {@code raids.dat}, trial spawners from their block position.
 */
public class CrisisReportData extends SavedData {
	private static final int MAX_KEYS = 4096;

	public static final Codec<CrisisReportData> CODEC = Codec.list(Codec.STRING)
			.xmap(CrisisReportData::new, data -> new ArrayList<>(data.keys))
			.fieldOf("reported_events")
			.codec();

	public static final SavedDataType<CrisisReportData> TYPE = new SavedDataType<>(
			Identifier.fromNamespaceAndPath("vanillaplus", "crisis_reports"),
			CrisisReportData::new,
			CODEC,
			DataFixTypes.LEVEL
	);

	private final LinkedHashSet<String> keys;

	public CrisisReportData() {
		this(new ArrayList<>());
	}

	public CrisisReportData(List<String> keys) {
		this.keys = new LinkedHashSet<>(keys);
	}

	/**
	 * @return {@code true} the first time this key is seen, {@code false} for
	 * anything the world has already paid out.
	 */
	public boolean markReported(String key) {
		if (!keys.add(key)) {
			return false;
		}
		while (keys.size() > MAX_KEYS) {
			keys.remove(keys.iterator().next());
		}
		setDirty();
		return true;
	}

	/**
	 * Raises an event at most once per world. Callers keep an in-memory flag
	 * for their own object, so this lookup only happens when that flag is new.
	 */
	public static void reportOnce(ServerLevel level, String key, CrisisEvent event) {
		CrisisReportData data = level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
		if (data.markReported(key)) {
			CrisisManager.onEvent(event);
		}
	}
}
