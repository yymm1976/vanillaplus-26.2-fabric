package com.vanillaplus.mixin;

import com.vanillaplus.alchemy.UnkindAlchemyHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Void Cloak: mobs cannot target the player while the effect is active.
 *
 * <p>Filtering here at the single {@code setTarget} write point (P2-1,
 * round-12 audit) removes the once-per-second {@code clearVoidCloakTargets}
 * sweep: a mob that tries to acquire the cloaked player is refused the moment
 * it tries, and a mob that already held the target loses it when its AI
 * re-evaluates and re-calls {@code setTarget} with the same player.
 */
@Mixin(Mob.class)
public class MobTargetMixin {
	@Inject(method = "setTarget", at = @At("HEAD"), cancellable = true)
	private void vanillaplus$ignoreVoidCloak(LivingEntity target, CallbackInfo ci) {
		if (target instanceof Player player && UnkindAlchemyHandler.hasVoidCloak(player)) {
			ci.cancel();
		}
	}

	@Inject(method = "getTarget", at = @At("RETURN"), cancellable = true)
	private void vanillaplus$clearExistingTarget(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<LivingEntity> cir) {
		LivingEntity target = cir.getReturnValue();
		if (target != null && UnkindAlchemyHandler.hasVoidCloak(target)) {
			((Mob) (Object) this).setTarget(null);
			cir.setReturnValue(null);
		}
	}
}
