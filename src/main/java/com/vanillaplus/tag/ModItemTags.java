package com.vanillaplus.tag;

import com.vanillaplus.VanillaPlusMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/**
 * VanillaPlus item tags.
 *
 * <p>{@link #LUCK_BASIC_LOOT} defines which items are considered “basic
 * materials” for the lucky loot multiplier (user-approved whitelist).
 *
 * <p>{@link #EQUIPMENT} is the single definition of 装备: it gates the cauldron
 * processing reactions (blueprint 7.3), the broken state (5.1) and smithing
 * table reforging (5.1).
 */
public final class ModItemTags {
	private ModItemTags() {
	}

	public static final TagKey<Item> LUCK_BASIC_LOOT = TagKey.create(Registries.ITEM, VanillaPlusMod.id("luck_basic_loot"));
	public static final TagKey<Item> EQUIPMENT = TagKey.create(Registries.ITEM, VanillaPlusMod.id("equipment"));
	public static final TagKey<Item> REFORGE_MATERIALS = TagKey.create(Registries.ITEM, VanillaPlusMod.id("reforge_materials"));
}
