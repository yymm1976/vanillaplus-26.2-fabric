package com.vanillaplus.client.world;

import com.vanillaplus.expansion.CoopMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class CoopScreen extends AbstractContainerScreen<CoopMenu> {
	private int first;
	private static final int ROWS = 8, TOP = 24, ROW_HEIGHT = 20;
	public CoopScreen(CoopMenu menu, Inventory inventory, Component title) { super(menu, inventory, title, 280, 194); }
	private Component label(String option) {
		String[] parts = option.split("\\|", 3);
		return switch (parts[0]) {
			case "join", "collector" -> Component.translatable("vanillaplus.coop." + parts[0], parts[2]);
			case "designated" -> Component.translatable("vanillaplus.coop.designated", parts[1]);
			case "contribute", "submitted" -> Component.translatable("vanillaplus.coop." + parts[0],
					Component.translatable("vanillaplus.coop.input." + parts[1]));
			default -> Component.translatable("vanillaplus.coop." + parts[0]);
		};
	}
	@Override protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		graphics.text(font, title, 10, 7, 0xFFE0E0E0);
		for (int row = 0; row < ROWS && first + row < menu.options().size(); row++)
			graphics.text(font, label(menu.options().get(first + row)), 10, TOP + row * ROW_HEIGHT + 5, 0xFFE0E0E0);
	}
	@Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == 0 && isHovering(0, TOP, imageWidth, ROWS * ROW_HEIGHT, event.x(), event.y())) {
			int row = ((int) event.y() - topPos - TOP) / ROW_HEIGHT + first;
			if (row < menu.options().size()) { minecraft.gameMode.handleInventoryButtonClick(menu.containerId, row); return true; }
		}
		return super.mouseClicked(event, doubleClick);
	}
	@Override public boolean mouseScrolled(double x, double y, double dx, double dy) {
		first = Math.max(0, Math.min(Math.max(0, menu.options().size() - ROWS), first - (int) Math.signum(dy)));
		return true;
	}
}
