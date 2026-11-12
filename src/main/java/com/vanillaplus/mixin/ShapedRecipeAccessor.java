package com.vanillaplus.mixin;

import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.ItemStackTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Reads a shaped recipe's result template (private in 26.2). The fletching
 * table lists and crafts through the live recipe manager, so it needs the
 * output without re-parsing the JSON — same "read vanilla state, never copy
 * it" rule the rest of the mod follows.
 */
@Mixin(ShapedRecipe.class)
public interface ShapedRecipeAccessor {
	@Accessor("result")
	ItemStackTemplate vanillaplus$result();
}
