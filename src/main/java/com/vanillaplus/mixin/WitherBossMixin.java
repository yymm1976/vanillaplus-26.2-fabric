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

	/**
	 * Blueprint v0.10 4.1: the dash itself must not fire skulls. This overload
	 * is the only place a wither skull is constructed (26.2 bytecode: the
	 * targeting attack and the idle random shots both call it), so cancelling
	 * this single call suppresses firing without disabling the rest of the AI
	 * and without deleting entities after the fact.
	 */
	@Inject(method = "performRangedAttack(IDDDZ)V", at = @At("HEAD"), cancellable = true)
	private void vanillaplus$noSkullWhileCharging(int head, double x, double y, double z, boolean dangerous,
			CallbackInfo ci) {
		if (WitherCrisisHandler.isCharging((WitherBoss) (Object) this)) {
			ci.cancel();
		}
	}
}
