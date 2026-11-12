package com.vanillaplus.mixin;

import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Reuses Fabric's serializer negotiation and the existing per-player gate. */
@Mixin(targets = "net.fabricmc.fabric.impl.recipe.sync.RecipeSyncImpl")
public interface RecipeSyncInvoker {
	@Invoker("sendRecipes")
	static void vanillaplus$sendRecipes(ServerPlayer player, boolean joined) {
		throw new AssertionError();
	}
}
