package com.vanillaplus.datagen;

import com.vanillaplus.VanillaPlusMod;
import com.vanillaplus.item.ModItems;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.advancements.triggers.InventoryChangeTrigger;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;

import java.util.concurrent.CompletableFuture;

/**
 * Generates VanillaPlus recipes.
 */
public class VanillaPlusRecipeProvider extends FabricRecipeProvider {
	public VanillaPlusRecipeProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
		super(output, registriesFuture);
	}

	@Override
	protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
		return new RecipeProvider(registries, output) {
		@Override
		public void buildRecipes() {
			specialArrowRecipe(registries, output, Items.AMETHYST_SHARD, ModItems.AMETHYST_ARROW, "amethyst_arrow");
			specialArrowRecipe(registries, output, Items.SLIME_BALL, ModItems.SLIME_ARROW, "slime_arrow");
			specialArrowRecipe(registries, output, Items.TORCH, ModItems.TORCH_ARROW, "torch_arrow");
			specialArrowRecipe(registries, output, Items.WIND_CHARGE, ModItems.WIND_BURST_ARROW, "wind_burst_arrow");

			// Blueprint 4.2: the 【结束了。】 reward recipe. The blueprint leaves the
			// shape open, so the historical pre-1.9 vanilla notch-apple shape is
			// reused — a golden apple surrounded by eight gold blocks. The
			// advancement requirement itself lives in CraftingMenuMixin, which is
			// the only place vanilla crafting can enforce one.
			ShapedRecipeBuilder.shaped(registries.lookupOrThrow(Registries.ITEM), RecipeCategory.FOOD,
					Items.ENCHANTED_GOLDEN_APPLE, 1)
					.pattern("GGG")
					.pattern("GAG")
					.pattern("GGG")
					.define('G', Items.GOLD_BLOCK)
					.define('A', Items.GOLDEN_APPLE)
					.unlockedBy("has_golden_apple", InventoryChangeTrigger.TriggerInstance.hasItems(Items.GOLDEN_APPLE))
					.save(output, ResourceKey.create(Registries.RECIPE, VanillaPlusMod.id("enchanted_golden_apple")));
		}
		};
	}

	private static void specialArrowRecipe(HolderLookup.Provider registries, RecipeOutput output,
			net.minecraft.world.level.ItemLike ingredient, net.minecraft.world.level.ItemLike result, String id) {
		ShapedRecipeBuilder.shaped(registries.lookupOrThrow(Registries.ITEM), RecipeCategory.COMBAT, result, 2)
				.pattern(" A ")
				.pattern(" B ")
				.pattern(" C ")
				.define('A', ingredient)
				.define('B', Items.ARROW)
				.define('C', Items.FEATHER)
				.unlockedBy("has_ingredient", InventoryChangeTrigger.TriggerInstance.hasItems(ingredient))
				.save(output, ResourceKey.create(Registries.RECIPE, VanillaPlusMod.id(id)));
	}

	@Override
	public String getName() {
		return "VanillaPlus/Recipes";
	}
}
