package com.vanillaplus.trim;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.equipment.trim.ArmorTrim;

/**
 * Reads functional trims from worn armor using the vanilla trim data
 * component (approved implementation choice), and stamps the functional lore
 * onto trimmed gear so the bonus is visible in the tooltip (round-14 field
 * report: a bonus nobody can see reads as a bug).
 */
public final class FunctionalTrimHelper {
	private FunctionalTrimHelper() {
	}

	/** Vanilla trim-material registry ids that carry a functional bonus. */
	private static final java.util.Map<String, String> FUNCTIONAL_LORE_KEYS = java.util.Map.of(
			"minecraft:copper", "vanillaplus.trim.functional.copper",
			"minecraft:redstone", "vanillaplus.trim.functional.redstone",
			"minecraft:iron", "vanillaplus.trim.functional.iron",
			"minecraft:netherite", "vanillaplus.trim.functional.iron",
			"minecraft:emerald", "vanillaplus.trim.functional.emerald");

	public static TrimCounts from(LivingEntity entity) {
		int copper = 0;
		int redstone = 0;
		int ironNetherite = 0;
		int emerald = 0;

		for (EquipmentSlot slot : java.util.List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
			ItemStack stack = entity.getItemBySlot(slot);
			if (stack.isEmpty() || stack.isBroken()) {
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

	/**
	 * Marks a trimmed stack with the functional-bonus lore line. Safe to call
	 * on any trimmed stack: non-functional materials and already-marked stacks
	 * are left untouched, so re-stamping is idempotent.
	 */
	public static void stampFunctionalLore(ItemStack stack) {
		ArmorTrim trim = stack.get(DataComponents.TRIM);
		if (trim == null) {
			return;
		}
		String key = trim.material()
				.unwrapKey()
				.map(keyHolder -> FUNCTIONAL_LORE_KEYS.get(keyHolder.identifier().toString()))
				.orElse(null);
		if (key == null) {
			return;
		}
		Component line = Component.translatable(key).withStyle(ChatFormatting.GRAY);
		ItemLore lore = stack.getOrDefault(DataComponents.LORE, ItemLore.EMPTY);
		for (Component existing : lore.lines()) {
			if (existing.getString().equals(line.getString())) {
				return;
			}
		}
		stack.set(DataComponents.LORE, lore.withLineAdded(line));
	}
}
