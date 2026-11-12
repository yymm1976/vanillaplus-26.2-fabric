package com.vanillaplus.knowledge;

import com.vanillaplus.VanillaPlusMod;
import com.vanillaplus.item.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

import java.util.Set;

/**
 * Server-side crafting gates that vanilla recipes cannot express.
 *
 * <p>Two recipes of this mod carry knowledge conditions: the enchanted golden
 * apple (design 3.5 结束之后) and the four special arrows, which design 4 moves
 * onto the fletching table so that "不保留工作台绕行路线". Both are enforced
 * where the result is assembled and again where the recipe is synced, so the
 * recipe book, JEI and a redstone crafter all agree with the real craft.
 */
public final class CraftGates {
	private CraftGates() {
	}

	private static final Set<ResourceKey<Recipe<?>>> ENCHANTED_GOLDEN_APPLE =
			Set.of(ResourceKey.create(Registries.RECIPE, VanillaPlusMod.id("enchanted_golden_apple")));

	private static final Set<ResourceKey<Recipe<?>>> SPECIAL_ARROWS = Set.of(
			ResourceKey.create(Registries.RECIPE, VanillaPlusMod.id("amethyst_arrow")),
			ResourceKey.create(Registries.RECIPE, VanillaPlusMod.id("slime_arrow")),
			ResourceKey.create(Registries.RECIPE, VanillaPlusMod.id("torch_arrow")),
			ResourceKey.create(Registries.RECIPE, VanillaPlusMod.id("wind_burst_arrow")));

	/** One of the four special arrows design 4 keeps on the fletching table. */
	public static boolean isSpecialArrow(ItemStack stack) {
		return stack.is(ModItems.AMETHYST_ARROW) || stack.is(ModItems.SLIME_ARROW)
				|| stack.is(ModItems.TORCH_ARROW) || stack.is(ModItems.WIND_BURST_ARROW);
	}

	/** Whether this player may assemble the given result at all. */
	public static boolean allows(ServerPlayer player, ItemStack result) {
		if (result.is(Items.ENCHANTED_GOLDEN_APPLE)) {
			return KnowledgeManager.hasPermission(player, KnowledgeIds.PERM_ENCHANTED_GOLDEN_APPLE);
		}
		if (isSpecialArrow(result)) {
			return KnowledgeManager.hasPermission(player, KnowledgeIds.PERM_SPECIAL_ARROWS);
		}
		return true;
	}

	/** Whether this player may see the recipe in the recipe book / recipe sync. */
	public static boolean maySeeRecipe(ServerPlayer player, ResourceKey<Recipe<?>> id) {
		if (id.identifier().equals(VanillaPlusMod.id("bulwark_shield")))
			return KnowledgeManager.hasPermission(player, KnowledgeIds.PERM_BULWARK);
		if (ENCHANTED_GOLDEN_APPLE.contains(id)) {
			return KnowledgeManager.hasPermission(player, KnowledgeIds.PERM_ENCHANTED_GOLDEN_APPLE);
		}
		if (SPECIAL_ARROWS.contains(id)) {
			return false; // The fletching menu supplies its own catalogue; these are never workbench recipes.
		}
		return true;
	}
}
