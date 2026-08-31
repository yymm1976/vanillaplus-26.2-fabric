package com.vanillaplus.mixin;

import com.vanillaplus.unlock.UnlockManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
 * <p>Vanilla recipes cannot express an advancement requirement, so the server
 * refuses to assemble the result for players without it — the grid shows an
 * empty result slot and the ingredients stay put.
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
	/** Vanilla advancement path of 【结束了。】, per blueprint 4.2. */
	private static final String DRAGON_KILL_ADVANCEMENT = "end/kill_dragon";

	@Inject(method = "slotChangedCraftingGrid", at = @At("RETURN"))
	private static void vanillaplus$gateEnchantedGoldenApple(
			AbstractContainerMenu menu, ServerLevel level, Player player,
			CraftingContainer craftSlots, ResultContainer resultSlots,
			RecipeHolder<CraftingRecipe> recipe, CallbackInfo ci) {
		if (!resultSlots.getItem(0).is(Items.ENCHANTED_GOLDEN_APPLE)) {
			return;
		}
		if (player instanceof ServerPlayer serverPlayer
				&& UnlockManager.hasVanillaAdvancement(serverPlayer, DRAGON_KILL_ADVANCEMENT)) {
			return;
		}

		resultSlots.setItem(0, ItemStack.EMPTY);
		// The direct packet above already carried the apple; force the mismatch
		// correction now instead of waiting for this menu's next tick so the
		// client never renders the gated result.
		menu.broadcastChanges();
	}
}
