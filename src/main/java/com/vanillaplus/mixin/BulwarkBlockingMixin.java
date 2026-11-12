package com.vanillaplus.mixin;
import com.vanillaplus.item.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlocksAttacks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(BlocksAttacks.class)
public class BulwarkBlockingMixin {
	@Inject(method = "disable", at = @At("HEAD"), cancellable = true)
	private void immune(ServerLevel level, LivingEntity user, float seconds, ItemStack stack, CallbackInfo ci) {
		if (stack.is(ModItems.BULWARK_SHIELD)) ci.cancel();
	}
}
