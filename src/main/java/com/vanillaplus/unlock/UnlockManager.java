package com.vanillaplus.unlock;

import com.vanillaplus.VanillaPlusMod;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;

/**
 * Global hidden unlock system.
 *
 * <p>Each {@link UnlockKey} maps to one hidden advancement. Players must
 * complete that advancement before the associated enchanted books / forbidden
 * recipes become usable.
 */
public final class UnlockManager {
	private UnlockManager() {
	}

	private static final Map<UnlockKey, Identifier> UNLOCK_ADVANCEMENTS = Map.of(
			UnlockKey.ELEMENTAL, VanillaPlusMod.id("unlock/elemental"),
			UnlockKey.TACTICAL, VanillaPlusMod.id("unlock/tactical"),
			UnlockKey.RANGED, VanillaPlusMod.id("unlock/ranged"),
			UnlockKey.FORBIDDEN, VanillaPlusMod.id("unlock/forbidden"),
			UnlockKey.CAULDRON_ARCHEOLOGY, VanillaPlusMod.id("unlock/cauldron_archeology"),
			UnlockKey.GRINDSTONE_ARCHEOLOGY, VanillaPlusMod.id("unlock/grindstone_archeology")
	);

	/**
	 * The unlock advancement ids as registered (vanillaplus namespace). This map
	 * is the single source of truth: {@link #hasUnlock} and the self-test's
	 * wiring check both read it, so a lookup can never be re-parsed into a
	 * different namespace than the datagen registered.
	 */
	public static Map<UnlockKey, Identifier> unlockAdvancements() {
		return UNLOCK_ADVANCEMENTS;
	}

	public static boolean hasUnlock(ServerPlayer player, UnlockKey key) {
		Identifier id = UNLOCK_ADVANCEMENTS.get(key);
		if (id == null) {
			return false;
		}
		// Look up the full id, never id.getPath() reparsed with the vanilla
		// namespace: these advancements live under vanillaplus, and reparsing
		// would silently match nothing (every unlock permanently false).
		return isDone(player, player.level().getServer().getAdvancements().get(id));
	}

	/**
	 * Progress check against a vanilla advancement by its minecraft-namespace
	 * path, e.g. {@code end/kill_dragon} for 【结束了。】 (blueprint 4.2). Used
	 * where the blueprint names a vanilla advancement instead of a VanillaPlus
	 * unlock category.
	 */
	public static boolean hasVanillaAdvancement(ServerPlayer player, String path) {
		return isDone(player, player.level().getServer().getAdvancements()
				.get(Identifier.withDefaultNamespace(path)));
	}

	private static boolean isDone(ServerPlayer player, AdvancementHolder advancement) {
		if (advancement == null) {
			return false;
		}

		return player.getAdvancements().getOrStartProgress(advancement).isDone();
	}
}
