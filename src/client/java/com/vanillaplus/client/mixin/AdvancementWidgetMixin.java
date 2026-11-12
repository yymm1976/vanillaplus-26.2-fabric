package com.vanillaplus.client.mixin;

import com.vanillaplus.knowledge.KnowledgeGraph;
import com.vanillaplus.knowledge.KnowledgeNode;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.advancements.AdvancementWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * 已完成节点的悬停说明展示准确操作、配方、消耗和限制 (design 2.1.3).
 *
 * <p>Vanilla renders one description for a node forever, so the clue an
 * unfinished node must show and the exact operation a finished node must show
 * cannot both live in the advancement JSON. The clue is what the JSON carries;
 * this mixin swaps in the done text — which the server never repeats in chat,
 * the action bar, item tooltips or a written book (design 2.1.4) — as soon as
 * the client's own progress says the node is complete.
 */
@Mixin(AdvancementWidget.class)
public abstract class AdvancementWidgetMixin implements com.vanillaplus.client.knowledge.KnowledgeDescriptionPages {
	/** Vanilla's own wrap width for a description line. */
	@Unique
	private static final int VANILLAPLUS_TEXT_WIDTH = 200;

	@Shadow
	@Final
	@Mutable
	private List<FormattedCharSequence> description;

	@Shadow
	@Final
	private AdvancementNode advancementNode;

	@Shadow
	private AdvancementProgress progress;
	@Shadow @Final private int width;
	@Unique private int vanillaplus$page;

	@Unique
	private List<FormattedCharSequence> vanillaplus$clue;

	@Unique
	private List<FormattedCharSequence> vanillaplus$done;

	@Inject(method = "<init>", at = @At("RETURN"))
	private void vanillaplus$prepareDoneText(CallbackInfo ci) {
		this.vanillaplus$clue = this.description;
		KnowledgeNode node = vanillaplus$node();
		if (node == null) {
			return;
		}
		this.vanillaplus$done = Minecraft.getInstance().font.split(
				Component.translatable(KnowledgeGraph.doneKey(node)), Math.max(50, Math.min(VANILLAPLUS_TEXT_WIDTH, this.width - 10)));
	}

	@Inject(method = "extractHover", at = @At("HEAD"))
	private void vanillaplus$swapDoneText(CallbackInfo ci) {
		if (this.vanillaplus$done == null) {
			return;
		}
		boolean done = this.progress != null && this.progress.isDone();
		if (!done || !vanillaplus$hasPages()) {
			this.description = done ? this.vanillaplus$done : this.vanillaplus$clue;
			return;
		}
		int pageSize = vanillaplus$pageSize();
		int pages = (vanillaplus$done.size() + pageSize - 1) / pageSize;
		vanillaplus$page = Math.clamp(vanillaplus$page, 0, pages - 1);
		int start = vanillaplus$page * pageSize;
		var lines = new java.util.ArrayList<>(vanillaplus$done.subList(start, Math.min(start + pageSize, vanillaplus$done.size())));
		lines.add(Component.translatable("vanillaplus.advancement.pages", vanillaplus$page + 1, pages).getVisualOrderText());
		this.description = lines;
	}
	@Unique private int vanillaplus$pageSize() {
		return Math.max(2, Math.min(12, (Minecraft.getInstance().getWindow().getGuiScaledHeight() - 100) / 9));
	}
	@Override public boolean vanillaplus$hasPages() {
		return progress != null && progress.isDone() && vanillaplus$done != null && vanillaplus$done.size() > vanillaplus$pageSize();
	}
	@Override public void vanillaplus$changePage(int direction) {
		if (!vanillaplus$hasPages()) return;
		int pages = (vanillaplus$done.size() + vanillaplus$pageSize() - 1) / vanillaplus$pageSize();
		vanillaplus$page = Math.clamp(vanillaplus$page + direction, 0, pages - 1);
	}

	@Unique
	private KnowledgeNode vanillaplus$node() {
		if (this.advancementNode == null) {
			return null;
		}
		var id = this.advancementNode.holder().id();
		if (!id.getNamespace().equals(com.vanillaplus.VanillaPlusMod.MOD_ID)) {
			return null;
		}
		return KnowledgeGraph.get(id.getPath());
	}
}
