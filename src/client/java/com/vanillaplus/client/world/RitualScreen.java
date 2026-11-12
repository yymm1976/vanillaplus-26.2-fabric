package com.vanillaplus.client.world;

import com.vanillaplus.world.RitualData;
import com.vanillaplus.world.RitualMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

/**
 * The ritual chooser of design 5: one row per ritual the server just said is
 * possible right here, with what it costs. Nothing is spent until a row is
 * clicked and the server re-confirms the conditions.
 */
public class RitualScreen extends AbstractContainerScreen<RitualMenu> {
	private static final int ROW_HEIGHT = 34;
	private static final int LIST_TOP = 18;
	private static final int ROWS = 3;

	public RitualScreen(RitualMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 256, LIST_TOP + ROWS * ROW_HEIGHT + 10);
	}

	@Override
	protected void init() {
		super.init();
		this.titleLabelX = (this.imageWidth - this.font.width(this.title)) / 2;
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		graphics.text(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFFE0E0E0);
		if (this.menu.prepareState() != 0) {
			// Plain operating state for a confirmed reset: the server holds the
			// window open while the structure loads. No mechanism details and
			// no refusal reasons belong here.
			graphics.text(this.font, Component.translatable("vanillaplus.ritual.preparing"), 12, LIST_TOP + 7, 0xFFE0E0E0);
			return;
		}
		List<Integer> rituals = this.menu.rituals();
		for (int i = 0; i < rituals.size(); i++) {
			int y = LIST_TOP + i * ROW_HEIGHT;
			graphics.text(this.font, label(rituals.get(i)), 12, y + 7, 0xFFE0E0E0);
			graphics.text(this.font, this.menu.targets().get(i), 12, y + 19, 0xFFA0A0A0);
		}
	}

	private static Component label(int ritual) {
		return switch (ritual) {
			case RitualData.OVERLOAD -> Component.translatable("vanillaplus.ritual.overload");
			case RitualData.TEMPLE -> Component.translatable("vanillaplus.ritual.temple");
			default -> Component.translatable("vanillaplus.ritual.regular");
		};
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() != 0) return super.mouseClicked(event, doubleClick);
		double mouseX = event.x();
		double mouseY = event.y();
		if (isHovering(0, 0, this.imageWidth, this.imageHeight, mouseX, mouseY)) {
			int localY = (int) mouseY - this.topPos - LIST_TOP;
			int row = localY / ROW_HEIGHT;
			if (localY >= 0 && row >= 0 && row < this.menu.rituals().size()) {
				this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, row);
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}
}
