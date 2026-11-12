package com.vanillaplus.datagen;

import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;

/**
 * Data generation entrypoint.
 *
 * <p>Corresponds to development prompt stage 2: data layer &amp; registration framework.
 * Providers will be added as the data-driven content is confirmed.
 */
public class VanillaPlusDataGenerator implements DataGeneratorEntrypoint {
	@Override
	public void onInitializeDataGenerator(FabricDataGenerator fabricDataGenerator) {
		FabricDataGenerator.Pack pack = fabricDataGenerator.createPack();

		pack.addProvider(VanillaPlusItemTagProvider::new);
		pack.addProvider(VanillaPlusRecipeProvider::new);
		pack.addProvider(VanillaPlusRecipeOverrideProvider::new);
		pack.addProvider(VanillaPlusModelProvider::new);
		pack.addProvider(VanillaPlusLootProvider::new);
		pack.addProvider(VanillaPlusReforgeRecipeProvider::new);
		pack.addProvider(VanillaPlusAdvancementProvider::new);
		pack.addProvider(VanillaPlusEnglishLanguageProvider::new);
		pack.addProvider(VanillaPlusChineseLanguageProvider::new);
	}
}
