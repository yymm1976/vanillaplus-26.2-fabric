package com.vanillaplus.mixin;

import com.vanillaplus.ecology.InfestedHelper;
import net.minecraft.world.entity.monster.Silverfish;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lets silverfish periodically try to possess a nearby hostile mob.
 */
@Mixin(Silverfish.class)
public class SilverfishMixin {
	@Inject(method = "tick", at = @At("HEAD"))
	private void vanillaplus$tryPossess(CallbackInfo ci) {
		Silverfish self = (Silverfish) (Object) this;
		if (self.level().isClientSide()) {
			return;
		}

		
		int cooldown = InfestedHelper.getCooldown(self);
		if (cooldown > 0) {
			InfestedHelper.setCooldown(self, cooldown - 1);
			return;
		}

		InfestedHelper.tryPossess(self);
	}
}
