package com.vanillaplus.client.world;

import com.vanillaplus.expansion.CommissionMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class CommissionScreen extends AbstractContainerScreen<CommissionMenu> {
	public CommissionScreen(CommissionMenu menu, Inventory inventory, Component title) { super(menu, inventory, title, 280, 160); }
	@Override protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		graphics.text(font, title, 8, 6, 0xFFE0E0E0);
		for (int i = 0; i < menu.barrels().size(); i++) {
			BlockPos pos = BlockPos.of(menu.barrels().get(i));
			graphics.text(font, Component.translatable("vanillaplus.commission.barrel", pos.getX(), pos.getY(), pos.getZ()), 8, 29 + i * 20, 0xFFE0E0E0);
		}
	}
	@Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == 0 && isHovering(0, 24, imageWidth, menu.barrels().size() * 20, event.x(), event.y())) {
			int row = ((int) event.y() - topPos - 24) / 20;
			minecraft.gameMode.handleInventoryButtonClick(menu.containerId, row); return true;
		}
		return super.mouseClicked(event, doubleClick);
	}
}
