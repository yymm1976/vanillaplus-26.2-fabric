package com.vanillaplus.mixin;

import com.vanillaplus.wither.WitherCrisisHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Drives the wither crisis behaviours (blueprint v0.10): one tail hook on the
 * server AI step runs the charge state machine and the one-shot half-health
 * guard squad; {@code forget} clears the per-wither state on removal.
 *
 * <p>The blue-skull chance replaces vanilla's {@code 0.001f} roll (which
 * bytecode places only on head 0's attack against its actual target — the
 * idle random shots keep their unconditional {@code dangerous=true}).
 */
@Mixin(WitherBoss.class)
public abstract class WitherBossMixin {
	@Inject(method = "customServerAiStep", at = @At("TAIL"))
	private void vanillaplus$witherCrisisTick(ServerLevel level, CallbackInfo ci) {
		WitherCrisisHandler.tick((WitherBoss) (Object) this);
	}

	@ModifyConstant(method = "performRangedAttack(ILnet/minecraft/world/entity/LivingEntity;)V",
			constant = @Constant(floatValue = 0.001F), allow = 1)
	private float vanillaplus$blueSkullChance(float constant) {
		return (float) WitherCrisisHandler.blueSkullChance(
				com.vanillaplus.crisis.CrisisManager.get());
	}
}
