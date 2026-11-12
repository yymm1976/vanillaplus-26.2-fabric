package com.vanillaplus.client.mixin;

import com.vanillaplus.archaeology.PrecisionStripAccess;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.GrindstoneScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.GrindstoneMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GrindstoneScreen.class)
public abstract class GrindstoneScreenMixin extends AbstractContainerScreen<GrindstoneMenu> {
	protected GrindstoneScreenMixin(GrindstoneMenu menu, Inventory inventory, Component title) { super(menu, inventory, title); }
	@Inject(method = "extractBackground", at = @At("TAIL"))
	private void paymentChoice(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
		var strip = (PrecisionStripAccess) menu;
		if (!strip.vanillaplus$stripUnlocked() || !strip.vanillaplus$isStripRecipe()) return;
		int x = leftPos + 108, y = topPos + 59;
		boolean hover = mouseX >= x && mouseX < x + 56 && mouseY >= y && mouseY < y + 16;
		graphics.fill(x, y, x + 56, y + 16, hover ? 0xFF657D73 : 0xFF46544E);
		int source = strip.vanillaplus$selectedSource();
		Component label = Component.translatable(source == 0 ? "vanillaplus.strip.levels" : "vanillaplus.strip.points");
		graphics.text(font, label, x + (56 - font.width(label)) / 2, y + 4, 0xFFFFFFFF, false);
		if (hover) {
			Component sourceName = Component.translatable(source == 0 ? "vanillaplus.strip.personal"
					: "vanillaplus.strip." + Direction.values()[source - 1].getName());
			graphics.setTooltipForNextFrame(font, Component.translatable("vanillaplus.strip.source", sourceName), mouseX, mouseY);
		}
	}
	@Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		var strip = (PrecisionStripAccess) menu;
		if (event.button() == 0 && strip.vanillaplus$stripUnlocked() && strip.vanillaplus$isStripRecipe()
				&& event.x() >= leftPos + 108 && event.x() < leftPos + 164
				&& event.y() >= topPos + 59 && event.y() < topPos + 75 && minecraft.gameMode != null) {
			int current = strip.vanillaplus$selectedSource();
			for (int offset = 1; offset <= 7; offset++) {
				int next = (current + offset) % 7;
				if ((strip.vanillaplus$sourceMask() & (1 << next)) != 0) {
					minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 100 + next); break;
				}
			}
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}
}
