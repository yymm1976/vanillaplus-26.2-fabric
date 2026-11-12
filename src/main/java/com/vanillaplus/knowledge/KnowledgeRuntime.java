package com.vanillaplus.knowledge;

import com.vanillaplus.item.ModItems;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * Server wiring for the knowledge line.
 *
	 * <p>Join: run the one-time migration, derive knowledge and queue owed grants
	 * for manual collection. Tick: refresh derived knowledge so nodes driven by a
 * vanilla advancement (the dragon, the raid) complete without a VanillaPlus
 * action, and notice the possessions design 6.2 names as 取得物品.
 *
	 * <p>Possessions, structure visits and derived knowledge refresh once a second;
	 * active telescope observations advance each tick. Repeated {@code record}
	 * calls are no-ops after the first credit.
 */
public final class KnowledgeRuntime {
	private KnowledgeRuntime() {
	}

	/** Possession-style conditions are checked once a second (20 ticks). */
	private static final int SCAN_INTERVAL = 20;

	public static void init() {
		ServerPlayerEvents.JOIN.register(player -> {
			KnowledgeMigration.migrate(player);
			KnowledgeManager.evaluate(player);
		});
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) ->
				KnowledgeManager.evaluate(newPlayer));

		KnowledgeProgress.init();

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			boolean slowTick = server.getTickCount() % SCAN_INTERVAL == 0;
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				// 望远镜观察（design 6.8）：只在真的举着望远镜时才做任何事。
				TelescopeObservation.tick(player);
				if (!slowTick) {
					continue;
				}
				scanPossessions(player);
				// A node that only depends on a vanilla advancement (the dragon,
				// the raid) has no VanillaPlus event to fire it, so the derived
				// knowledge is refreshed once a second.
				KnowledgeProgress.trackStructureVisit(player);
				KnowledgeManager.evaluate(player);
			}
			if (slowTick) {
				// 合作项目那一份产出按预定领取人交付（design 6.1）。
				com.vanillaplus.expansion.CoopProject.get(server).deliverPending(server);
			}
		});
	}

	private static void scanPossessions(ServerPlayer player) {
		for (ItemStack stack : player.getInventory()) {
			if (stack.isEmpty()) {
				continue;
			}
			if (stack.is(Items.ENCHANTED_BOOK)) {
				KnowledgeManager.record(player, KnowledgeIds.EVENT_BOOK_OBTAINED);
				if (hasInfinity(stack)) {
					KnowledgeManager.record(player, KnowledgeIds.EVENT_INFINITY_BOOK);
				}
			} else if (stack.is(Items.HEAVY_CORE)) {
				KnowledgeManager.record(player, KnowledgeIds.EVENT_HEAVY_CORE_OBTAINED);
			} else if (stack.is(Items.GOAT_HORN) || stack.is(ModItems.RARE_GOAT_HORN)) {
				KnowledgeManager.record(player, KnowledgeIds.EVENT_HORN_OBTAINED);
			} else if (stack.is(Items.SCULK_CATALYST)) {
				KnowledgeManager.record(player, KnowledgeIds.EVENT_CATALYST_OBTAINED);
			}
		}
	}

	private static boolean hasInfinity(ItemStack stack) {
		ItemEnchantments enchantments = stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS,
				ItemEnchantments.EMPTY);
		for (Holder<Enchantment> holder : enchantments.keySet()) {
			if (holder.is(Enchantments.INFINITY)) {
				return true;
			}
		}
		return false;
	}
}
