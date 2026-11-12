package com.vanillaplus.archaeology;

import net.minecraft.world.entity.player.Player;

public interface PrecisionStripAccess {
	boolean vanillaplus$stripUnlocked();
	boolean vanillaplus$isStripRecipe();
	boolean vanillaplus$canTakeStrip(Player player);
	void vanillaplus$takeStrip(Player player);
	int vanillaplus$sourceMask();
	int vanillaplus$selectedSource();
}
