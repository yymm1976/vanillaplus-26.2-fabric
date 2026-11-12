package com.vanillaplus.fletching;

import com.vanillaplus.VanillaPlusMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;

/**
 * The catalogue of what the fletching table builds (blueprint 7.2): vanilla's
 * two halved arrow crafts plus the four special arrows.
 *
 * <p>Keys, not copies of the results — the menu resolves through the live
 * recipe manager, so the recipe JSONs stay the single source of truth for
 * materials and output; this list only fixes the UI order, and the self-test
 * pins that every key resolves.
 */
public final class FletchingCatalog {
	private FletchingCatalog() {
	}

	@SuppressWarnings("unchecked")
	public static final ResourceKey<Recipe<?>>[] RECIPES = new ResourceKey[] {
			key("minecraft:arrow"),
			key("minecraft:spectral_arrow"),
			key(VanillaPlusMod.id("amethyst_arrow")),
			key(VanillaPlusMod.id("slime_arrow")),
			key(VanillaPlusMod.id("torch_arrow")),
			key(VanillaPlusMod.id("wind_burst_arrow")),
	};

	private static ResourceKey<Recipe<?>> key(String id) {
		return ResourceKey.create(Registries.RECIPE, Identifier.parse(id));
	}

	private static ResourceKey<Recipe<?>> key(Identifier id) {
		return ResourceKey.create(Registries.RECIPE, id);
	}
}
