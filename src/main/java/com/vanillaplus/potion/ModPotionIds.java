package com.vanillaplus.potion;

import com.vanillaplus.VanillaPlusMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.alchemy.Potion;

/**
 * Potion ID factory for VanillaPlus custom potions.
 */
public final class ModPotionIds {
	private ModPotionIds() {
	}

	public static ResourceKey<Potion> create(String name) {
		return ResourceKey.create(Registries.POTION, VanillaPlusMod.id(name));
	}
}
