package com.vanillaplus.mixin;

import com.vanillaplus.alchemy.UnkindAlchemyHandler;
import com.vanillaplus.ecology.ArthropodHandler;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Player melee hit rules: Lava Blood ignites the target, Bane of Arthropods
 * clears Infested and webbing (blueprint 6.2), and a broken weapon cannot swing.
 */
@Mixin(Player.class)
public class PlayerMixin {
	@Inject(method = "attack", at = @At("HEAD"), cancellable = true)
	private void vanillaplus$lavaBloodIgnite(Entity target, CallbackInfo ci) {
		Player self = (Player) (Object) this;
		if (self.getMainHandItem().isBroken()) {
			ci.cancel();
			return;
		}
		if (target instanceof LivingEntity living) {
			UnkindAlchemyHandler.onMeleeAttack(self, living);
			ArthropodHandler.onHit(self, living);
		}
	}

	/**
	 * Blueprint 6.2 sweep web-breaking. Injected at the tail of vanilla's own
	 * sweep (only reached when the swing actually swept), clearing cobwebs in
	 * exactly the sweep's victim region.
	 */
	@Inject(method = "doSweepAttack", at = @At("TAIL"))
	private void vanillaplus$sweepBreakWebs(Entity target, float baseDamage,
			net.minecraft.world.damagesource.DamageSource source, float sweepRatio, CallbackInfo ci) {
		ArthropodHandler.onSweepHit((Player) (Object) this, target.getBoundingBox());
	}
}
