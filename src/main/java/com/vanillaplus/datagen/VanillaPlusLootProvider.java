package com.vanillaplus.datagen;

import com.google.common.hash.Hashing;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;

/**
 * Generates VanillaPlus loot additions. The archaeology sherd table lives in
 * the minecraft namespace so it replaces the vanilla trail-ruins rare loot.
 */
public class VanillaPlusLootProvider implements DataProvider {
	private final FabricPackOutput output;

	public VanillaPlusLootProvider(FabricPackOutput output) {
		this.output = output;
	}

	@Override
	public CompletableFuture<?> run(CachedOutput cachedOutput) {
		return CompletableFuture.runAsync(() -> {
			try {
				String json = """
						{
						  "type": "minecraft:archaeology",
						  "pools": [
						    {
						      "entries": [
						        { "type": "minecraft:item", "name": "minecraft:burn_pottery_sherd" },
						        { "type": "minecraft:item", "name": "minecraft:danger_pottery_sherd" },
						        { "type": "minecraft:item", "name": "minecraft:friend_pottery_sherd" },
						        { "type": "minecraft:item", "name": "minecraft:heart_pottery_sherd" },
						        { "type": "minecraft:item", "name": "minecraft:heartbreak_pottery_sherd" },
						        { "type": "minecraft:item", "name": "minecraft:howl_pottery_sherd" },
						        { "type": "minecraft:item", "name": "minecraft:sheaf_pottery_sherd" },
						        { "type": "minecraft:item", "name": "minecraft:wayfinder_armor_trim_smithing_template" },
						        { "type": "minecraft:item", "name": "minecraft:raiser_armor_trim_smithing_template" },
						        { "type": "minecraft:item", "name": "minecraft:shaper_armor_trim_smithing_template" },
						        { "type": "minecraft:item", "name": "minecraft:host_armor_trim_smithing_template" },
						        { "type": "minecraft:item", "name": "minecraft:music_disc_relic" },
						        { "type": "minecraft:item", "name": "vanillaplus:cauldron_flame_sherd" },
						        { "type": "minecraft:item", "name": "vanillaplus:sword_book_sherd" }
						      ],
						      "rolls": 1.0
						    }
						  ],
						  "random_sequence": "minecraft:archaeology/trail_ruins_rare"
						}
						""";
				Path path = output.getOutputFolder().resolve("data/minecraft/loot_table/archaeology/trail_ruins_rare.json");
				Files.createDirectories(path.getParent());
				byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
				cachedOutput.writeIfNeeded(path, bytes, Hashing.sha256().hashBytes(bytes));
			} catch (IOException e) {
				throw new RuntimeException("Failed to generate VanillaPlus loot", e);
			}
		});
	}

	@Override
	public String getName() {
		return "VanillaPlus/Loot";
	}
}
