package com.vanillaplus.potion;

import net.fabricmc.fabric.api.registry.FabricPotionBrewingBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.Potions;

/**
 * Brewing recipes for unkind alchemy and extreme luck.
 *
 * <p>Blueprint section 7.1: “不祥之瓶放入酿造台”，以及
 * “平凡药水 + 兔子脚 = 幸运药水（不用粗制药水）”。
 */
public final class ModBrewingRecipes {
	private ModBrewingRecipes() {
	}

	public static void init() {
		FabricPotionBrewingBuilder.BUILD.register(builder -> {
			builder.addMix(holder(Potions.MUNDANE), Items.RABBIT_FOOT, holder(Potions.LUCK));

			builder.addMix(holder(Potions.STRENGTH), Items.OMINOUS_BOTTLE, holder(ModPotions.FRENZY));
			builder.addMix(holder(Potions.FIRE_RESISTANCE), Items.OMINOUS_BOTTLE, holder(ModPotions.LAVA_BLOOD));
			builder.addMix(holder(Potions.INVISIBILITY), Items.OMINOUS_BOTTLE, holder(ModPotions.VOID_CLOAK));
			builder.addMix(holder(Potions.LEAPING), Items.OMINOUS_BOTTLE, holder(ModPotions.GRAVITY_SHIFT));
			builder.addMix(holder(Potions.LUCK), Items.OMINOUS_BOTTLE, holder(ModPotions.EXTREME_LUCK));
			builder.addMix(holder(Potions.LONG_STRENGTH), Items.OMINOUS_BOTTLE, holder(ModPotions.FRENZY));
			builder.addMix(holder(Potions.STRONG_STRENGTH), Items.OMINOUS_BOTTLE, holder(ModPotions.FRENZY));
			builder.addMix(holder(Potions.LONG_FIRE_RESISTANCE), Items.OMINOUS_BOTTLE, holder(ModPotions.LAVA_BLOOD));
			builder.addMix(holder(Potions.LONG_INVISIBILITY), Items.OMINOUS_BOTTLE, holder(ModPotions.VOID_CLOAK));
			builder.addMix(holder(Potions.LONG_LEAPING), Items.OMINOUS_BOTTLE, holder(ModPotions.GRAVITY_SHIFT));
			builder.addMix(holder(Potions.STRONG_LEAPING), Items.OMINOUS_BOTTLE, holder(ModPotions.GRAVITY_SHIFT));

			// 碎裂药水: the turtle-master mirror (blueprint v0.10). The
			// corruption step reuses vanilla's own corruption language
			// (fermented spider eye), the redstone/glowstone steps mirror the
			// turtle chain's explicit long/strong pairs — vanilla has no
			// generic upgrade path, every long/strong mix is a written pair.
			builder.addMix(holder(Potions.TURTLE_MASTER), Items.FERMENTED_SPIDER_EYE, holder(ModPotions.SUNDERING));
			builder.addMix(holder(ModPotions.SUNDERING), Items.REDSTONE, holder(ModPotions.LONG_SUNDERING));
			builder.addMix(holder(ModPotions.SUNDERING), Items.GLOWSTONE_DUST, holder(ModPotions.STRONG_SUNDERING));
		});
	}

	private static Holder<Potion> holder(Holder<Potion> holder) {
		return holder;
	}

	private static Holder<Potion> holder(net.minecraft.resources.ResourceKey<Potion> key) {
		return BuiltInRegistries.POTION.wrapAsHolder(BuiltInRegistries.POTION.getValueOrThrow(key));
	}
}
