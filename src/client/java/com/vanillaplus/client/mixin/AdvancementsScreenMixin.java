package com.vanillaplus.client.mixin;

import com.vanillaplus.VanillaPlusMod;
import com.vanillaplus.item.ModItems;
import com.vanillaplus.knowledge.KnowledgeGraph;
import com.vanillaplus.net.SharePreviewPayload;
import com.vanillaplus.net.StudySherdsPayload;
import com.vanillaplus.net.KnowledgeActionPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import net.minecraft.client.gui.screens.advancements.AdvancementWidget;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The two interactions the v0.12 design puts inside the achievement screen:
 * 研究陶片 (design 3.3) and 书分享预览 (design 6.8).
 *
 * <p>Both are drawn on the real vanilla screen — no separate book item, no task
 * HUD, no new panel. The buttons only ever name an intention; the server reads
 * the real inventory and re-confirms the node before anything is recorded.
 */
@Mixin(AdvancementsScreen.class)
public abstract class AdvancementsScreenMixin {
	@Unique
	private static final int VANILLAPLUS_BUTTON_HEIGHT = 18;
	@Unique
	private static final int VANILLAPLUS_BUTTON_WIDTH = 108;
	@Unique
	private static final int VANILLAPLUS_BUTTON_GAP = 6;
	/** Both button rows together: 18 + 3 + 18. */
	@Unique
	private static final int VANILLAPLUS_ROWS_HEIGHT = 2 * VANILLAPLUS_BUTTON_HEIGHT + 3;
	/** Gap kept between the lower row and vanilla's footer band. */
	@Unique
	private static final int VANILLAPLUS_FOOTER_MARGIN = 3;
	@Unique private String vanillaplus$selectedNode;

	@Shadow
	public int width;
	@Shadow
	public int height;
	@Shadow
	protected Font font;
	@Shadow
	private HeaderAndFooterLayout layout;

	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void vanillaplus$drawKnowledgeButtons(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
			float partialTick, CallbackInfo ci) {
		if (!vanillaplus$knowledgeTab()) return;
		String hovered = vanillaplus$hoveredNode();
		if (hovered != null) vanillaplus$selectedNode = hovered;
		boolean study = vanillaplus$canStudy();
		boolean share = vanillaplus$canShare();
		vanillaplus$drawButton(graphics, mouseX, mouseY, vanillaplus$studyX(), study,
				Component.translatable("vanillaplus.advancement.study"));
		vanillaplus$drawButton(graphics, mouseX, mouseY, vanillaplus$shareX(), share,
				Component.translatable("vanillaplus.advancement.share"));
		int secondY = vanillaplus$buttonY() + VANILLAPLUS_BUTTON_HEIGHT + 3;
		vanillaplus$drawButton(graphics, mouseX, mouseY, vanillaplus$studyX(), secondY, true,
				Component.translatable("vanillaplus.advancement.claim"));
		vanillaplus$drawButton(graphics, mouseX, mouseY, vanillaplus$shareX(), secondY, true,
				Component.translatable("vanillaplus.advancement.project"));
	}

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void vanillaplus$clickKnowledgeButtons(MouseButtonEvent event, boolean doubleClick,
			CallbackInfoReturnable<Boolean> cir) {
		if (!vanillaplus$knowledgeTab() || event.button() != 0) return;
		double mouseX = event.x();
		double mouseY = event.y();
		// A click inside the vanilla footer band stays vanilla's: the rows never
		// swallow the "Done" button even if the window is too short to hold them
		// comfortably.
		if (vanillaplus$insideFooter(mouseY)) return;
		int secondY = vanillaplus$buttonY() + VANILLAPLUS_BUTTON_HEIGHT + 3;
		if (mouseY >= secondY && mouseY < secondY + VANILLAPLUS_BUTTON_HEIGHT) {
			if (mouseX >= vanillaplus$studyX() && mouseX < vanillaplus$studyX() + VANILLAPLUS_BUTTON_WIDTH) {
				ClientPlayNetworking.send(new KnowledgeActionPayload(KnowledgeActionPayload.CLAIM));
				cir.setReturnValue(true); return;
			}
			if (mouseX >= vanillaplus$shareX() && mouseX < vanillaplus$shareX() + VANILLAPLUS_BUTTON_WIDTH) {
				ClientPlayNetworking.send(new KnowledgeActionPayload(KnowledgeActionPayload.PROJECT));
				cir.setReturnValue(true); return;
			}
		}
		if (vanillaplus$inside(mouseX, mouseY, vanillaplus$studyX()) && vanillaplus$canStudy()) {
			ClientPlayNetworking.send(new StudySherdsPayload());
			cir.setReturnValue(true);
			return;
		}
		if (vanillaplus$inside(mouseX, mouseY, vanillaplus$shareX()) && vanillaplus$canShare()) {
			String node = vanillaplus$selectedNode;
			if (node != null) {
				ClientPlayNetworking.send(new SharePreviewPayload(node));
				cir.setReturnValue(true);
			}
		}
	}

