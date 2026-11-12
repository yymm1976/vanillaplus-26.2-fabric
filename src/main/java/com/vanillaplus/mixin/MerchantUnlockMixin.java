package com.vanillaplus.mixin;

import com.vanillaplus.item.ModItems;
import com.vanillaplus.knowledge.KnowledgeIds;
import com.vanillaplus.knowledge.KnowledgeManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.MerchantContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MerchantContainer.class)
public class MerchantUnlockMixin {
	@Shadow @Final private Merchant merchant;
	@Shadow @Final private net.minecraft.core.NonNullList<ItemStack> itemStacks;
	@Inject(method = "updateSellItem", at = @At("TAIL"))
	private void unlock(CallbackInfo ci) {
		ItemStack result = itemStacks.get(2);
		// v0.12 design 3.4: the map needs 大师制图师联系 plus three real structures;
		// the notes need 大师牧师联系. Both are derived permissions, so a save that
		// already traded under the old generic gate keeps its access through
		// KnowledgeMigration.
		String permission = null;
		if (result.is(ModItems.LEY_LINE_MAP)) permission = KnowledgeIds.PERM_LEY_LINE_MAP;
		else if (result.is(ModItems.LOST_ALCHEMY_NOTES)) permission = KnowledgeIds.PERM_PRIEST_NOTES;
		if (permission == null) return;
		if (!(merchant.getTradingPlayer() instanceof ServerPlayer player)
				|| !KnowledgeManager.hasPermission(player, permission)) {
			itemStacks.set(2, ItemStack.EMPTY);
		}
	}
}
