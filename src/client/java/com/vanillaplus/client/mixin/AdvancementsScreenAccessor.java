package com.vanillaplus.client.mixin;

import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The tab the player is looking at, so the screen buttons know what is hovered. */
@Mixin(AdvancementsScreen.class)
public interface AdvancementsScreenAccessor {
	@Accessor("selectedTab")
	AdvancementTab vanillaplus$selectedTab();
}
