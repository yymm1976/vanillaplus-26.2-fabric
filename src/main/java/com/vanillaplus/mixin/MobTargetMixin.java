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
 */
@Mixin(Mob.class)
public class MobTargetMixin {
	@Inject(method = "setTarget", at = @At("HEAD"), cancellable = true)
	private void vanillaplus$ignoreVoidCloak(LivingEntity target, CallbackInfo ci) {
		if (target instanceof Player player && UnkindAlchemyHandler.hasVoidCloak(player)) {
			ci.cancel();
		}
	}
}
