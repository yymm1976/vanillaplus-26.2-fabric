package com.vanillaplus.item;

import com.vanillaplus.fletching.SpecialArrowHandler;
import com.vanillaplus.mixin.AbstractArrowAccessor;
import com.vanillaplus.util.EntityDataHelper;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Base class for VanillaPlus special arrows.
 *
 * <p>Currently creates a vanilla arrow entity; unique hit behaviours
 * (vibration, bounce, torch placement, wind burst) are layered on top by
 * future arrow mixins.
 */
public class ModArrowItem extends ArrowItem {
	public ModArrowItem(Properties properties) {
		super(properties);
	}

	@Override
	public AbstractArrow createArrow(Level level, ItemStack stack, LivingEntity shooter, ItemStack weapon) {
		Arrow arrow = new Arrow(level, shooter, stack, weapon);
		String type = getArrowType();
		// Two copies of the same fact with different jobs: the synced slot is
		// what clients see (arrow entities only ever spawn server-side, and
		// custom data is never part of the spawn packet), the custom-data copy
		// is what survives a save and reload.
		EntityDataHelper.putString(arrow, "vanillaplus_arrow_type", type);
		if (SpecialArrowHandler.syncedType(type) != 0) {
			arrow.getEntityData().set(AbstractArrowAccessor.vanillaplus$arrowType(),
					SpecialArrowHandler.syncedType(type));
		}
		return arrow;
	}

	protected String getArrowType() {
		return "normal";
	}
}
