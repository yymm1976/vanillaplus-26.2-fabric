package com.vanillaplus.mixin;

import com.vanillaplus.item.ModItems;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Reforging (blueprint 5.1): a VanillaPlus sherd in the template slot, broken
 * equipment in the base slot and one matching repair material in the addition
 * slot restore a single durability point and clear the broken component.
 *
 * <p>Vanilla smithing recipes cannot express that transformation, so whenever a
 * VanillaPlus sherd occupies the template slot this mixin owns the result
 * completely — including the empty result — and vanilla never assembles the
 * placeholder {@code smithing_trim} recipes that only widen the slot property
 * sets.
 */
@Mixin(SmithingMenu.class)
public abstract class SmithingMenuMixin {
	@Inject(method = "createResult", at = @At("HEAD"), cancellable = true)
	private void vanillaplus$reforgeBrokenEquipment(CallbackInfo ci) {
		Container inputs = ((ItemCombinerMenuAccessor) this).getInputSlots();
		ItemStack template = inputs.getItem(SmithingMenu.TEMPLATE_SLOT);
		if (!template.is(ModItems.CAULDRON_FLAME_SHERD) && !template.is(ModItems.SWORD_BOOK_SHERD)) {
			return;
		}

		ItemStack base = inputs.getItem(SmithingMenu.BASE_SLOT);
		ItemStack addition = inputs.getItem(SmithingMenu.ADDITIONAL_SLOT);
		ItemStack result = ItemStack.EMPTY;
		if (base.isBroken() && !addition.isEmpty() && base.isValidRepairItem(addition)) {
			result = base.copy();
			result.setDamageValue(Math.max(0, result.getMaxDamage() - 1));
		}

		ResultContainer outputs = ((ItemCombinerMenuAccessor) this).getResultSlots();
		outputs.setRecipeUsed(null);
		outputs.setItem(0, result);
		ci.cancel();
	}
}
