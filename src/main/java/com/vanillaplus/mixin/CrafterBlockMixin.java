package com.vanillaplus.mixin;

import com.vanillaplus.knowledge.CraftGates;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.CrafterBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/**
 * Blueprint 4.2, automation half of the 【结束了。】 enchanted golden apple gate.
 * The menu half lives in {@code CraftingMenuMixin}.
 *
 * <p>{@code dispenseFrom} assembles recipes with no player involved, so there
 * is nobody to ask for the knowledge, and design 4 forbids a workbench route
 * around the special-arrow knowledge: a redstone crafter would silently farm
 * both. The recipe therefore refuses
 * to resolve on the automation path at all — {@code getPotentialResults} is
 * the crafter's single recipe lookup, and an empty result makes vanilla play
 * its failure event instead of dispensing.
 */
@Mixin(CrafterBlock.class)
public class CrafterBlockMixin {
	@Inject(method = "getPotentialResults", at = @At("RETURN"), cancellable = true)
	private static void vanillaplus$gateEnchantedGoldenApple(ServerLevel level, CraftingInput input,
			CallbackInfoReturnable<Optional<RecipeHolder<CraftingRecipe>>> cir) {
		Optional<RecipeHolder<CraftingRecipe>> potential = cir.getReturnValue();
		if (potential.isEmpty()) {
			return;
		}
		// Match on the assembled result, not the recipe id: whatever recipe
		// produces a gated reward is gated, same rule as the menu half.
		ItemStack assembled = potential.get().value().assemble(input);
		if (assembled.is(Items.ENCHANTED_GOLDEN_APPLE) || CraftGates.isSpecialArrow(assembled)) {
			cir.setReturnValue(Optional.empty());
		}
	}
}
