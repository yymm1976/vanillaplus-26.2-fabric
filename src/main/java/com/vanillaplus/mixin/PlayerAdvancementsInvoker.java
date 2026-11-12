package com.vanillaplus.mixin;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.PlayerAdvancements;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Opens {@code PlayerAdvancements#markForVisibilityUpdate} so the knowledge
 * engine can re-send the tree when a shared preview right is added: vanilla
 * only re-evaluates visibility when its own dirty sets say so, and a preview
 * lives outside those sets.
 */
@Mixin(PlayerAdvancements.class)
public interface PlayerAdvancementsInvoker {
	@Invoker("markForVisibilityUpdate")
	void vanillaplus$markForVisibilityUpdate(AdvancementHolder holder);
}
