package com.vanillaplus.client.hud;

import com.vanillaplus.item.ModItems;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.component.CustomData;

/** The held map renders terrain; this panel supplies cross-dimensional waypoint context. */
public final class LeyLineInfoHud implements HudElement {
	@Override public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker delta) {
		var mc = Minecraft.getInstance();
		if (mc.player == null) return;
		var stack = mc.player.getMainHandItem();
		if (!stack.is(ModItems.LEY_LINE_MAP)) stack = mc.player.getOffhandItem();
		if (!stack.is(ModItems.LEY_LINE_MAP)) return;
		var tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
		var marks = tag.getListOrEmpty("waypoints");
		int y = 24;
		graphics.text(mc.font, Component.translatable("vanillaplus.map.controls").getString(), 8, y, 0xFFFFFFFF);
		if (marks.isEmpty()) return;
		int selected = Math.floorMod(tag.getIntOr("selected", 0), marks.size());
		for (int i = 0; i < marks.size(); i++) {
			var mark = marks.getCompoundOrEmpty(i);
			String dimension = mark.getStringOr("dimension", "");
			double x = mark.getIntOr("blockX", 0) + .5, py = mark.getIntOr("blockY", 0) + 1, z = mark.getIntOr("blockZ", 0) + .5;
			double distance = mc.player.position().distanceTo(new net.minecraft.world.phys.Vec3(x, py, z));
			String line = (i == selected ? "> " : "  ") + (i + 1) + " " + dimension + " "
					+ mark.getIntOr("blockX", 0) + ", " + mark.getIntOr("blockY", 0) + ", " + mark.getIntOr("blockZ", 0);
			graphics.text(mc.font, line, 8, y += 12, i == selected ? 0xFF80FF80 : 0xFFFFFFFF);
			if (i == selected) graphics.text(mc.font, Component.translatable("vanillaplus.map.cost",
					(int) Math.ceil(distance), Math.max(1, (int) Math.ceil(distance / 100))).getString(), 8, y += 12, 0xFFFFDD80);
		}
	}
}
