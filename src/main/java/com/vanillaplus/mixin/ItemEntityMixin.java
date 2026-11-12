package com.vanillaplus.mixin;

import com.vanillaplus.resonance.EnchantmentResonance;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Blueprint 3.3 fire-aspect resonance: drops near a player holding a
 * fire-aspect weapon are fire immune, so items can be carried across lava.
 *
 * <p>{@code ItemEntity#fireImmune} is the single choke point of every burn
 * path — {@code Entity.baseTick}'s burn tick and {@code lavaHurt} both
 * short-circuit on it before any damage is applied — so returning true here
 * makes the item survive fire and lava without touching the damage pipeline.
 */
@Mixin(ItemEntity.class)
public class ItemEntityMixin {
	@Inject(method = "fireImmune", require = 0, at = @At("HEAD"), cancellable = true)
	private void vanillaplus$fireAspectProtectsNearbyDrops(CallbackInfoReturnable<Boolean> cir) {
		if (EnchantmentResonance.protectsNearbyDrop((ItemEntity) (Object) this)) {
			cir.setReturnValue(true);
		}
	}
}
