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
 * players are handled by {@link BrewingStandIngredientsSlotMixin}.
 */
@Mixin(BrewingStandBlockEntity.class)
public class BrewingStandBlockEntityMixin {
	@Inject(method = "canPlaceItem", at = @At("HEAD"), cancellable = true)
	private void vanillaplus$gateOminousBottle(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		if (!stack.is(Items.OMINOUS_BOTTLE)) {
			return;
		}

		BrewingStandBlockEntity self = (BrewingStandBlockEntity) (Object) this;
		if (!UnkindAlchemyGate.allowsOminousBottle(self.getLevel(), self.getBlockPos())) {
			cir.setReturnValue(false);
		}
	}
}
