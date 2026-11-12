package com.vanillaplus.client.mixin;

import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import net.minecraft.client.gui.screens.advancements.AdvancementWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The node under the cursor — the player's way of selecting what to share. */
@Mixin(AdvancementTab.class)
public interface AdvancementTabAccessor {
	@Accessor("hovered")
	AdvancementWidget vanillaplus$hovered();
	@Accessor("widgets")
	java.util.Map<net.minecraft.advancements.AdvancementHolder, AdvancementWidget> vanillaplus$widgets();
}
