package com.vanillaplus.mixin;

import com.vanillaplus.archaeology.PrecisionStripAccess;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.world.inventory.GrindstoneMenu$4")
public abstract class GrindstoneResultSlotMixin extends Slot {
	@Shadow @Final private GrindstoneMenu this$0;
	protected GrindstoneResultSlotMixin(Container container, int index, int x, int y) { super(container, index, x, y); }
	@Override public boolean mayPickup(Player player) {
		var strip = (PrecisionStripAccess) this$0;
		return strip.vanillaplus$isStripRecipe() ? strip.vanillaplus$canTakeStrip(player) : super.mayPickup(player);
	}
	@Inject(method = "onTake", at = @At("HEAD"), cancellable = true)
	private void takeBook(Player player, ItemStack stack, CallbackInfo ci) {
		var strip = (PrecisionStripAccess) this$0;
		if (strip.vanillaplus$isStripRecipe()) { strip.vanillaplus$takeStrip(player); ci.cancel(); }
	}
}
