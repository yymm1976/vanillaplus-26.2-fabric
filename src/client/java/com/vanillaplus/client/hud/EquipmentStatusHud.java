package com.vanillaplus.client.hud;

import com.vanillaplus.tag.ModItemTags;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;

/**
 * Marks equipment that reached the broken state (blueprint section 5.1).
 *
 * <p>Vanilla 26.2 already stops applying the attributes of a broken stack, so
 * this only adds the missing player-visible signal: a label above the hotbar
 * for the item in hand and a tooltip line for everything else, including worn
 * armour that never sits in a hand.
 */
public class EquipmentStatusHud implements HudElement {
	private static final Component BROKEN = Component.translatable("vanillaplus.hud.broken")
			.withStyle(ChatFormatting.RED, ChatFormatting.BOLD);

	public static void init() {
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
			if (stack.is(ModItemTags.EQUIPMENT) && stack.isBroken()) {
				lines.add(BROKEN.copy());
			}
		});
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null) {
			return;
		}

		ItemStack held = minecraft.player.getMainHandItem();
		if (!isBrokenEquipment(held)) {
			held = minecraft.player.getOffhandItem();
		}
		if (!isBrokenEquipment(held)) {
			return;
		}

		Font font = minecraft.font;
		String label = BROKEN.getString();
		int x = (graphics.guiWidth() - font.width(label)) / 2;
		int y = graphics.guiHeight() - 58;
		graphics.text(font, label, x, y, 0xFFFF5555);
	}

	private static boolean isBrokenEquipment(ItemStack stack) {
		return !stack.isEmpty() && stack.is(ModItemTags.EQUIPMENT) && stack.isBroken();
	}
}
