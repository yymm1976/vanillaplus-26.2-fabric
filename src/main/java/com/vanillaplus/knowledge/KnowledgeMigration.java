package com.vanillaplus.knowledge;

import com.vanillaplus.VanillaPlusMod;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Map;

/**
 * Pre-v0.12 saves into the v0.12 knowledge line (design section 7).
 *
 * <p>The old system was six hidden category advancements, each unlocking a
 * group of enchanted books. Two of those groups map onto a new group exactly,
 * one covers exactly the new 位移 group plus two basic spells, and one is a
 * mixture of two new groups. Migration therefore grants a new group only when
 * the old one was exactly that group and otherwise keeps the individual spells
 * the player could really cast — "按旧玩家确实拥有的能力保留使用资格，不把一个
 * 旧组放大成全部新组".
 */
public final class KnowledgeMigration {
	private KnowledgeMigration() {
	}

	/** Old hidden category → the individual spells it authorised. */
	private static final Map<String, List<String>> LEGACY_UNLOCK_SPELLS = Map.of(
			"unlock/elemental", List.of("fire_aspect", "flame", "frost_walker", "channeling"),
			"unlock/tactical", List.of("riptide", "wind_burst", "knockback", "sweeping_edge"),
			"unlock/ranged", List.of("multishot", "piercing", "respiration"),
			"unlock/forbidden", List.of("looting", "smite", "bane_of_arthropods", "thorns"));

	/** Every old marker; holding any of them makes this a legacy player. */
	private static final List<String> LEGACY_MARKERS = List.of(
			"unlock/elemental", "unlock/tactical", "unlock/ranged", "unlock/forbidden",
			"unlock/cauldron_archeology", "unlock/grindstone_archeology");

	public static void migrate(ServerPlayer player) {
		KnowledgeState state = KnowledgeManager.state(player);
		if (state.migrated()) {
			return;
		}
		state.setMigrated(true);

		// Groups whose old membership is exactly the new group.
		// The old elemental group included flame, but not respiration. Keep its
		// individual spells instead of granting the larger new elemental group.
		if (hasLegacy(player, "unlock/tactical")) {
			KnowledgeManager.grantLegacyPermission(player, KnowledgeIds.PERM_CAST_MOTION);
		}
		if (hasLegacy(player, "unlock/forbidden")) {
			KnowledgeManager.grantLegacyPermission(player, KnowledgeIds.PERM_CAST_SOUL);
		}
		// Groups that only partly overlap a new group keep the individual spells.
		for (var entry : LEGACY_UNLOCK_SPELLS.entrySet()) {
			if (!hasLegacy(player, entry.getKey())) {
				continue;
			}
			for (String spell : entry.getValue()) {
				KnowledgeManager.grantLegacySpell(player, "minecraft:" + spell);
			}
		}
		if (hasLegacy(player, "unlock/cauldron_archeology")) {
			KnowledgeManager.grantLegacyPermission(player, KnowledgeIds.PERM_CAULDRON_WASH);
		}
		if (hasLegacy(player, "unlock/grindstone_archeology")) {
			KnowledgeManager.grantLegacyPermission(player, KnowledgeIds.PERM_GRINDSTONE_STRIP);
		}

		// The old map and notes trade gate was the generic vanilla trade
		// advancement; keeping it keeps those two rights (design section 7).
		if (KnowledgeManager.hasVanilla(player, "adventure/trade")
				|| KnowledgeManager.hasVanilla(player, "adventure/trade_at_world_height")) {
			KnowledgeManager.grantLegacyPermission(player, KnowledgeIds.PERM_LEY_LINE_MAP);
			KnowledgeManager.grantLegacyPermission(player, KnowledgeIds.PERM_PRIEST_NOTES);
		}

		// The old infinity waiver was unconditional, but it was only ever useful
		// together with a casting group, so only a player who actually used the
		// old system keeps it. A brand-new player joining an old world starts at
		// the v0.12 condition instead of inheriting a waiver they never had.
		for (String marker : LEGACY_MARKERS) {
			if (hasLegacy(player, marker)) {
				KnowledgeManager.grantLegacyPermission(player, KnowledgeIds.PERM_CAST_INFINITY);
				break;
			}
		}

		// 旧版不区分原因的转化记录不能伪造成三类新的亲眼见证：不补记任何
		// witness event，只保留上面列出的既有权限（design 3.2 末条）。
		// The flag itself has to reach the save even for a player who had no old
		// record at all, otherwise every login would redo the migration.
		KnowledgeManager.save(player);
		KnowledgeManager.evaluate(player);
	}

	private static boolean hasLegacy(ServerPlayer player, String path) {
		MinecraftServer server = player.level().getServer();
		if (server == null) {
			return false;
		}
		AdvancementHolder holder = server.getAdvancements().get(VanillaPlusMod.id(path));
		return holder != null && player.getAdvancements().getOrStartProgress(holder).isDone();
	}

	/** Kept so a future reader can tell migration ran without opening the save. */
	public static boolean migrated(ServerPlayer player) {
		return KnowledgeManager.state(player).migrated();
	}
}