	@Unique
	private void vanillaplus$drawButton(GuiGraphicsExtractor graphics, int mouseX, int mouseY, int x,
			boolean enabled, Component label) {
		vanillaplus$drawButton(graphics, mouseX, mouseY, x, vanillaplus$buttonY(), enabled, label);
	}

	@Unique
	private void vanillaplus$drawButton(GuiGraphicsExtractor graphics, int mouseX, int mouseY, int x, int y,
			boolean enabled, Component label) {
		boolean hovered = enabled && mouseX >= x && mouseX < x + VANILLAPLUS_BUTTON_WIDTH
				&& mouseY >= y && mouseY < y + VANILLAPLUS_BUTTON_HEIGHT;
		int background = !enabled ? 0x80000000 : hovered ? 0xC0305030 : 0xC0101010;
		graphics.fill(x, y, x + VANILLAPLUS_BUTTON_WIDTH, y + VANILLAPLUS_BUTTON_HEIGHT, background);
		graphics.fill(x, y, x + VANILLAPLUS_BUTTON_WIDTH, y + 1, 0xFF808080);
		graphics.fill(x, y + VANILLAPLUS_BUTTON_HEIGHT - 1, x + VANILLAPLUS_BUTTON_WIDTH,
				y + VANILLAPLUS_BUTTON_HEIGHT, 0xFF808080);
		int colour = enabled ? 0xFFE0E0E0 : 0xFF707070;
		graphics.text(this.font, label, x + (VANILLAPLUS_BUTTON_WIDTH - this.font.width(label)) / 2,
				y + 5, colour);
	}

	@Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
	private void vanillaplus$pageDescription(double x, double y, double horizontal, double vertical, CallbackInfoReturnable<Boolean> cir) {
		if (!vanillaplus$knowledgeTab() || vertical == 0) return;
		var tab = ((AdvancementsScreenAccessor) (Object) this).vanillaplus$selectedTab();
		var widget = ((AdvancementTabAccessor) tab).vanillaplus$hovered();
		if (widget instanceof com.vanillaplus.client.knowledge.KnowledgeDescriptionPages pages && pages.vanillaplus$hasPages()) {
			pages.vanillaplus$changePage(vertical < 0 ? 1 : -1); cir.setReturnValue(true);
		}
	}

	@Unique
	private boolean vanillaplus$inside(double mouseX, double mouseY, int x) {
		int y = vanillaplus$buttonY();
		return mouseX >= x && mouseX < x + VANILLAPLUS_BUTTON_WIDTH
				&& mouseY >= y && mouseY < y + VANILLAPLUS_BUTTON_HEIGHT;
	}

	@Unique
	private int vanillaplus$left() {
		return (this.width - AdvancementsScreen.WINDOW_WIDTH) / 2;
	}

	@Unique
	private int vanillaplus$studyX() {
		return vanillaplus$left() + 9;
	}

