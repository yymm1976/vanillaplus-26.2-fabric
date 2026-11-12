package com.vanillaplus.util;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import java.util.ArrayList;
import java.util.List;

/** Plans complete deliveries against the shared capacity of the main inventory. */
public final class InventoryDelivery {
	private InventoryDelivery() {}
	public static boolean canHold(ServerPlayer player, List<ItemStack> deliveries) {
		List<ItemStack> slots = new ArrayList<>(36);
		for (int i = 0; i < 36; i++) slots.add(player.getInventory().getItem(i).copy());
		for (ItemStack delivery : deliveries) {
			int remaining = delivery.getCount();
			for (ItemStack slot : slots) {
				if (ItemStack.isSameItemSameComponents(slot, delivery)) {
					int added = Math.min(remaining, Math.max(0, slot.getMaxStackSize() - slot.getCount()));
					slot.grow(added); remaining -= added;
				}
			}
			for (int i = 0; i < slots.size() && remaining > 0; i++) {
				if (!slots.get(i).isEmpty()) continue;
				int added = Math.min(remaining, delivery.getMaxStackSize());
				slots.set(i, delivery.copyWithCount(added)); remaining -= added;
			}
			if (remaining > 0) return false;
		}
		return true;
	}
}
