package com.vanillaplus.mixin;

import com.vanillaplus.alchemy.UnkindAlchemyGate;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Unkind alchemy gate for the player path: the brewing stand's ingredient slot
 * refuses an Ominous Bottle until 【击退劫掠】 is complete.
 *
 * <p>{@code mayPlace} is what vanilla consults for both click-to-place and
 * shift-click, on the server, so this covers the whole menu. {@code Slot}'s
 * container on the client is a plain placeholder, so the check simply yields
 * "allowed" there and the server has the final word.
 */
@Mixin(targets = "net.minecraft.world.inventory.BrewingStandMenu$IngredientsSlot")
public class BrewingStandIngredientsSlotMixin {
	@Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
	private void vanillaplus$gateOminousBottle(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		// Slot#container is public and inherited, so no shadow is needed.
		Container held = ((Slot) (Object) this).container;
		if (!stack.is(Items.OMINOUS_BOTTLE) || !(held instanceof BrewingStandBlockEntity stand)) {
			return;
		}
		if (!UnkindAlchemyGate.allowsOminousBottle(stand.getLevel(), stand.getBlockPos())) {
			cir.setReturnValue(false);
		}
	}
}
