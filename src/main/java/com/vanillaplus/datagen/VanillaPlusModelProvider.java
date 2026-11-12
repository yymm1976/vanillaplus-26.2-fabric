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
 * <p>The models reference the mod textures shipped in src/main/resources;
 * shield GUI artwork and placed torch textures use their own resource paths.
 */
public class VanillaPlusModelProvider implements DataProvider {
	private final FabricPackOutput output;
	private static final Map<String, String[]> ITEMS = new LinkedHashMap<>();

	static {
		ITEMS.put("amethyst_arrow", new String[] { "vanillaplus:item/amethyst_arrow", null });
		ITEMS.put("slime_arrow", new String[] { "vanillaplus:item/slime_arrow", null });
		ITEMS.put("torch_arrow", new String[] { "vanillaplus:item/torch_arrow", null });
		ITEMS.put("wind_burst_arrow", new String[] { "vanillaplus:item/wind_burst_arrow", null });
		ITEMS.put("ley_line_map", new String[] { "vanillaplus:item/ley_line_map", null });
		ITEMS.put("lost_alchemy_notes", new String[] { "vanillaplus:item/lost_alchemy_notes", null });
		ITEMS.put("cauldron_flame_sherd", new String[] { "vanillaplus:item/cauldron_flame_sherd", null });
		ITEMS.put("sword_book_sherd", new String[] { "vanillaplus:item/sword_book_sherd", null });
		ITEMS.put("rare_goat_horn", new String[] { "vanillaplus:item/rare_goat_horn", null });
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
				write(cachedOutput, output.getOutputFolder().resolve("assets/vanillaplus/models/item/bulwark_shield_icon.json"), """
{
  "parent": "minecraft:item/generated",
  "textures": {
    "layer0": "vanillaplus:item/bulwark_shield"
  }
}
""");
				write(cachedOutput, output.getOutputFolder().resolve("assets/vanillaplus/items/bulwark_shield.json"), """
{
  "model": {
    "type": "minecraft:select",
    "property": "minecraft:display_context",
    "cases": [
      {
        "when": "gui",
        "model": {
          "type": "minecraft:model",
          "model": "vanillaplus:item/bulwark_shield_icon"
        }
      }
    ],
    "fallback": {
      "type": "minecraft:condition",
      "on_false": {
        "type": "minecraft:special",
        "base": "vanillaplus:item/bulwark_shield",
        "model": {
          "type": "minecraft:shield"
        }
      },
      "on_true": {
        "type": "minecraft:special",
        "base": "vanillaplus:item/bulwark_shield_blocking",
        "model": {
          "type": "minecraft:shield"
        }
      },
      "property": "minecraft:using_item",
      "transformation": {
        "left_rotation": [
          0.0,
          0.0,
          0.0,
          1.0
        ],
        "right_rotation": [
          0.0,
          0.0,
          0.0,
          1.0
        ],
        "scale": [
          1.0,
          -1.0,
          -1.0
        ],
        "translation": [
          0.0,
          0.0,
          0.0
        ]
      }
    }
  }
}
""");
				write(cachedOutput, output.getOutputFolder().resolve("assets/vanillaplus/models/item/bulwark_shield.json"), """
{
  "parent": "minecraft:item/shield",
  "display": {
    "gui": {
      "rotation": [
        15,
        -25,
        -5
      ],
      "translation": [
        2,
        3,
        0
      ],
      "scale": [
        0.8,
        0.8,
        0.8
      ]
    }
  }
}
""");
				write(cachedOutput, output.getOutputFolder().resolve("assets/vanillaplus/models/item/bulwark_shield_blocking.json"), """
{
  "parent": "minecraft:item/shield_blocking"
}
""");
				write(cachedOutput, output.getOutputFolder().resolve("assets/vanillaplus/models/item/waterproof_torch.json"), """
{
  "parent": "minecraft:block/torch",
  "textures": {
    "torch": "vanillaplus:block/waterproof_torch"
  }
}
""");
				write(cachedOutput, output.getOutputFolder().resolve("assets/vanillaplus/models/block/waterproof_torch.json"), """
{
  "parent": "minecraft:block/template_torch",
  "textures": {
    "torch": "vanillaplus:block/waterproof_torch"
  }
}
""");
				write(cachedOutput, output.getOutputFolder().resolve("assets/vanillaplus/models/block/waterproof_wall_torch.json"), """
{
  "parent": "minecraft:block/template_torch_wall",
  "textures": {
    "torch": "vanillaplus:block/waterproof_torch"
  }
}
""");
				write(cachedOutput, output.getOutputFolder().resolve("assets/vanillaplus/items/waterproof_torch.json"), """
{
  "model": {
    "type": "minecraft:model",
    "model": "vanillaplus:item/waterproof_torch"
  }
}
""");
				write(cachedOutput, output.getOutputFolder().resolve("assets/vanillaplus/blockstates/waterproof_torch.json"), """
{
  "variants": {
    "facing=down": { "model": "vanillaplus:block/waterproof_torch" },
    "facing=up": {
      "model": "vanillaplus:block/waterproof_torch"
    },
    "facing=east": {
      "model": "vanillaplus:block/waterproof_wall_torch",
      "y": 0
    },
    "facing=south": {
      "model": "vanillaplus:block/waterproof_wall_torch",
      "y": 90
    },
    "facing=west": {
      "model": "vanillaplus:block/waterproof_wall_torch",
      "y": 180
    },
    "facing=north": {
      "model": "vanillaplus:block/waterproof_wall_torch",
      "y": 270
    }
  }
}
""");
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
