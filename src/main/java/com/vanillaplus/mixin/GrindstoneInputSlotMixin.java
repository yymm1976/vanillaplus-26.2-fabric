package com.vanillaplus.mixin;

import com.vanillaplus.archaeology.PrecisionStripAccess;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = {"net.minecraft.world.inventory.GrindstoneMenu$2", "net.minecraft.world.inventory.GrindstoneMenu$3"})
public class GrindstoneInputSlotMixin {
	@Unique private GrindstoneMenu vanillaplus$menu;
	@Inject(method = "<init>", at = @At("RETURN"))
	private void rememberMenu(GrindstoneMenu menu, net.minecraft.world.Container container, int index, int x, int y, CallbackInfo ci) {
		vanillaplus$menu = menu;
	}
	@Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
	private void allowBook(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		if (stack.is(Items.BOOK)) cir.setReturnValue(((PrecisionStripAccess) vanillaplus$menu).vanillaplus$stripUnlocked());
	}
}
