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
 * Reforge recipes for the two archaeology sherds (blueprint 5.1: 模板槽=陶片,
 * 基础槽=损坏装备, 附加槽=原装备材料).
 *
 * <p>Vanilla smithing recipes cannot express "clear the broken component and
 * restore one durability point", so these recipes exist for two reasons: the
 * template slot must accept the sherd, and the base/addition slots must accept
 * every equipment and repair-material item. {@code SmithingMenuMixin} owns the
 * result whenever one of the VanillaPlus sherds sits in the template slot.
 */
public class VanillaPlusReforgeRecipeProvider implements DataProvider {
	private static final String[] SHERDS = {
			"cauldron_flame_sherd",
			"sword_book_sherd",
	};

	private static final String[] PATTERNS = {
			"minecraft:flow",
			"minecraft:spire",
	};

	private final FabricPackOutput output;

	public VanillaPlusReforgeRecipeProvider(FabricPackOutput output) {
		this.output = output;
	}

	@Override
	public CompletableFuture<?> run(CachedOutput cachedOutput) {
		return CompletableFuture.runAsync(() -> {
			try {
				for (int i = 0; i < SHERDS.length; i++) {
					write(cachedOutput, "reforge_" + SHERDS[i], SHERDS[i], PATTERNS[i]);
				}
			} catch (IOException e) {
				throw new RuntimeException("Failed to generate reforge recipes", e);
			}
		});
	}

	private void write(CachedOutput cachedOutput, String name, String sherd, String pattern) throws IOException {
		String json = """
				{
				  "type": "minecraft:smithing_trim",
				  "template": "vanillaplus:%s",
				  "base": "#vanillaplus:equipment",
				  "addition": "#vanillaplus:reforge_materials",
				  "pattern": "%s"
				}
				""".formatted(sherd, pattern);
		Path path = output.getOutputFolder().resolve("data/vanillaplus/recipe/" + name + ".json");
		Files.createDirectories(path.getParent());
		byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
		cachedOutput.writeIfNeeded(path, bytes, Hashing.sha256().hashBytes(bytes));
	}

	@Override
	public String getName() {
		return "VanillaPlus/ReforgeRecipes";
	}
}
