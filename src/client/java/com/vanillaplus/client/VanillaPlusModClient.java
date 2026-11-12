package com.vanillaplus.client;

import com.vanillaplus.VanillaPlusMod;
import com.vanillaplus.client.hud.EquipmentStatusHud;
import com.vanillaplus.client.combat.ParryPose;
import com.vanillaplus.client.fletching.FletchingScreen;
import com.vanillaplus.fletching.ModMenus;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.gui.screens.MenuScreens;

public class VanillaPlusModClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		MenuScreens.register(ModMenus.COMMISSION, com.vanillaplus.client.world.CommissionScreen::new);
		MenuScreens.register(ModMenus.COOP, com.vanillaplus.client.world.CoopScreen::new);
		// Ley-line info lives on the held map surface (waypoint decorations),
		// not on a screen panel: the round-14 report's "black area" WAS the
		// panel, and the user ruled the display belongs in the hand (round 15).
		EquipmentStatusHud.init();
		ParryPose.register();
		// The fletching bench screen (AW-opened private registration, 26.2).
		MenuScreens.register(ModMenus.FLETCHING, FletchingScreen::new);
		// The liquid-experience payment chooser (design 4.2).
		MenuScreens.register(ModMenus.XP_PAYMENT,
				com.vanillaplus.client.cauldron.XpPaymentScreen::new);
		// The goat horn ritual chooser (design 5).
		MenuScreens.register(ModMenus.RITUAL, com.vanillaplus.client.world.RitualScreen::new);
		HudElementRegistry.addLast(VanillaPlusMod.id("equipment_status"), new EquipmentStatusHud());
		HudElementRegistry.addLast(VanillaPlusMod.id("ley_line_info"), new com.vanillaplus.client.hud.LeyLineInfoHud());
		VanillaPlusMod.LOGGER.info("VanillaPlus client initialized");
	}
}
