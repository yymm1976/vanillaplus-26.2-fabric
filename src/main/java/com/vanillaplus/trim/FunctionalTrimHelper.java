package com.vanillaplus.trim;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.trim.ArmorTrim;

/**
 * Reads functional trims from worn armor using the vanilla trim data
 * component (approved implementation choice).
 */
public final class FunctionalTrimHelper {
	private FunctionalTrimHelper() {
	}

	public static TrimCounts from(LivingEntity entity) {
		int copper = 0;
		int redstone = 0;
		int ironNetherite = 0;
		int emerald = 0;

		for (EquipmentSlot slot : EquipmentSlot.VALUES) {
			if (!slot.isArmor()) {
				continue;
			}
			ItemStack stack = entity.getItemBySlot(slot);
			if (stack.isEmpty()) {
				continue;
			}

			ArmorTrim trim = stack.get(DataComponents.TRIM);
			if (trim == null) {
				continue;
			}

			// Full id, not just the path: a datapack can register its own
			// "copper" trim material under another namespace, and a path-only
			// match would hand out functional bonuses to it.
			String materialId = trim.material()
					.unwrapKey()
					.map(key -> key.identifier().toString())
					.orElse("");

			switch (materialId) {
				case "minecraft:copper" -> copper++;
				case "minecraft:redstone" -> redstone++;
				case "minecraft:iron", "minecraft:netherite" -> ironNetherite++;
				case "minecraft:emerald" -> emerald++;
				default -> {
					// Other trim materials have no functional effect by design.
				}
			}
		}

		return new TrimCounts(copper, redstone, ironNetherite, emerald);
	}
}
