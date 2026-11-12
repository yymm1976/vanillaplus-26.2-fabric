package com.vanillaplus.mixin;

import com.vanillaplus.knowledge.CraftGates;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Blueprint 4.2, menu half of the 【结束了。】 enchanted golden apple gate.
 * The automation (crafter) half lives in {@code CrafterBlockMixin}, because
 * {@code dispenseFrom} assembles with no player to ask for the advancement —
 * this menu hook is the only player-driven result computation, not the only
 * one in the game.
 *
 * <p>Vanilla recipes cannot express a knowledge requirement, so the server
 * refuses to assemble the result for players without it — the grid shows an
 * empty result slot and the ingredients stay put, and no reason is printed
 * (user ruling A5).
 *
 * <p>{@code slotChangedCraftingGrid} is the server-side place the crafting
 * result for a player menu is computed (it takes a {@link ServerLevel}
 * parameter), so both manual crafting and recipe-book placement flow through
 * the gate.
 *
 * <p>Vanilla's method tail sends the assembled stack to the client directly
 * ({@code setRemoteSlot} plus a {@code ClientboundContainerSetSlotPacket}), so
 * emptying the result at RETURN must immediately re-broadcast: the remote slot
 * still holds the apple, and the resulting mismatch is what pushes the
 * authoritative empty slot out. Cancelling the tail instead would be worse —
 * the client predicts crafting results locally and would keep showing a
 * phantom apple with nothing correcting it.
 */
@Mixin(CraftingMenu.class)
public class CraftingMenuMixin {
	@Inject(method = "slotChangedCraftingGrid", at = @At("RETURN"))
	private static void vanillaplus$gateEnchantedGoldenApple(
			AbstractContainerMenu menu, ServerLevel level, Player player,
			CraftingContainer craftSlots, ResultContainer resultSlots,
			RecipeHolder<CraftingRecipe> recipe, CallbackInfo ci) {
		// Two results are gated: the enchanted golden apple (design 3.5 结束之后)
		// and the four special arrows, which design 4 moves onto the fletching
		// table so that "不保留工作台绕行路线". The menu and the redstone crafter
		// consult the same helper, so the two paths cannot disagree.
		ItemStack result = resultSlots.getItem(0);
		if (result.isEmpty()) {
			return;
		}
		if (!CraftGates.isSpecialArrow(result)
				&& player instanceof ServerPlayer serverPlayer && CraftGates.allows(serverPlayer, result)) {
			return;
		}

		resultSlots.setItem(0, ItemStack.EMPTY);
		// The direct packet above already carried the apple; force the mismatch
		// correction now instead of waiting for this menu's next tick so the
		// client never renders the gated result.
		menu.broadcastChanges();
	}
}
