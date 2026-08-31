package com.vanillaplus.datagen;

import com.vanillaplus.item.ModItems;
import com.vanillaplus.tag.ModItemTags;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagAppender;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;

import java.util.concurrent.CompletableFuture;

/**
 * Generates VanillaPlus item tags.
 */
public class VanillaPlusItemTagProvider extends FabricTagsProvider.ItemTagsProvider {
	public VanillaPlusItemTagProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
		super(output, registriesFuture);
	}

	@Override
	protected void addTags(HolderLookup.Provider wrapperLookup) {
		FabricTagAppender<Item> equipment = (FabricTagAppender<Item>) builder(ModItemTags.EQUIPMENT);
		equipment.forceAddTag(ItemTags.SWORDS);
		equipment.forceAddTag(ItemTags.PICKAXES);
		equipment.forceAddTag(ItemTags.AXES);
		equipment.forceAddTag(ItemTags.SHOVELS);
		equipment.forceAddTag(ItemTags.HOES);
		equipment.forceAddTag(ItemTags.HEAD_ARMOR);
		equipment.forceAddTag(ItemTags.CHEST_ARMOR);
		equipment.forceAddTag(ItemTags.LEG_ARMOR);
		equipment.forceAddTag(ItemTags.FOOT_ARMOR);

		// Bows and crossbows only accept items in #minecraft:arrows.
		builder(ItemTags.ARROWS)
				.add(key(ModItems.AMETHYST_ARROW), key(ModItems.SLIME_ARROW),
						key(ModItems.TORCH_ARROW), key(ModItems.WIND_BURST_ARROW));

		// Widens the smithing table addition slot; the real per-item pairing is
		// enforced at runtime by the REPAIRABLE component.
		FabricTagAppender<Item> materials = (FabricTagAppender<Item>) builder(ModItemTags.REFORGE_MATERIALS);
		materials.forceAddTag(ItemTags.WOODEN_TOOL_MATERIALS);
		materials.forceAddTag(ItemTags.STONE_TOOL_MATERIALS);
		materials.forceAddTag(ItemTags.GOLD_TOOL_MATERIALS);
		materials.forceAddTag(ItemTags.COPPER_TOOL_MATERIALS);
		materials.forceAddTag(ItemTags.IRON_TOOL_MATERIALS);
		materials.forceAddTag(ItemTags.DIAMOND_TOOL_MATERIALS);
		materials.forceAddTag(ItemTags.NETHERITE_TOOL_MATERIALS);
		materials.forceAddTag(ItemTags.REPAIRS_LEATHER_ARMOR);
		materials.forceAddTag(ItemTags.REPAIRS_CHAIN_ARMOR);
		materials.forceAddTag(ItemTags.REPAIRS_COPPER_ARMOR);
		materials.forceAddTag(ItemTags.REPAIRS_IRON_ARMOR);
		materials.forceAddTag(ItemTags.REPAIRS_GOLD_ARMOR);
		materials.forceAddTag(ItemTags.REPAIRS_DIAMOND_ARMOR);
		materials.forceAddTag(ItemTags.REPAIRS_NETHERITE_ARMOR);

		builder(ModItemTags.LUCK_BASIC_LOOT)
				.add(key(Items.RAW_IRON), key(Items.RAW_COPPER), key(Items.RAW_GOLD),
						key(Items.IRON_INGOT), key(Items.COPPER_INGOT), key(Items.GOLD_INGOT),
						key(Items.IRON_NUGGET), key(Items.GOLD_NUGGET), key(Items.COAL), key(Items.CHARCOAL),
						key(Items.FLINT), key(Items.WHEAT), key(Items.BREAD), key(Items.CARROT), key(Items.POTATO),
						key(Items.BEETROOT), key(Items.APPLE), key(Items.MELON_SLICE),
						key(Items.COOKED_BEEF), key(Items.COOKED_PORKCHOP), key(Items.COOKED_CHICKEN),
						key(Items.COOKED_MUTTON), key(Items.COOKED_COD), key(Items.COOKED_SALMON),
						key(Items.OAK_LOG), key(Items.SPRUCE_LOG), key(Items.BIRCH_LOG), key(Items.JUNGLE_LOG),
						key(Items.ACACIA_LOG), key(Items.DARK_OAK_LOG), key(Items.MANGROVE_LOG), key(Items.CHERRY_LOG),
						key(Items.PALE_OAK_LOG), key(Items.COBBLESTONE), key(Items.STONE), key(Items.GRAVEL),
						key(Items.SAND), key(Items.CLAY_BALL), key(Items.BONE), key(Items.STRING), key(Items.LEATHER),
						key(Items.FEATHER));
	}


	private ResourceKey<Item> key(Item item) {
		return BuiltInRegistries.ITEM.getResourceKey(item).orElseThrow();
	}
}
