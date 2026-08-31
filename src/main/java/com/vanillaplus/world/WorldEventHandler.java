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

	public static void applyEquipment(Mob mob, ServerLevelAccessor level) {
		if (!(mob instanceof Monster)) {
			return;
		}

		BlockPos pos = mob.blockPosition();
		var biome = level.getBiome(pos);

		if (biome.is(BiomeTags.HAS_DESERT_PYRAMID) || biome.is(BiomeTags.IS_BADLANDS)) {
			tryEquip(mob, EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
			tryEquip(mob, EquipmentSlot.CHEST, new ItemStack(Items.GOLDEN_CHESTPLATE));
			if (mob.getRandom().nextBoolean()) {
				mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
			}
		} else if (biome.is(BiomeTags.HAS_VILLAGE_SNOWY) || biome.is(BiomeTags.IS_TAIGA)) {
			tryEquip(mob, EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
			tryEquip(mob, EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
		} else if (biome.is(BiomeTags.HAS_MINESHAFT) || biome.is(BiomeTags.HAS_MINESHAFT_MESA)) {
			tryEquip(mob, EquipmentSlot.CHEST, new ItemStack(Items.CHAINMAIL_CHESTPLATE));
			tryEquip(mob, EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_PICKAXE));
		} else if (biome.is(BiomeTags.HAS_TRIAL_CHAMBERS) || biome.is(BiomeTags.HAS_STRONGHOLD)) {
			tryEquip(mob, EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
			tryEquip(mob, EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
			// Blueprint 6.4: the trial-chamber/stronghold row is the only one that
			// also promises functional trims on the spawned gear. Each worn piece
			// carries one at coin-flip odds, which keeps the row at "大概率".
			tryApplyFunctionalTrim(mob, EquipmentSlot.HEAD, level, mob.getRandom());
			tryApplyFunctionalTrim(mob, EquipmentSlot.CHEST, level, mob.getRandom());
		}
	}

	private static void tryEquip(Mob mob, EquipmentSlot slot, ItemStack stack) {
		float equipChance = Math.min(0.95f, 0.7f + (float) (CrisisManager.get() * 0.003));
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
	}
}
