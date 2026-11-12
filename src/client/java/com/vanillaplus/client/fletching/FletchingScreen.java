package com.vanillaplus.client.fletching;

import com.vanillaplus.fletching.FletchingMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * The fletching table's screen (blueprint 7.2, round-15): a list of craftable
 * arrow entries, each a row with its result icon and name; clicking crafts
 * one straight from the inventory (the button packet carries the row index,
 * and {@code FletchingMenu#clickMenuButton} on the server owns the materials).
 *
 * <p>Registered against the 26.2 {@code MenuScreens} map through the access
 * widener (its {@code register} went private in 26.2; the AW opens it and the
 * constructor interface).
 */
public class FletchingScreen extends AbstractContainerScreen<FletchingMenu> {
	private static final int ROW_HEIGHT = 20;
	private static final int LIST_TOP = 18;
	private static final int ROWS = 6;

	public FletchingScreen(FletchingMenu menu, Inventory inventory, Component title) {
		// Height fits the fixed catalogue; width matches the vanilla chest-ish
		// bench column so the player-inventory label below stays readable.
		super(menu, inventory, title, 176, LIST_TOP + ROWS * ROW_HEIGHT + 10);
	}

	@Override
	protected void init() {
		super.init();
		this.titleLabelX = (this.imageWidth - this.font.width(this.title)) / 2;
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		graphics.text(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFFE0E0E0);
		List<ItemStack> outputs = this.menu.outputs();
		for (int i = 0; i < outputs.size(); i++) {
			// AbstractContainerScreen has already translated into menu coordinates.
			int y = LIST_TOP + i * ROW_HEIGHT;
			ItemStack result = outputs.get(i);
			graphics.item(result, 8, y + 2);
			graphics.itemDecorations(this.font, result, 8, y + 2);
			graphics.text(this.font, result.getHoverName(), 30, y + 7, 0xFFE0E0E0);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mouseX = event.x();
		double mouseY = event.y();
		if (isHovering(0, 0, this.imageWidth, this.imageHeight, mouseX, mouseY)) {
			int localY = (int) mouseY - this.topPos - LIST_TOP;
			int row = localY / ROW_HEIGHT;
			List<ItemStack> outputs = this.menu.outputs();
			if (localY >= 0 && row >= 0 && row < outputs.size()) {
				// One click, one arrow craft; the server validates materials.
				this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, row);
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}
}
