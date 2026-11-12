package com.vanillaplus.world;

import com.vanillaplus.crisis.CrisisManager;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.item.equipment.trim.TrimPattern;
import net.minecraft.world.item.equipment.trim.TrimPatterns;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * World event / biome equipment mapping (blueprint section 6.4).
 *
 * <p>Gives spawned mobs a high chance to wear biome-appropriate equipment.
 * The giant ore veins ship as {@code data/minecraft/worldgen/placed_feature}
 * overrides and dragon respawn is injected by {@code EnderDragonFightMixin}.
 */
public final class WorldEventHandler {
	private WorldEventHandler() {
	}

	/**
	 * Biome-gear mapping (blueprint 6.4). Row order matters: the desert/snowy
	 * rows are checked first, then the underground rows. Depth, not structure
	 * biome tags, separates the underground rows — {@code BiomeTags.HAS_MINESHAFT}
	 * resolves to {@code #minecraft:has_structure/mineshaft} (plains, forest,
	 * swamp, nearly every overworld biome) and {@code HAS_STRONGHOLD} to
	 * {@code #minecraft:is_overworld}, so keying on them dressed two thirds of
	 * all surface zombies in chainmail and iron pickaxes (round-14 field
	 * report). Mineshafts live below Y 40; trial chambers and strongholds are
	 * deep structures below Y 0.
	 */
	public static void applyEquipment(Mob mob, ServerLevelAccessor level) {
		applyEquipment(mob, level, CrisisManager.get());
	}

	public static void applyEquipment(Mob mob, ServerLevelAccessor level, double crisis) {
		if (!(mob instanceof Monster)) {
			return;
		}

		BlockPos pos = mob.blockPosition();
		var biome = level.getBiome(pos);
		var structures = level.getLevel().structureManager();
		boolean stronghold = structures.getStructureWithPieceAt(pos, h -> h.is(net.minecraft.world.level.levelgen.structure.BuiltinStructures.STRONGHOLD)
				|| h.is(net.minecraft.world.level.levelgen.structure.BuiltinStructures.TRIAL_CHAMBERS)).isValid();
		boolean mineshaft = structures.getStructureWithPieceAt(pos, h -> h.is(net.minecraft.world.level.levelgen.structure.BuiltinStructures.MINESHAFT)
				|| h.is(net.minecraft.world.level.levelgen.structure.BuiltinStructures.MINESHAFT_MESA)).isValid();

		if (stronghold) {
			tryEquip(mob, EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET), crisis);
			tryEquip(mob, EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE), crisis);
			tryApplyFunctionalTrim(mob, EquipmentSlot.HEAD, level, mob.getRandom());
			tryApplyFunctionalTrim(mob, EquipmentSlot.CHEST, level, mob.getRandom());
		} else if (mineshaft) {
			tryEquip(mob, EquipmentSlot.CHEST, new ItemStack(Items.CHAINMAIL_CHESTPLATE), crisis);
			tryEquip(mob, EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_PICKAXE), crisis);
		} else if (biome.is(BiomeTags.HAS_DESERT_PYRAMID) || biome.is(BiomeTags.IS_BADLANDS)) {
			tryEquip(mob, EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET), crisis);
			tryEquip(mob, EquipmentSlot.CHEST, new ItemStack(Items.GOLDEN_CHESTPLATE), crisis);
			if (mob.getRandom().nextBoolean()) {
				mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
			}
		} else if (biome.is(BiomeTags.HAS_VILLAGE_SNOWY) || biome.is(BiomeTags.IS_TAIGA)) {
			tryEquip(mob, EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET), crisis);
			tryEquip(mob, EquipmentSlot.CHEST, new ItemStack(Items.LEATHER_CHESTPLATE), crisis);
			tryEquip(mob, EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD), crisis);
		}
		// Continuous equipment/material/enchantment growth, independent of biome overrides.
		if (mob instanceof net.minecraft.world.entity.monster.zombie.Zombie
				|| mob instanceof net.minecraft.world.entity.monster.skeleton.AbstractSkeleton
				|| mob instanceof net.minecraft.world.entity.monster.illager.AbstractIllager) {
			double progress = 1 - Math.exp(-Math.max(0, crisis) / 100.0);
			var slots = java.util.List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
			var iron = java.util.List.of(Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS);
			var diamond = java.util.List.of(Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS);
			for (int i = 0; i < slots.size(); i++) {
				EquipmentSlot slot = slots.get(i);
				if (mob.getItemBySlot(slot).isEmpty() && mob.getRandom().nextDouble() < .15 + progress * .7)
					mob.setItemSlot(slot, new ItemStack(mob.getRandom().nextDouble() < progress ? diamond.get(i) : iron.get(i)));
			}
			for (EquipmentSlot slot : java.util.List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND)) {
				ItemStack stack = mob.getItemBySlot(slot);
				if (!stack.isEmpty() && !stack.isEnchanted() && mob.getRandom().nextDouble() < progress * .8)
					mob.setItemSlot(slot, net.minecraft.world.item.enchantment.EnchantmentHelper.enchantItem(mob.getRandom(), stack,
							1 + (int) (progress * 29), level.getLevel().registryAccess(), java.util.Optional.empty()));
			}
		}
	}

	private static void tryEquip(Mob mob, EquipmentSlot slot, ItemStack stack, double crisis) {
		float equipChance = Math.min(0.95f, 0.7f + (float) (Math.max(0, crisis) * 0.003));
		if (mob.getItemBySlot(slot).isEmpty() && mob.getRandom().nextFloat() < equipChance) {
			mob.setItemSlot(slot, stack);
		}
	}

	/**
	 * Stamps a random functional material (the blueprint 2.1 set) under a random
	 * vanilla pattern onto an already-worn armor piece. Same full-id lookup rule
	 * as {@code FunctionalTrimHelper}, so only vanilla materials hand out bonuses.
	 */
	private static void tryApplyFunctionalTrim(Mob mob, EquipmentSlot slot, ServerLevelAccessor levelAccessor,
			net.minecraft.util.RandomSource random) {
		ItemStack armor = mob.getItemBySlot(slot);
		if (armor.isEmpty() || random.nextFloat() >= 0.5f) {
			return;
		}

		var registries = levelAccessor.getLevel().registryAccess();
		var materials = registries.lookupOrThrow(Registries.TRIM_MATERIAL);
		var patterns = registries.lookupOrThrow(Registries.TRIM_PATTERN);
		Holder<TrimMaterial> material = switch (random.nextInt(4)) {
			case 0 -> materials.getOrThrow(TrimMaterials.COPPER);
			case 1 -> materials.getOrThrow(TrimMaterials.REDSTONE);
			case 2 -> materials.getOrThrow(TrimMaterials.IRON);
			default -> materials.getOrThrow(TrimMaterials.EMERALD);
		};
		Holder<TrimPattern> pattern = switch (random.nextInt(5)) {
			case 0 -> patterns.getOrThrow(TrimPatterns.RAISER);
			case 1 -> patterns.getOrThrow(TrimPatterns.HOST);
			case 2 -> patterns.getOrThrow(TrimPatterns.EYE);
			case 3 -> patterns.getOrThrow(TrimPatterns.FLOW);
			default -> patterns.getOrThrow(TrimPatterns.SPIRE);
		};

		armor.set(DataComponents.TRIM, new ArmorTrim(material, pattern));
		com.vanillaplus.trim.FunctionalTrimHelper.stampFunctionalLore(armor);
	}
}
