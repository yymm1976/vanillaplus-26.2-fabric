package com.vanillaplus.fletching;

import com.vanillaplus.knowledge.CraftGates;
import com.vanillaplus.knowledge.KnowledgeIds;
import com.vanillaplus.knowledge.KnowledgeManager;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.ShapedRecipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The fletching table's crafting engine (round-15): clicking a catalogue
 * entry assembles that recipe straight out of the player inventory,
 * server-side — no grid, since the bench owns the placement and the player
 * owns the materials.
 *
 * <p>Recipes are read live from the recipe manager, so the JSONs stay the
 * single source of truth for materials and output; the bench can never drift
 * from what the data pack defines.
 */
public final class FletchingRecipes {
	private FletchingRecipes() {
	}

	/** Resolved outputs in catalogue order; entries the manager lacks drop out. */
	public static List<ItemStack> resolve(RecipeManager manager) {
		return resolveEntries(manager).stream().map(Entry::output).toList();
	}

	/** An opening snapshot binds every displayed row to its recipe key. */
	public record Entry(ResourceKey<Recipe<?>> key, ItemStack output) {}

	public static List<Entry> resolveEntries(RecipeManager manager) {
		List<Entry> outputs = new ArrayList<>(FletchingCatalog.RECIPES.length);
		for (ResourceKey<Recipe<?>> key : FletchingCatalog.RECIPES) {
			manager.byKey(key)
					.filter(holder -> holder.value() instanceof ShapedRecipe)
					.ifPresent(holder -> outputs.add(new Entry(key, result((ShapedRecipe) holder.value()))));
		}
		return outputs;
	}

	/**
	 * Craft a recipe selected from the server menu's opening snapshot.
	 *
	 * @return false when the key is unknown, the recipe is gone, or a
	 *         material is missing — nothing is consumed on any false answer,
	 *         and the refusal is audible.
	 */
	public static boolean craft(ServerPlayer player, ResourceKey<Recipe<?>> key) {
		if (!java.util.Arrays.asList(FletchingCatalog.RECIPES).contains(key)) {
			return false;
		}
		Optional<RecipeHolder<?>> found = player.level().getServer().getRecipeManager()
				.byKey(key);
		if (!(found.map(RecipeHolder::value).orElse(null) instanceof ShapedRecipe recipe)) {
			return false;
		}

		ItemStack output = result(recipe);
		// Design 4: the four special arrows are assembled here and nowhere else.
		// The knowledge is per player and re-checked on the server, so a second
		// path (crafting table, crafter, or a shared screen) cannot bypass it.
		if (!CraftGates.allows(player, output)) {
			return false;
		}

		Inventory inventory = player.getInventory();
		List<Integer> slots = matchSlots(inventory, recipe);
		if (slots == null) {
			// Audible refusal: the click did nothing, say so (round-14 principle 1).
			player.level().playSound(null, player, SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.6f, 1.4f);
			return false;
		}
		for (int slot : slots) {
			inventory.removeItem(slot, 1);
		}
		boolean specialArrow = CraftGates.isSpecialArrow(output);
		if (!inventory.add(output)) {
			player.drop(output, false);
		}
		if (specialArrow) {
			// 首次特殊箭装配的一次性补助（design 6.1）.
			KnowledgeManager.record(player, KnowledgeIds.EVENT_ARROW_ASSEMBLY);
		}
		// The vanilla pickup blip, pitch-jittered like the crafting take.
		player.level().playSound(null, player, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7f,
				((player.getRandom().nextFloat() - player.getRandom().nextFloat()) * 0.7f + 1.0f) * 2.0f);
		return true;
	}

	private static ItemStack result(ShapedRecipe recipe) {
		return ((com.vanillaplus.mixin.ShapedRecipeAccessor) recipe).vanillaplus$result().create();
	}

	/** One slot per ingredient; reservations count units so a stack can pay repeatedly. */
	private static List<Integer> matchSlots(Inventory inventory, ShapedRecipe recipe) {
		List<Integer> slots = new ArrayList<>();
		int[] reserved = new int[inventory.getContainerSize()];
		for (Optional<Ingredient> optional : recipe.getIngredients()) {
			Ingredient ingredient = optional.orElse(null);
			if (ingredient == null || ingredient.isEmpty()) {
				continue;
			}
			int found = -1;
			for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
				if (reserved[slot] >= inventory.getItem(slot).getCount()) {
					continue;
				}
				ItemStack stack = inventory.getItem(slot);
				if (!stack.isEmpty() && ingredient.test(stack)) {
					found = slot;
					break;
				}
			}
			if (found < 0) {
				return null;
			}
			slots.add(found);
			reserved[found]++;
		}
		return slots;
	}
}
