package com.vanillaplus.mixin;

import com.vanillaplus.knowledge.KnowledgeIds;
import com.vanillaplus.knowledge.KnowledgeManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.EnchantmentMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 读出力量 (design 3.1): the record of actually finishing an enchantment at an
 * enchanting table, which is what the node needs together with an enchanted
 * book. {@code clickMenuButton} returns {@code true} only when the enchantment
 * really happened and the levels were really spent, so a refused or unaffordable
 * click is never credited (design 6.3: "拿到附魔装备不等于亲自附魔").
 */
@Mixin(EnchantmentMenu.class)
public class EnchantmentMenuMixin {
	@Inject(method = "clickMenuButton", at = @At("RETURN"))
	private void vanillaplus$recordEnchanting(Player player, int index, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ() && player instanceof ServerPlayer serverPlayer) {
			KnowledgeManager.record(serverPlayer, KnowledgeIds.EVENT_ENCHANT_AT_TABLE);
		}
	}
}
