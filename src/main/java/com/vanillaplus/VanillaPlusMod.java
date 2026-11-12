package com.vanillaplus;

import com.vanillaplus.casting.EnchantmentCastManager;
import com.vanillaplus.cauldron.CauldronHandler;
import com.vanillaplus.config.VanillaPlusConfig;
import com.vanillaplus.crisis.CrisisEvents;
import com.vanillaplus.effect.ModEffects;
import com.vanillaplus.fletching.FletchingTableHandler;
import com.vanillaplus.handler.ModServerEvents;
import com.vanillaplus.item.ModItems;
import com.vanillaplus.itemgroup.ModCreativeModeTabs;
import com.vanillaplus.archaeology.GrindstoneHandler;
import com.vanillaplus.mapexplorer.LeyLineMapHandler;
import com.vanillaplus.potion.ModBrewingRecipes;
import com.vanillaplus.potion.ModPotions;
import com.vanillaplus.world.GoatHornHandler;
import net.fabricmc.api.ModInitializer;

import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class VanillaPlusMod implements ModInitializer {
	public static final String MOD_ID = "vanillaplus";

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// This code runs as soon as Minecraft is in a mod-load-ready state.
		// However, some things (like resources) may still be uninitialized.
		// Proceed with mild caution.

		VanillaPlusConfig.load();
		ModEffects.registerAll();
		ModItems.registerAll();
		ModCreativeModeTabs.registerAll();
		ModPotions.registerAll();
		ModBrewingRecipes.init();
		CrisisEvents.init();
		CauldronHandler.init();
		com.vanillaplus.expansion.SoulFission.init();
		com.vanillaplus.expansion.OceanRelic.init();
		com.vanillaplus.expansion.SettlementEcology.init();
		FletchingTableHandler.init();
		LeyLineMapHandler.init();
		GrindstoneHandler.init();
		GoatHornHandler.init();
		com.vanillaplus.knowledge.KnowledgeRuntime.init();
		com.vanillaplus.knowledge.KnowledgeSharing.init();
		com.vanillaplus.net.KnowledgeNetwork.init();
		ModServerEvents.init();
		EnchantmentCastManager.init();

		LOGGER.info("VanillaPlus mod initialized for Minecraft 26.2");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
