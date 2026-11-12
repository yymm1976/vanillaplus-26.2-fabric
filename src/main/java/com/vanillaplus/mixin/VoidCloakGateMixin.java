package com.vanillaplus.mixin;

import com.vanillaplus.effect.ModEffectIds;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Void Cloak caps max health at five hearts; that is survivable for a player
 * with gear and food, but lethal for most mobs, so the effect is restricted
 * to players. The single-argument {@code addEffect} is final and delegates to
 * the two-argument one, so gating the latter covers every path.
 */
@Mixin(LivingEntity.class)
public class VoidCloakGateMixin {
	@Inject(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
			at = @At("HEAD"), cancellable = true)
	private void vanillaplus$gateVoidCloak(MobEffectInstance effect, Entity source, CallbackInfoReturnable<Boolean> cir) {
		if (effect.getEffect().is(ModEffectIds.VOID_CLOAK) && !((Object) this instanceof Player)) {
			cir.setReturnValue(false);
		}
	}
}
