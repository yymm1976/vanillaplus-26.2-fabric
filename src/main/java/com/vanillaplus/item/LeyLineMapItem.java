package com.vanillaplus.item;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.saveddata.maps.MapId;

/**
 * Ley line map (blueprint 4.3): a reusable map that displays like a vanilla
 * held map — hands raised, map filling the view (enlarged by the client-side
 * scale in {@code ItemInHandRendererMixin}) — while waypoints and the XP-priced
 * teleport live in its custom data (see {@code LeyLineMapHandler}).
 *
 * <p>Vanilla plumbing does the drawing: {@code ItemInHandRenderer} triggers its
 * big held-map path from the {@code MAP_ID} component alone,
 * {@code ServerPlayer#synchronizeSpecialItemUpdates} ships the map pixels, and
 * {@code MapItem#inventoryTick} (inherited here) renders terrain colors and
 * merges {@code MAP_DECORATIONS} waypoint markers into the map. The instance is
 * created lazily the first time the map is carried in a hand, centred on the
 * holder, at the widest vanilla scale (3 ≈ 1024 blocks across).
 *
 * <p>Waypoint markers are bound to the map's own dimension; cross-dimensional
 * marks stay in the custom data (teleport works everywhere — blueprint 4.3 puts
 * no distance cap) and are listed by the HUD text panel.
 */
public class LeyLineMapItem extends MapItem {
	public LeyLineMapItem(Properties properties) {
		super(properties);
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, net.minecraft.world.entity.Entity holder,
			EquipmentSlot slot) {
		// A fresh copy (creative tab, trade output) carries no map instance yet.
		// Give it one the moment it is held so the big hand-held view appears
		// before the first mark, centred wherever the holder stands.
		if (!stack.has(DataComponents.MAP_ID) && slot != null && slot.getType() == EquipmentSlot.Type.HAND
				&& holder instanceof ServerPlayer player) {
			ItemStack fresh = MapItem.create(level, player.getBlockX(), player.getBlockZ(),
					(byte) 3, false, false);
			MapId id = fresh.get(DataComponents.MAP_ID);
			if (id != null) {
				stack.set(DataComponents.MAP_ID, id);
			}
		}
		super.inventoryTick(stack, level, holder, slot);
	}
}
