package com.vanillaplus.client.cauldron;

import com.vanillaplus.cauldron.XpPaymentData;
import com.vanillaplus.cauldron.XpPaymentMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

/**
 * The payment-source chooser (design 4.2). One row per available source with
 * its fixed price: personal levels first, then every face-adjacent experience
 * cauldron the server found. Clicking a row sends that choice; the server
 * re-reads the whole situation before spending, and cancelling costs nothing.
 */
public class XpPaymentScreen extends AbstractContainerScreen<XpPaymentMenu> {
	private static final int ROW_HEIGHT = 20;
	private static final int LIST_TOP = 18;
	private static final int ROWS = 7;

	public XpPaymentScreen(XpPaymentMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 260, LIST_TOP + ROWS * ROW_HEIGHT + 10);
	}

	@Override
	protected void init() {
		super.init();
		this.titleLabelX = (this.imageWidth - this.font.width(this.title)) / 2;
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		graphics.text(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFFE0E0E0);
		List<XpPaymentData.Option> options = this.menu.options();
		for (int i = 0; i < options.size(); i++) {
			XpPaymentData.Option option = options.get(i);
			int y = LIST_TOP + i * ROW_HEIGHT;
			graphics.text(this.font, label(option), 12, y + 7, 0xFFE0E0E0);
		}
	}

	private Component label(XpPaymentData.Option option) {
		if (option.personal()) return Component.translatable("vanillaplus.xp_source.personal", option.cost());
		String side = "up";
		for (var direction : net.minecraft.core.Direction.values())
			if (menu.workPos().relative(direction).equals(option.blockPos())) side = direction.getName();
		return Component.translatable("vanillaplus.xp_source.named", Component.translatable("vanillaplus.strip." + side), option.cost());
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mouseX = event.x();
		double mouseY = event.y();
		if (event.button() == 0 && this.minecraft.gameMode != null
				&& isHovering(0, 0, this.imageWidth, this.imageHeight, mouseX, mouseY)) {
			int localY = (int) mouseY - this.topPos - LIST_TOP;
			int row = localY / ROW_HEIGHT;
			if (localY >= 0 && row >= 0 && row < this.menu.options().size()) {
				this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, row);
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}
}
