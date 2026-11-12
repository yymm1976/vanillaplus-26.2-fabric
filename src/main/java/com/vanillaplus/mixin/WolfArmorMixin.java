package com.vanillaplus.mixin;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Broken wolf armour stops absorbing (blueprint 5.1).
 *
 * <p>Vanilla {@code Wolf#canArmorAbsorb} only checks that the body slot holds a
 * wolf armour item and that the damage type does not bypass it; it never looks at
 * durability. Once wolf armour is part of the 装备 tag it can reach its maximum
 * damage, and without this hook a 0-durability piece would still be complete
 * immunity. Intact wolf armour keeps every vanilla rule, and the call sites
 * ({@code actuallyHurt}, the armour hurt sound) read this one decision.
 */
@Mixin(Wolf.class)
public class WolfArmorMixin {
	@Inject(method = "canArmorAbsorb", at = @At("HEAD"), cancellable = true)
	private void vanillaplus$refuseBrokenArmor(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
		// ItemStack#isBroken() is false for an empty stack, so an armoured wolf is
		// the only case this can answer for.
		ItemStack armor = ((Wolf) (Object) this).getBodyArmorItem();
		if (armor.isBroken()) {
			cir.setReturnValue(false);
		}
	}
}
