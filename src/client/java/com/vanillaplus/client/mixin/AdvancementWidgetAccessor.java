package com.vanillaplus.client.mixin;

import net.minecraft.advancements.AdvancementNode;
import net.minecraft.client.gui.screens.advancements.AdvancementWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Exposes which advancement a drawn widget stands for. */
@Mixin(AdvancementWidget.class)
public interface AdvancementWidgetAccessor {
	@Accessor("advancementNode")
	AdvancementNode vanillaplus$advancementNode();
	@Accessor("progress")
	net.minecraft.advancements.AdvancementProgress vanillaplus$progress();
}
