package com.vanillaplus.mixin;

import com.vanillaplus.knowledge.KnowledgeIds;
import com.vanillaplus.knowledge.KnowledgeManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 做笔生意 / 行家的生意 (design 3.4).
 *
 * <p>{@code notifyTrade} is the one place vanilla itself treats a completed
 * trade, so every purchase counts — including the ordinary goods design 3.4
 * explicitly asks for instead of "you must buy the map you cannot buy yet".
 * A level-5 villager additionally records that profession's master contact,
 * which is the ability that opens its commissions.
 */
@Mixin(AbstractVillager.class)
public class VillagerTradeMixin {
	@Inject(method = "notifyTrade", at = @At("RETURN"))
	private void vanillaplus$recordTrade(MerchantOffer offer, CallbackInfo ci) {
		if (!(((Object) this) instanceof Villager villager)
				|| !(villager.getTradingPlayer() instanceof ServerPlayer player)) {
			return;
		}
		KnowledgeManager.record(player, KnowledgeIds.EVENT_VILLAGER_TRADE);
		if (villager.getVillagerData().level() < 5) {
			return;
		}
		villager.getVillagerData().profession().unwrapKey()
				.map(key -> key.identifier().getPath())
				.ifPresent(profession -> KnowledgeManager.record(player,
						KnowledgeIds.eventMasterTrade(profession)));
	}
}
