package com.vanillaplus.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.vanillaplus.knowledge.KnowledgeManager;
import com.vanillaplus.knowledge.KnowledgeGraph;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Refresh both granting and revoking the dragon gate within the same session. */
@Mixin(PlayerAdvancements.class)
public class PlayerAdvancementsMixin {
	@Shadow private ServerPlayer player;

	/**
	 * Carries the player across the static visibility evaluator (round-16): the
	 * v0.12 rule needs per-player preview state, and {@code flushDirty} is the
	 * only caller. Cleared on every return path, so a leaked thread-local can
	 * never let another player's preview rights decide someone else's tree.
	 */
	@WrapMethod(method = "flushDirty")
	private void vanillaplus$withVisibilityPlayer(ServerPlayer player, boolean showAdvancements, Operation<Void> original) {
		ServerPlayer previous = KnowledgeManager.visibilityPlayer();
		KnowledgeManager.setVisibilityPlayer(player);
		try {
			original.call(player, showAdvancements);
		} finally {
			if (previous == null) KnowledgeManager.clearVisibilityPlayer();
			else KnowledgeManager.setVisibilityPlayer(previous);
		}
	}

	@WrapMethod(method = {"award", "revoke"})
	private boolean vanillaplus$refreshRecipes(AdvancementHolder advancement, String criterion,
			Operation<Boolean> original) {
		boolean dragon = advancement.id().equals(Identifier.withDefaultNamespace(KnowledgeGraph.VANILLA_DRAGON_KILL));
		boolean knowledgeFact = dragon
				|| advancement.id().equals(Identifier.withDefaultNamespace(KnowledgeGraph.VANILLA_RAID_WIN))
				|| advancement.id().equals(Identifier.withDefaultNamespace(KnowledgeGraph.VANILLA_ENCHANT_ITEM));
		if (!knowledgeFact) {
			return original.call(advancement, criterion);
		}
		PlayerAdvancements self = (PlayerAdvancements) (Object) this;
		boolean wasDone = self.getOrStartProgress(advancement).isDone();
		boolean changed = original.call(advancement, criterion);
		if (wasDone != self.getOrStartProgress(advancement).isDone()) {
			KnowledgeManager.state(player).invalidate();
			if (dragon && player.connection != null) RecipeSyncInvoker.vanillaplus$sendRecipes(player, false);
		}
		return changed;
	}
}
