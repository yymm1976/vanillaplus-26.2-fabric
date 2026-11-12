package com.vanillaplus.item;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

/**
 * Central list of VanillaPlus item IDs.
 *
 * <p>Names use the English snake_case scheme approved by the user.
 * These are data-layer constants; actual registration happens when the
 * corresponding systems are implemented.
 */
public final class ModItemKeys {
	private ModItemKeys() {
	}

	// Special arrows (blueprint section 7.2)
	public static final ResourceKey<Item> AMETHYST_ARROW = ModItemIds.create("amethyst_arrow");
	public static final ResourceKey<Item> SLIME_ARROW = ModItemIds.create("slime_arrow");
	public static final ResourceKey<Item> TORCH_ARROW = ModItemIds.create("torch_arrow");
	public static final ResourceKey<Item> WIND_BURST_ARROW = ModItemIds.create("wind_burst_arrow");

	// High-level utility items (blueprint sections 4.3 and 7.1)
	public static final ResourceKey<Item> LEY_LINE_MAP = ModItemIds.create("ley_line_map");
	public static final ResourceKey<Item> LOST_ALCHEMY_NOTES = ModItemIds.create("lost_alchemy_notes");

	// New pottery sherds (blueprint section 4.1)
	public static final ResourceKey<Item> CAULDRON_FLAME_SHERD = ModItemIds.create("cauldron_flame_sherd");
	public static final ResourceKey<Item> SWORD_BOOK_SHERD = ModItemIds.create("sword_book_sherd");

	// Rare screaming goat horn (blueprint section 6.3)
	public static final ResourceKey<Item> RARE_GOAT_HORN = ModItemIds.create("rare_goat_horn");
	public static final ResourceKey<Item> BULWARK_SHIELD = ModItemIds.create("bulwark_shield");
	public static final ResourceKey<Item> WATERPROOF_TORCH = ModItemIds.create("waterproof_torch");
}
