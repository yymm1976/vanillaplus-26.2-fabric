package com.vanillaplus.mixin;

import com.vanillaplus.ecology.InfestedHelper;
import net.minecraft.world.entity.monster.Silverfish;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lets silverfish periodically try to possess a nearby hostile mob.
 *
 * <p>The possession cooldown lives on the entity itself as a mixin field
 * (P2-4, round-12 audit): the old per-tick write into a global synchronized
 * WeakHashMap bought monitor traffic and boxing for state that only ever
 * serves this one tick loop. Death drops the field with the entity, so there
 * is no map to leak from either.
 */
@Mixin(Silverfish.class)
public class SilverfishMixin {
	@Unique
	private int vanillaplus$possessCooldown;

	@Inject(method = "tick", at = @At("HEAD"))
	private void vanillaplus$tryPossess(CallbackInfo ci) {
		Silverfish self = (Silverfish) (Object) this;
		if (self.level().isClientSide()) {
			return;
		}

		if (vanillaplus$possessCooldown > 0) {
			vanillaplus$possessCooldown--;
			return;
		}

		InfestedHelper.tryPossess(self);
	}

	@Unique
	public void vanillaplus$setPossessCooldown(int ticks) {
		this.vanillaplus$possessCooldown = ticks;
	}
}
