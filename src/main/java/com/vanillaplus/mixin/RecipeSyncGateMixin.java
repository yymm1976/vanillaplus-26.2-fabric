package com.vanillaplus.mixin;

import com.vanillaplus.VanillaPlusMod;
import com.vanillaplus.knowledge.CraftGates;
import net.fabricmc.fabric.impl.recipe.sync.ClientboundRecipeSyncPayload;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Hides gated recipes from the per-player recipe sync (round-15: JEI showed
 * the enchanted golden apple craft without the dragon kill).
 *
 * <p>No JEI integration: JEI takes its recipes through Fabric's recipe-sync
 * payload (it calls {@code RecipeSynchronization.synchronizeRecipeSerializer}
 * itself), so filtering the payload the server builds for each player hides a
 * recipe from JEI and the recipe book at once, while the actual craft stays
 * gated server-side by {@code CraftingMenuMixin}/{@code CrafterBlockMixin}
 * regardless. The gate mirrors those two hooks: same recipe, same advancement.
 *
 * <p>The redirect sits on {@code ServerPlayNetworking.send(player, payload)}
 * inside {@code RecipeSyncImpl.sendRecipes}, so the player who is about to
 * receive the payload is a direct argument — no thread state needed.
 */
@Mixin(targets = "net.fabricmc.fabric.impl.recipe.sync.RecipeSyncImpl")
public class RecipeSyncGateMixin {
	/**
	 * The view half of the gates {@code CraftingMenuMixin} and
	 * {@code CrafterBlockMixin} enforce: a recipe the player may not assemble is
	 * not sent to them either, so neither the recipe book nor a recipe viewer
	 * offers it.
	 */

	@Redirect(
			method = "sendRecipes",
			at = @At(value = "INVOKE",
					target = "Lnet/fabricmc/fabric/api/networking/v1/ServerPlayNetworking;send(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;)V"))
	private static void vanillaplus$gateSyncedRecipes(ServerPlayer player,
			net.minecraft.network.protocol.common.custom.CustomPacketPayload payload) {
		if (payload instanceof ClientboundRecipeSyncPayload sync) {
			boolean removed = false;
			List<ClientboundRecipeSyncPayload.Entry> kept = new ArrayList<>(sync.entries().size());
			for (var entry : sync.entries()) {
				List<RecipeHolder<?>> recipes = new ArrayList<>(entry.recipes().size());
				for (RecipeHolder<?> holder : entry.recipes()) {
					if (CraftGates.maySeeRecipe(player, holder.id())) {
						recipes.add(holder);
					} else removed = true;
				}
				if (!recipes.isEmpty()) {
					kept.add(new ClientboundRecipeSyncPayload.Entry(entry.serializer(), recipes));
				}
			}
			if (removed) {
				payload = new ClientboundRecipeSyncPayload(kept);
			}
		}
		net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(player, payload);
	}
}
