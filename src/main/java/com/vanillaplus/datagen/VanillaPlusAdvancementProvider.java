package com.vanillaplus.datagen;

import com.vanillaplus.VanillaPlusMod;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricAdvancementProvider;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.advancements.triggers.Criterion;
import net.minecraft.advancements.triggers.ImpossibleTrigger;
import net.minecraft.advancements.triggers.InventoryChangeTrigger;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

public class VanillaPlusAdvancementProvider extends FabricAdvancementProvider {
	public VanillaPlusAdvancementProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
		super(output, registriesFuture);
	}

	@Override
	public void generateAdvancement(HolderLookup.Provider registries, Consumer<AdvancementHolder> consumer) {
		consumer.accept(simple(VanillaPlusMod.id("unlock/elemental"), Items.FIRE_CHARGE));
		consumer.accept(simple(VanillaPlusMod.id("unlock/tactical"), Items.SHIELD));
		consumer.accept(simple(VanillaPlusMod.id("unlock/ranged"), Items.BOW));
		consumer.accept(simple(VanillaPlusMod.id("unlock/forbidden"), Items.OMINOUS_BOTTLE));
		consumer.accept(simple(VanillaPlusMod.id("unlock/cauldron_archeology"),
				net.minecraft.core.registries.BuiltInRegistries.ITEM.getValueOrThrow(
						com.vanillaplus.item.ModItemKeys.CAULDRON_FLAME_SHERD)));
		consumer.accept(simple(VanillaPlusMod.id("unlock/grindstone_archeology"),
				net.minecraft.core.registries.BuiltInRegistries.ITEM.getValueOrThrow(
						com.vanillaplus.item.ModItemKeys.SWORD_BOOK_SHERD)));

		// Awarded only by ConversionHandler. The vanilla impossible trigger can
		// never fire from gameplay, so the flag stays a real flag.
		consumer.accept(Advancement.Builder.advancement()
				.addCriterion("impossible", new Criterion<>(CriteriaTriggers.IMPOSSIBLE, new ImpossibleTrigger.TriggerInstance()))
				.build(VanillaPlusMod.id("conversion/observed")));
	}

	private static AdvancementHolder simple(Identifier id, ItemLike item) {
		return Advancement.Builder.advancement()
				.addCriterion("has_item", InventoryChangeTrigger.TriggerInstance.hasItems(item))
				.build(id);
	}
}
