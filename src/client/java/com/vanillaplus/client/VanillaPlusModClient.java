package com.vanillaplus.client;

import com.vanillaplus.VanillaPlusMod;
import com.vanillaplus.client.hud.EquipmentStatusHud;
import com.vanillaplus.client.hud.LeyLineMapHud;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;

public class VanillaPlusModClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		HudElementRegistry.addLast(VanillaPlusMod.id("ley_line_map"), new LeyLineMapHud());
		EquipmentStatusHud.init();
		HudElementRegistry.addLast(VanillaPlusMod.id("equipment_status"), new EquipmentStatusHud());
		VanillaPlusMod.LOGGER.info("VanillaPlus client initialized");
	}
}