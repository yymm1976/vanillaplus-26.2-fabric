package com.vanillaplus.mixin;

import com.vanillaplus.VanillaPlusMod;
import com.vanillaplus.knowledge.KnowledgeGraph;
import com.vanillaplus.knowledge.KnowledgeManager;
import com.vanillaplus.knowledge.KnowledgeNode;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.server.advancements.AdvancementVisibilityEvaluator;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Predicate;

/**
 * The v0.12 visibility rule (design 2.1.1): branch entries are visible, the
 * adjacent next layer is revealed by finishing any of its prerequisites, and
 * anything further stays hidden.
 *
 * <p>Vanilla's own evaluator reveals everything within three levels of a
 * finished node, which would show grandchildren the moment their grandparent
 * was done, and it cannot express "revealed by <em>any</em> of several
 * prerequisites". Vanilla trees are therefore left to the original code and
 * only {@code vanillaplus:*} roots take the knowledge rule.
 */
@Mixin(AdvancementVisibilityEvaluator.class)
public class AdvancementVisibilityEvaluatorMixin {
	@Inject(
			method = "evaluateVisibility(Lnet/minecraft/advancements/AdvancementNode;Ljava/util/function/Predicate;Lnet/minecraft/server/advancements/AdvancementVisibilityEvaluator$Output;)V",
			at = @At("HEAD"),
			cancellable = true)
	private static void vanillaplus$knowledgeVisibility(AdvancementNode root, Predicate<AdvancementNode> isDone,
			AdvancementVisibilityEvaluator.Output output, CallbackInfo ci) {
		ServerPlayer player = KnowledgeManager.visibilityPlayer();
		if (player == null || !root.holder().id().getNamespace().equals(VanillaPlusMod.MOD_ID)) {
			return;
		}
		visit(root, isDone, player, output);
		ci.cancel();
	}

	private static void visit(AdvancementNode node, Predicate<AdvancementNode> isDone, ServerPlayer player,
			AdvancementVisibilityEvaluator.Output output) {
		KnowledgeNode knowledge = KnowledgeGraph.get(node.holder().id().getPath());
		boolean visible;
		if (knowledge != null) {
			visible = KnowledgeManager.isRevealed(player, knowledge);
		} else {
			// Defensive: a node outside the graph (a data pack added one under
			// our namespace) keeps vanilla's own answer instead of vanishing.
			visible = node.advancement().display().isPresent()
					&& (isDone.test(node) || !node.advancement().display().get().isHidden());
		}
		output.accept(node, visible);
		for (AdvancementNode child : node.children()) {
			visit(child, isDone, player, output);
		}
	}
}
