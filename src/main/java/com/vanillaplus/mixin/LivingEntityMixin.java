package com.vanillaplus.mixin;

import com.vanillaplus.alchemy.UnkindAlchemyHandler;
import com.vanillaplus.combat.CombatManager;
import com.vanillaplus.ecology.ArthropodHandler;
import com.vanillaplus.ecology.InfestedHelper;
import com.vanillaplus.effect.ModEffectIds;
import com.vanillaplus.effect.ModEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Applies sword parry, unkind alchemy fire/fall behaviours on LivingEntity.
 */
@Mixin(LivingEntity.class)
public class LivingEntityMixin {
	@Unique
	private boolean vanillaplus$handlingHurt = false;

	@Unique
	private static final ThreadLocal<Boolean> VANILLAPLUS$REFLECTING_THORNS = ThreadLocal.withInitial(() -> false);

	/**
	 * Web-walking. NOTE (round-12 audit, P2-2 re-verification): vanilla's
	 * cobweb slowdown does NOT come from {@code getBlockSpeedFactor} — 26.2
	 * bytecode shows COBWEB registers no {@code speedFactor} (stays 1.0; the
	 * 0.4 blocks are soul sand and honey) and WebBlock#entityInside edits
	 * movement directly. A RETURN gate on {@code != 1.0} would therefore
	 * disable the feature, and the block read here is unavoidable; it stays at
	 * HEAD so the answer overrides the (never-taken) vanilla web path.
	 */
	@Inject(method = "getBlockSpeedFactor", at = @At("HEAD"), cancellable = true)
	private void vanillaplus$walkThroughWebs(CallbackInfoReturnable<Float> cir) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (!self.level().getBlockState(self.blockPosition()).is(Blocks.COBWEB)) {
			return;
		}
		if (!ArthropodHandler.walksThroughWebs(self)) {
			return;
		}
		if (!self.level().isClientSide()) {
			InfestedHelper.breakTouchingWebs(self);
		}
		cir.setReturnValue(1.0F);
	}

	@Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
	private void vanillaplus$onHurtServer(ServerLevel level, DamageSource source, float amount,
			CallbackInfoReturnable<Boolean> cir) {
		if (vanillaplus$handlingHurt) {
			return;
		}

		LivingEntity self = (LivingEntity) (Object) this;

		if (source.is(DamageTypeTags.IS_FIRE) && UnkindAlchemyHandler.shouldCancelFireDamage(self)) {
			cir.setReturnValue(false);
			return;
		}

		if (self instanceof ServerPlayer player) {
			float newAmount = CombatManager.handleDamage(player, source, amount);
			if (newAmount != amount) {
				boolean accepted = false;
				vanillaplus$handlingHurt = true;
				try {
					accepted = self.hurtServer(level, source, newAmount);
					cir.setReturnValue(accepted);
				} finally {
					vanillaplus$handlingHurt = false;
				}
				// The parry cancels this outer call at HEAD, so its TAIL stage
				// never runs and the reflect must be made here: once, for the
				// original amount the parry discounted, and only when vanilla
				// accepted the reduced hurt.
				if (accepted) {
					vanillaplus$reflectThorns(level, source, amount);
				}
			}
		}
	}

	/**
	 * Thorns reflects only what vanilla actually accepted: invulnerability
	 * frames, invulnerable targets and dying entities all reject the hurt after
	 * the HEAD stage, and vanilla answers those with no thorns at all. The
	 * HEAD stage must stay for the parry (it re-dispatches a reduced hurt and
	 * cancels this outer call, so a parried hit reflects from the HEAD branch
	 * with the original amount); this TAIL stage therefore only covers hits
	 * that parry did not modify. The handlingHurt guard skips the re-dispatched
	 * inner call, so every accepted hit reflects exactly once.
	 */
	@Inject(method = "hurtServer", at = @At("TAIL"))
	private void vanillaplus$reflectThornsOnTail(ServerLevel level, DamageSource source, float amount,
			CallbackInfoReturnable<Boolean> cir) {
		if (vanillaplus$handlingHurt || !cir.getReturnValueZ()) {
			return;
		}
		vanillaplus$reflectThorns(level, source, amount);
	}

	@Unique
	private void vanillaplus$reflectThorns(ServerLevel level, DamageSource source, float amount) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (UnkindAlchemyHandler.hasLavaBlood(self) && source.getEntity() instanceof LivingEntity attacker
				&& attacker != self && UnkindAlchemyHandler.isMeleeDamage(source)) attacker.igniteForSeconds(4.0f);
		if (!self.hasEffect(ModEffects.holder(ModEffectIds.THORNS_AURA))
				|| VANILLAPLUS$REFLECTING_THORNS.get()
				|| !vanillaplus$isMeleeRetaliatable(source)) {
			return;
		}

		Entity attacker = source.getDirectEntity();
		if (attacker instanceof LivingEntity living && living != self) {
			VANILLAPLUS$REFLECTING_THORNS.set(true);
			try {
				float reflected = (float) (amount * com.vanillaplus.config.VanillaPlusConfig.thornsReflectFraction);
				if (reflected > 0.0f) {
					living.hurtServer(level, self.damageSources().thorns(self), reflected);
				}
			} finally {
				VANILLAPLUS$REFLECTING_THORNS.set(false);
			}
		}
	}

	@Inject(method = "getMaxHealth", at = @At("RETURN"), cancellable = true)
	private void vanillaplus$voidHealthCap(CallbackInfoReturnable<Float> cir) {
		if (UnkindAlchemyHandler.hasVoidCloak((LivingEntity) (Object) this)) cir.setReturnValue(10.0f);
	}

	@Inject(method = "isBlocking", at = @At("HEAD"), cancellable = true)
	private void vanillaplus$frenzyDisablesShield(CallbackInfoReturnable<Boolean> cir) {
		if (UnkindAlchemyHandler.hasFrenzy((LivingEntity) (Object) this)) {
			cir.setReturnValue(false);
		}
	}

	@Inject(method = "startUsingItem", at = @At("HEAD"), cancellable = true)
	private void vanillaplus$frenzyPreventsRaising(net.minecraft.world.InteractionHand hand,
			org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (UnkindAlchemyHandler.hasFrenzy(self)
				&& self.getItemInHand(hand).has(net.minecraft.core.component.DataComponents.BLOCKS_ATTACKS)) ci.cancel();
	}

	/**
	 * Thorns only answer a direct melee hit. Vanilla already groups magic,
	 * thorns and explosions under {@code avoids_guardian_thorns} and the void
	 * under {@code bypasses_invulnerability}; {@code DamageSource.isDirect()}
	 * covers projectiles because their direct entity is the projectile itself.
	 */
	@Unique
	private static boolean vanillaplus$isMeleeRetaliatable(DamageSource source) {
		return source.isDirect()
				&& !source.is(DamageTypeTags.AVOIDS_GUARDIAN_THORNS)
				&& !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
				&& !source.is(DamageTypeTags.IS_FIRE)
				&& !source.is(DamageTypeTags.IS_FALL)
				&& !source.is(DamageTypeTags.IS_DROWNING)
				&& !source.is(DamageTypeTags.IS_FREEZING)
				&& !source.is(DamageTypeTags.IS_LIGHTNING);
	}

	@Inject(method = "causeFallDamage", at = @At("HEAD"), cancellable = true)
	private void vanillaplus$gravityShiftFall(double distance, float damageMultiplier, DamageSource source,
			CallbackInfoReturnable<Boolean> cir) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (UnkindAlchemyHandler.shouldCancelFallDamage(self)) {
			UnkindAlchemyHandler.onGravityLand(self);
			cir.setReturnValue(false);
		}
	}

	/**
	 * 抗性降低 enters vanilla's own 25-point damage budget (blueprint v0.10
	 *增补, user ruling 2026-08-31): inside
	 * {@code getDamageAfterMagicAbsorb} vanilla asks
	 * {@code hasEffect(RESISTANCE)} once and {@code getEffect(RESISTANCE)} once;
	 * both redirects answer "resistance minus vulnerability" instead. The
	 * budget arithmetic, the {@code max(0)} clamp, the {@code BYPASSES_*} tag
	 * gates and the damage-resisted stats all stay vanilla code.
	 *
	 * <p>When neither effect is present the redirects return vanilla's own
	 * answers untouched, so entities in ordinary play never enter this path.
	 * A vulnerability present together with resistance always answers the
	 * net-grade synthetic instance (see the peeling note on the second
	 * redirect); its amplifier value never constructs a MobEffectInstance with
	 * a negative value, because the constructor clamps to [0,255] and the
	 * subclass overrides {@code getAmplifier} instead.
	 */
	@Redirect(method = "getDamageAfterMagicAbsorb", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;hasEffect(Lnet/minecraft/core/Holder;)Z"))
	private boolean vanillaplus$resistanceOrVulnerability(LivingEntity self,
			net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> resistance) {
		return self.hasEffect(resistance)
				|| self.hasEffect(com.vanillaplus.effect.ModEffects.holder(
						com.vanillaplus.effect.ModEffectIds.VULNERABILITY));
	}

	@Redirect(method = "getDamageAfterMagicAbsorb", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;getEffect(Lnet/minecraft/core/Holder;)Lnet/minecraft/world/effect/MobEffectInstance;"))
	private net.minecraft.world.effect.MobEffectInstance vanillaplus$netResistanceGrade(LivingEntity self,
			net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> resistance) {
		net.minecraft.world.effect.MobEffectInstance vanilla = self.getEffect(resistance);
		net.minecraft.world.effect.MobEffectInstance vulnerability = self.getEffect(
				com.vanillaplus.effect.ModEffects.holder(com.vanillaplus.effect.ModEffectIds.VULNERABILITY));
		// -1 encodes "no vulnerability" for the pure wiring function below.
		int vulnerabilityGrade = vulnerability == null ? -1
				: Math.min(vulnerability.getAmplifier() + 1,
						com.vanillaplus.effect.ResistanceBudget.MAX_GRADE);
		if (vulnerabilityGrade < 0) {
			return vanilla;
		}

		int resistanceGrade = vanilla == null ? 0 : vanilla.getAmplifier() + 1;
		// Peeling (P1-新1, round-12 audit): with a vulnerability present the
		// answer is always the net-grade instance — including the
		// resistance-still-wins branch. Returning `vanilla` there served the
		// full-strength effect and silently ignored the peel (R4+V3 answered
		// ×0.2 instead of the documented ×0.4).
		int amplifier = com.vanillaplus.effect.ResistanceBudget.resolvedAmplifier(resistanceGrade, vulnerabilityGrade);
		return new net.minecraft.world.effect.MobEffectInstance(resistance) {
			@Override
			public int getAmplifier() {
				return amplifier;
			}
		};
	}
}