	@Unique
	private int vanillaplus$shareX() {
		return vanillaplus$studyX() + VANILLAPLUS_BUTTON_WIDTH + VANILLAPLUS_BUTTON_GAP;
	}

	@Unique
	private int vanillaplus$buttonY() {
		int belowWindow = (this.height - AdvancementsScreen.WINDOW_HEIGHT) / 2
				+ AdvancementsScreen.WINDOW_HEIGHT + 5;
		int aboveFooter = this.height - vanillaplus$footerHeight() - VANILLAPLUS_ROWS_HEIGHT
				- VANILLAPLUS_FOOTER_MARGIN;
		return Math.max(0, Math.min(belowWindow, aboveFooter));
	}

	/** Vanilla's real footer height, so the rows use the same band vanilla uses. */
	@Unique
	private int vanillaplus$footerHeight() {
		return this.layout == null ? 0 : this.layout.getFooterHeight();
	}

	@Unique
	private boolean vanillaplus$insideFooter(double mouseY) {
		return mouseY >= this.height - vanillaplus$footerHeight();
	}

	@Unique
	private boolean vanillaplus$knowledgeTab() {
		AdvancementTab tab = ((AdvancementsScreenAccessor) (Object) this).vanillaplus$selectedTab();
		return tab != null && tab.getRootNode().holder().id().equals(VanillaPlusMod.id(KnowledgeGraph.ROOT));
	}

	/** Enabled while the player really carries one of the two sherd groups. */
	@Unique
	private boolean vanillaplus$canStudy() {
		Player player = Minecraft.getInstance().player;
		return player != null && player.getInventory().contains(stack ->
				stack.is(ModItems.SWORD_BOOK_SHERD) || stack.is(ModItems.CAULDRON_FLAME_SHERD));
	}

	@Unique
	private boolean vanillaplus$canShare() {
		if (vanillaplus$selectedNode == null) return false;
		var tab = ((AdvancementsScreenAccessor) (Object) this).vanillaplus$selectedTab();
		if (tab == null) return false;
		boolean known = ((AdvancementTabAccessor) tab).vanillaplus$widgets().values().stream().anyMatch(widget -> {
			var access = (AdvancementWidgetAccessor) widget;
			var id = access.vanillaplus$advancementNode().holder().id();
			var progress = access.vanillaplus$progress();
			return id.equals(VanillaPlusMod.id(vanillaplus$selectedNode)) && (progress == null || !progress.isDone());
		});
		if (!known) { vanillaplus$selectedNode = null; return false; }
		Player player = Minecraft.getInstance().player;
		return player != null && (vanillaplus$isBook(player.getMainHandItem()) || vanillaplus$isBook(player.getOffhandItem()));
	}

	@Unique
	private boolean vanillaplus$isBook(net.minecraft.world.item.ItemStack stack) {
		return stack.is(net.minecraft.world.item.Items.WRITABLE_BOOK) || stack.is(net.minecraft.world.item.Items.WRITTEN_BOOK);
	}

	/** The knowledge node under the cursor, or {@code null} for vanilla nodes. */
	@Unique
	private String vanillaplus$hoveredNode() {
		AdvancementTab tab = ((AdvancementsScreenAccessor) (Object) this).vanillaplus$selectedTab();
		if (tab == null) {
			return null;
		}
		AdvancementWidget widget = ((AdvancementTabAccessor) tab).vanillaplus$hovered();
		if (widget == null) {
			return null;
		}
		AdvancementNode node = ((AdvancementWidgetAccessor) widget).vanillaplus$advancementNode();
		var progress = ((AdvancementWidgetAccessor) widget).vanillaplus$progress();
		if (progress != null && progress.isDone()) return null;
		if (node == null) {
			return null;
		}
		Identifier id = node.holder().id();
		if (!id.getNamespace().equals(VanillaPlusMod.MOD_ID) || KnowledgeGraph.get(id.getPath()) == null
				|| KnowledgeGraph.get(id.getPath()).isRoot()) {
			return null;
		}
		return id.getPath();
	}
}
