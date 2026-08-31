package com.vanillaplus.mixin;

import com.vanillaplus.wither.WitherCrisisHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.hurtingprojectile.WitherSkull;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Routes blue-skull entity hits to the crisis handler (crisis bonus damage and
 * the short 抗性降低, user ruling). Vanilla's own 8.0 magic hit still runs —
 * this only adds on top of it, and only for dangerous (blue) skulls.
 */
@Mixin(WitherSkull.class)
public class WitherSkullMixin {
	@Inject(method = "onHitEntity", at = @At("HEAD"))
	private void vanillaplus$blueSkullCrisisHit(EntityHitResult hitResult, CallbackInfo ci) {
		WitherSkull skull = (WitherSkull) (Object) this;
		if (!(skull.level() instanceof ServerLevel) || !(hitResult.getEntity() instanceof LivingEntity victim)) {
			return;
		}
		WitherCrisisHandler.onSkullHit(skull, victim);
	}
}
