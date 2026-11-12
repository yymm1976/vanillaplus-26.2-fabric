package com.vanillaplus.mixin;

import net.minecraft.world.level.storage.loot.LootContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Luck changes quantities in LootLuckScaler, never vanilla rare-entry weights or bonus rolls. */
@Mixin(LootContext.class)
public class LootContextLuckMixin {
	@Inject(method = "getLuck", at = @At("HEAD"), cancellable = true)
	private void quantityOnly(CallbackInfoReturnable<Float> cir) { cir.setReturnValue(0.0f); }
}
