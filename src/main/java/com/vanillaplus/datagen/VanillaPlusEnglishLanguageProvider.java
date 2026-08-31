package com.vanillaplus.datagen;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;
import net.minecraft.core.HolderLookup;

import java.util.concurrent.CompletableFuture;

public class VanillaPlusEnglishLanguageProvider extends FabricLanguageProvider {
	public VanillaPlusEnglishLanguageProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
		super(output, "en_us", registriesFuture);
	}

	@Override
	public void generateTranslations(HolderLookup.Provider registryLookup, TranslationBuilder builder) {
		builder.add("itemGroup.vanillaplus", "VanillaPlus");
		builder.add("item.vanillaplus.amethyst_arrow", "Amethyst Arrow");
		builder.add("item.vanillaplus.slime_arrow", "Slime Arrow");
		builder.add("item.vanillaplus.torch_arrow", "Torch Arrow");
		builder.add("item.vanillaplus.wind_burst_arrow", "Wind Burst Arrow");
		builder.add("item.vanillaplus.ley_line_map", "Ley Line Map");
		builder.add("item.vanillaplus.lost_alchemy_notes", "Lost Alchemy Notes");
		builder.add("item.vanillaplus.cauldron_flame_sherd", "Cauldron Flame Pottery Sherd");
		builder.add("item.vanillaplus.sword_book_sherd", "Sword & Book Pottery Sherd");
		builder.add("item.vanillaplus.rare_goat_horn", "Screaming Goat Horn");
		builder.add("effect.vanillaplus.frenzy", "Frenzy");
		builder.add("effect.vanillaplus.lava_blood", "Lava Blood");
		builder.add("effect.vanillaplus.void_cloak", "Void Cloak");
		builder.add("effect.vanillaplus.gravity_shift", "Gravity Shift");
		builder.add("effect.vanillaplus.deep_frost", "Deep Frost");
		builder.add("effect.vanillaplus.thorns_aura", "Thorns Aura");
		builder.add("effect.vanillaplus.vulnerability", "Resistance Reduction");

		addPotionForms(builder, "frenzy", "Frenzy");
		addPotionForms(builder, "lava_blood", "Lava Blood");
		addPotionForms(builder, "void_cloak", "Void Cloak");
		addPotionForms(builder, "gravity_shift", "Gravity Shift");
		addPotionForms(builder, "extreme_luck", "Extreme Luck");
		addPotionForms(builder, "sundering", "Sundering");
		addPotionForms(builder, "long_sundering", "Long Sundering");
		addPotionForms(builder, "strong_sundering", "Strong Sundering");

		builder.add("vanillaplus.hud.broken", "Broken");
		builder.add("vanillaplus.hud.ley_line_map.title", "Ley Line Map");
		builder.add("vanillaplus.hud.ley_line_map.waypoints", "Waypoints: %s");
		builder.add("vanillaplus.hud.ley_line_map.selected", "Selected: %s");
		builder.add("vanillaplus.hud.ley_line_map.dimension", "Dim: %s");
		builder.add("vanillaplus.hud.ley_line_map.distance", "Dist: %s");
		builder.add("vanillaplus.hud.ley_line_map.other_dimension", "Dist: another dimension");
		builder.add("vanillaplus.hud.ley_line_map.mark_hint", "Right-click ground to mark");
		builder.add("vanillaplus.hud.ley_line_map.cycle_hint", "Sneak + right-click to cycle");
		builder.add("vanillaplus.book.alchemy_notes.page1",
				"A fresh rabbit foot dropped into a mundane awkward brew is all luck ever asked for.\n\n"
						+ "The ominous bottle is not only a curse. Once the raid has been survived, it keeps brewing:\n"
						+ "- Strength becomes Frenzy\n- Fire Resistance becomes Lava Blood\n"
						+ "- Invisibility becomes Void Cloak\n- Leaping becomes Gravity Shift\n"
						+ "- Luck becomes Extreme Luck");
		builder.add("vanillaplus.book.alchemy_notes.page2",
				"Every page of this trade has a price written on its back.\n\n"
						+ "Frenzy burns the arm that swings it. Lava Blood drinks the skin it protects. "
						+ "Void Cloak ends the moment you are seen. Gravity Shift answers the ground you fall to. "
						+ "And Extreme Luck is followed, without a pause, by five minutes of the worst luck of your life.");
		builder.add("vanillaplus.crisis.warning.40", "The air feels dangerous...");
		builder.add("vanillaplus.crisis.warning.70", "The world is turning frantic...");
		builder.add("tag.item.vanillaplus.luck_basic_loot", "Lucky Basic Loot");
		builder.add("tag.item.vanillaplus.equipment", "Equipment");
		builder.add("tag.item.vanillaplus.reforge_materials", "Reforge Materials");
	}

	/**
	 * Vanilla builds a potion name as {@code <item id>.effect.<potion name>}, so
	 * every form the potion can take needs its own key.
	 */
	private static void addPotionForms(TranslationBuilder builder, String potion, String name) {
		builder.add("item.minecraft.potion.effect." + potion, "Potion of " + name);
		builder.add("item.minecraft.splash_potion.effect." + potion, "Splash Potion of " + name);
		builder.add("item.minecraft.lingering_potion.effect." + potion, "Lingering Potion of " + name);
		builder.add("item.minecraft.tipped_arrow.effect." + potion, "Tipped Arrow of " + name);
	}
}
