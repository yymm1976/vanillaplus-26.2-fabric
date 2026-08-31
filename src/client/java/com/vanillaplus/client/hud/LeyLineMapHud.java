package com.vanillaplus.client.hud;

import com.vanillaplus.item.ModItems;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

/**
 * Ley line map information panel.
 *
 * <p>The map surface itself is rendered by vanilla's hand-held held-map path
 * (the item carries a {@code MAP_ID}, so raising it fills the centre of the
 * view, enlarged by {@code ItemInHandRendererMixin}). This panel only adds
 * what a single-dimension vanilla map surface cannot show: the waypoint count,
 * the selected target and — crucially — the distance to marks in another
 * dimension, which the map texture has no way to express. It hugs the left
 * edge so it never covers the held map in the centre.
 */
public class LeyLineMapHud implements HudElement {
	private static final int PANEL_WIDTH = 160;
	private static final int PANEL_HEIGHT = 100;
	private static final int MARGIN = 4;

	/** Resolved strings per "key|args", cleared when the language changes. */
	private static final Map<String, String> TEXT_CACHE = new HashMap<>();
	private static String cachedLanguage = "";

	/** The tag is copied only when the component instance changes. */
	private static CustomData cachedData;
	private static CompoundTag cachedTag;

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null) {
			return;
		}

		ItemStack held = minecraft.player.getMainHandItem();
		if (!held.is(ModItems.LEY_LINE_MAP)) {
			held = minecraft.player.getOffhandItem();
		}
		if (!held.is(ModItems.LEY_LINE_MAP)) {
			return;
		}

		int x = MARGIN;
		int y = (graphics.guiHeight() - PANEL_HEIGHT) / 2;

		// Map border and background.
		graphics.fill(x - 2, y - 2, x + PANEL_WIDTH + 2, y + PANEL_HEIGHT + 2, 0xFF000000);
		graphics.fill(x, y, x + PANEL_WIDTH, y + PANEL_HEIGHT, 0xFF2B2B2B);

		// Component instances are replaced on modification, so reference equality
		// tells us when the cached copy is still valid; the reads below are
		// read-only, so reusing the copy is safe.
		CustomData data = held.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
		if (data != cachedData) {
			cachedTag = data.copyTag();
			cachedData = data;
		}
		CompoundTag tag = cachedTag;
		ListTag waypoints = tag.getListOrEmpty("waypoints");
		int selected = tag.getIntOr("selected", 0);

		graphics.text(minecraft.font, translatable("vanillaplus.hud.ley_line_map.title"), x + 8, y + 6, 0xFFFFFF);
		graphics.text(minecraft.font, translatable("vanillaplus.hud.ley_line_map.waypoints", waypoints.size()),
				x + 8, y + 24, 0xAAAAAA);
		graphics.text(minecraft.font, translatable("vanillaplus.hud.ley_line_map.selected", selected + 1),
				x + 8, y + 36, 0xAAAAAA);

		if (waypoints.size() > selected) {
			CompoundTag first = waypoints.getCompoundOrEmpty(selected);
			String dim = first.getStringOr("dimension", "minecraft:overworld");
			graphics.text(minecraft.font, translatable("vanillaplus.hud.ley_line_map.dimension", dim),
					x + 8, y + 48, 0xAAAAAA);
			// A raw distance across dimensions is meaningless; say so instead.
			if (dim.equals(minecraft.player.level().dimension().identifier().toString())) {
				double wx = first.getIntOr("blockX", 0) + 0.5;
				double wy = first.getIntOr("blockY", 0) + 1.0;
				double wz = first.getIntOr("blockZ", 0) + 0.5;
				double distance = Math.sqrt(minecraft.player.position().distanceToSqr(wx, wy, wz));
				graphics.text(minecraft.font, translatable("vanillaplus.hud.ley_line_map.distance", String.format("%.0f", distance)),
						x + 8, y + 60, 0xAAAAAA);
			} else {
				graphics.text(minecraft.font, translatable("vanillaplus.hud.ley_line_map.other_dimension"),
						x + 8, y + 60, 0xAAAAAA);
			}
		}

		graphics.text(minecraft.font, translatable("vanillaplus.hud.ley_line_map.mark_hint"), x + 8, y + 76, 0x777777);
		graphics.text(minecraft.font, translatable("vanillaplus.hud.ley_line_map.cycle_hint"), x + 8, y + 88, 0x777777);
	}

	private static String translatable(String key, Object... args) {
		String language = Minecraft.getInstance().getLanguageManager().getSelected();
		if (!language.equals(cachedLanguage)) {
			TEXT_CACHE.clear();
			cachedLanguage = language;
		}

		String cacheKey = args.length == 0 ? key : key + "|" + String.valueOf(args[0]);
		String cached = TEXT_CACHE.get(cacheKey);
		if (cached == null) {
			// Distance values churn the cache while walking; keep it bounded.
			if (TEXT_CACHE.size() > 256) {
				TEXT_CACHE.clear();
			}
			cached = Component.translatable(key, args).getString();
			TEXT_CACHE.put(cacheKey, cached);
		}
		return cached;
	}
}
