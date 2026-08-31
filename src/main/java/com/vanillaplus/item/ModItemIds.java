package com.vanillaplus.item;

import com.vanillaplus.VanillaPlusMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

/**
 * Item ID factory for the VanillaPlus mod.
 *
 * <p>Corresponds to MC 26.2 registration changes described in
 * {@code docs/MC26.2-Fabric-学习资料.md}: items are registered with
 * {@link ResourceKey}s instead of plain identifiers.
 */
public final class ModItemIds {
	private ModItemIds() {
	}

	public static ResourceKey<Item> create(String name) {
		return ResourceKey.create(Registries.ITEM, VanillaPlusMod.id(name));
	}
}
