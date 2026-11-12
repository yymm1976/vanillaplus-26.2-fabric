package com.vanillaplus.datagen;

import com.google.common.hash.Hashing;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Halves the material cost of the two vanilla arrow recipes (blueprint section
 * 7.2, decision 22).
 *
 * <p>These are written into the {@code minecraft} namespace so they replace the
 * vanilla recipes outright. Adding them as extra VanillaPlus recipes instead
 * would leave two recipes matching the same ingredient grid, and which one the
 * crafting table picks is decided by load order.
 */
public class VanillaPlusRecipeOverrideProvider implements DataProvider {
	private final FabricPackOutput output;
	private static final Map<String, String> RECIPES = new LinkedHashMap<>();

	static {
		// Vanilla: flint + stick + feather -> 4 arrows. Same grid, double output.
		RECIPES.put("data/minecraft/recipe/arrow.json", """
				{
				  "type": "minecraft:crafting_shaped",
				  "category": "equipment",
				  "key": {
				    "#": "minecraft:stick",
				    "X": "minecraft:flint",
				    "Y": "minecraft:feather"
				  },
				  "pattern": [
				    "X",
				    "#",
				    "Y"
				  ],
				  "result": {
				    "count": 8,
				    "id": "minecraft:arrow"
				  }
				}
				""");

		// Double output halves both dust and arrow consumption per spectral arrow.
		RECIPES.put("data/minecraft/recipe/spectral_arrow.json", """
				{
				  "type": "minecraft:crafting_shaped",
				  "category": "equipment",
				  "key": {
				    "#": "minecraft:glowstone_dust",
				    "X": "minecraft:arrow"
				  },
				  "pattern": [
				    " # ",
				    "#X#",
				    " # "
				  ],
				  "result": {
				    "count": 4,
				    "id": "minecraft:spectral_arrow"
				  }
				}
				""");
	}

	public VanillaPlusRecipeOverrideProvider(FabricPackOutput output) {
		this.output = output;
	}

	@Override
	public String getName() {
		return "VanillaPlus/VanillaRecipeOverrides";
	}

	@Override
	public CompletableFuture<?> run(CachedOutput cachedOutput) {
		return CompletableFuture.runAsync(() -> {
			try {
				for (Map.Entry<String, String> entry : RECIPES.entrySet()) {
					Path path = output.getOutputFolder().resolve(entry.getKey());
					Files.createDirectories(path.getParent());
					byte[] bytes = entry.getValue().getBytes(StandardCharsets.UTF_8);
					cachedOutput.writeIfNeeded(path, bytes, Hashing.sha256().hashBytes(bytes));
				}
			} catch (IOException e) {
				throw new RuntimeException("Failed to generate VanillaPlus recipe overrides", e);
			}
		});
	}
}
