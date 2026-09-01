package com.vanillaplus.mixin;

import com.vanillaplus.wither.WitherCrisisHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.hurtingprojectile.WitherSkull;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Routes blue-skull entity hits to the crisis handler and rides the crisis
 * bonus onto vanilla's own damage constant.
 *
 * <p>The bonus is folded into the {@code ldc 8.0f} of {@code onHitEntity}
 * (bytecode: exactly one 8.0f site — the owner-is-living hurt; the two 5.0f
 * sites are the owner-dead heal and the non-living branch and stay untouched),
 * NOT a second {@code hurtServer} call: same-tick hits settle only their
 * overflow against the invulnerability window, so a separate bonus hit was
 * either swallowed or replaced the 8.0 entirely (P1-新2, round-12 audit). One
 * constant edit keeps the hit single, difficulty-scaled and inside the
 * freshly-applied 抗性降低 window. The javadoc of
 * {@code WitherCrisisHandler#onSkullHit} documents the remaining hook duty.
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

	@ModifyConstant(method = "onHitEntity", constant = @Constant(floatValue = 8.0F), allow = 1)
	private float vanillaplus$crisisBonusDamage(float constant) {
		WitherSkull skull = (WitherSkull) (Object) this;
		if (!skull.isDangerous()) {
			return constant;
		}
		return WitherCrisisHandler.blueSkullEntityDamage();
	}
}
