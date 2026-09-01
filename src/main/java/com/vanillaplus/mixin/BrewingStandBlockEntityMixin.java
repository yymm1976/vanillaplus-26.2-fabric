package com.vanillaplus.mixin;

import com.vanillaplus.alchemy.UnkindAlchemyGate;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Unkind alchemy gate for the hopper path: {@code canPlaceItem} is only
 * reached through {@code canPlaceItemThroughFace}, so it covers hoppers while
 * players are handled by {@link BrewingStandIngredientsSlotMixin}. This path
 * calls the automation entry point, which never consults the clicker capture
 * (P2-新1, round-13 audit) — a ThreadLocal leaked by a crashed menu click
 * cannot authorise a hopper, so automation can never launder an Ominous
 * Bottle past the advancement.
 */
@Mixin(BrewingStandBlockEntity.class)
public class BrewingStandBlockEntityMixin {
	@Inject(method = "canPlaceItem", at = @At("HEAD"), cancellable = true)
	private void vanillaplus$gateOminousBottle(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		if (!stack.is(Items.OMINOUS_BOTTLE)) {
			return;
		}

		BrewingStandBlockEntity self = (BrewingStandBlockEntity) (Object) this;
		if (!UnkindAlchemyGate.allowsOminousBottleFromAutomation(self.getLevel())) {
			cir.setReturnValue(false);
		}
	}
}
