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
 * Generates item definition and item model JSON files for VanillaPlus items.
 *
 * <p>The models reuse vanilla textures so the items render correctly without
 * shipping custom textures.
 */
public class VanillaPlusModelProvider implements DataProvider {
	private final FabricPackOutput output;
	private static final Map<String, String[]> ITEMS = new LinkedHashMap<>();

	static {
		ITEMS.put("amethyst_arrow", new String[] { "minecraft:item/arrow", "minecraft:item/amethyst_shard" });
		ITEMS.put("slime_arrow", new String[] { "minecraft:item/arrow", "minecraft:item/slime_ball" });
		ITEMS.put("torch_arrow", new String[] { "minecraft:item/arrow", "minecraft:item/fire_charge" });
		ITEMS.put("wind_burst_arrow", new String[] { "minecraft:item/arrow", "minecraft:item/wind_charge" });
		ITEMS.put("ley_line_map", new String[] { "minecraft:item/map", null });
		ITEMS.put("lost_alchemy_notes", new String[] { "minecraft:item/written_book", null });
		ITEMS.put("cauldron_flame_sherd", new String[] { "minecraft:item/burn_pottery_sherd", null });
		ITEMS.put("sword_book_sherd", new String[] { "minecraft:item/blade_pottery_sherd", null });
		ITEMS.put("rare_goat_horn", new String[] { "minecraft:item/goat_horn", "minecraft:item/echo_shard" });
	}

	public VanillaPlusModelProvider(FabricPackOutput output) {
		this.output = output;
	}

	@Override
	public String getName() {
		return "VanillaPlus/Models";
	}

	@Override
	public CompletableFuture<?> run(CachedOutput cachedOutput) {
		return CompletableFuture.runAsync(() -> {
			try {
				for (Map.Entry<String, String[]> entry : ITEMS.entrySet()) {
					String id = entry.getKey();
					String textures = entry.getValue()[1] == null
							? "\"layer0\": \"" + entry.getValue()[0] + "\""
							: "\"layer0\": \"" + entry.getValue()[0] + "\",\n    \"layer1\": \"" + entry.getValue()[1] + "\"";

					write(cachedOutput, output.getOutputFolder().resolve("assets/vanillaplus/items/" + id + ".json"),
							"{\n  \"model\": {\n    \"type\": \"minecraft:model\",\n    \"model\": \"vanillaplus:item/" + id + "\"\n  }\n}\n");
					write(cachedOutput, output.getOutputFolder().resolve("assets/vanillaplus/models/item/" + id + ".json"),
							"{\n  \"parent\": \"minecraft:item/generated\",\n  \"textures\": {\n    " + textures + "\n  }\n}\n");
				}
			} catch (IOException e) {
				throw new RuntimeException("Failed to generate VanillaPlus item models", e);
			}
		});
	}

	private static void write(CachedOutput cachedOutput, Path path, String content) throws IOException {
		Files.createDirectories(path.getParent());
		byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
		cachedOutput.writeIfNeeded(path, bytes, Hashing.sha256().hashBytes(bytes));
	}
}
