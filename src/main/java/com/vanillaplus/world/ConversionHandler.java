package com.vanillaplus.world;

import com.vanillaplus.VanillaPlusMod;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Conversion-instant hidden progress (blueprint section 4.2).
 *
 * <p>User decision: only records hidden progress, no reward. Nearby players
 * receive the hidden advancement when a mob conversion occurs.
 */
public final class ConversionHandler {
	private ConversionHandler() {
	}

	private static final Identifier CONVERSION_ADVANCEMENT = VanillaPlusMod.id("conversion/observed");

	public static void onConversion(ServerLevel level, double x, double y, double z) {
		AdvancementHolder advancement = level.getServer().getAdvancements().get(CONVERSION_ADVANCEMENT);
		if (advancement == null) {
			return;
		}

		AABB area = new AABB(x - 16, y - 16, z - 16, x + 16, y + 16, z + 16);
		List<ServerPlayer> players = level.getEntitiesOfClass(ServerPlayer.class, area);
		for (ServerPlayer player : players) {
			player.getAdvancements().award(advancement, "impossible");
		}
	}
}
