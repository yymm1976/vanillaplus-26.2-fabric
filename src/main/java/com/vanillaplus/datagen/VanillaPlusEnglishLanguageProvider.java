package com.vanillaplus.datagen;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;
import com.vanillaplus.knowledge.KnowledgeGraph;
import com.vanillaplus.knowledge.KnowledgeNode;
import net.minecraft.core.HolderLookup;

import java.util.concurrent.CompletableFuture;

public class VanillaPlusEnglishLanguageProvider extends FabricLanguageProvider {
	public VanillaPlusEnglishLanguageProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
		super(output, "en_us", registriesFuture);
	}

	@Override
	public void generateTranslations(HolderLookup.Provider registryLookup, TranslationBuilder builder) {
		KnowledgeUiTexts.add(builder, false);
		builder.add("vanillaplus.advancement.study", "Study sherds");
		builder.add("vanillaplus.advancement.share", "Share preview");
		builder.add("vanillaplus.xp_source.title", "Choose Experience Source");
		builder.add("vanillaplus.ritual.title", "Choose a Ritual");
		builder.add("vanillaplus.ritual.regular", "Reset this structure - costs 1 goat horn");
		builder.add("vanillaplus.ritual.overload", "Overload reset - costs 1 screaming goat horn");
		builder.add("vanillaplus.ritual.temple", "Awaken the monument - costs no core and no horn");
		builder.add("vanillaplus.ritual.preparing", "Preparing ritual...");
		builder.add("vanillaplus.xp_source.personal", "Personal levels - %s");
		builder.add("vanillaplus.xp_source.cauldron", "Adjacent experience cauldron - %s points");
		builder.add("vanillaplus.map.controls", "Use ground: mark | Sneak-use: select | Use air: teleport");
		builder.add("vanillaplus.map.cost", "Distance %s blocks | Cost %s levels");
		builder.add("vanillaplus.trim.functional.copper", "Functional trim: +0.5 block & entity reach per piece");
		builder.add("vanillaplus.trim.functional.redstone", "Functional trim: +10% attack speed per piece");
		builder.add("vanillaplus.trim.functional.iron", "Functional trim: +0.25 knockback resistance per piece");
		builder.add("vanillaplus.trim.functional.emerald", "Functional trim: luck bonus per piece");
		builder.add("item.vanillaplus.bulwark_shield", "Bulwark Shield");
		builder.add("item.vanillaplus.waterproof_torch", "Waterproof Torch");
		builder.add("block.vanillaplus.waterproof_torch", "Waterproof Torch");
		builder.add("entity.vanillaplus.relic_guardian", "Abyssal Elder Guardian");
		builder.add("death.attack.vanillaplus.electric", "%1$s was electrocuted");
		builder.add("death.attack.vanillaplus.electric.player", "%1$s was electrocuted by %2$s");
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

		addKnowledge(builder);
	}

	/** v0.12 knowledge tree text: title, pre-completion clue and done description. */
	private static void addKnowledge(TranslationBuilder builder) {
		for (var entry : KnowledgeTexts.all().entrySet()) {
			KnowledgeNode node = KnowledgeGraph.get(entry.getKey());
			if (node == null) {
				continue;
			}
			builder.add(KnowledgeGraph.titleKey(node), entry.getValue().enTitle());
			builder.add(KnowledgeGraph.descriptionKey(node), entry.getValue().enClue());
			builder.add(KnowledgeGraph.doneKey(node), entry.getValue().enDone());
		}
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
