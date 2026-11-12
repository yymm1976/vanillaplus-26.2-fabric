package com.vanillaplus.mixin;

import com.vanillaplus.expansion.TacticalCombat;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MeleeAttackGoal.class)
public class LeaderAttackSpeedMixin {
	@Shadow @Final protected PathfinderMob mob;
	@Shadow private int ticksUntilNextAttack;
	@Inject(method = "resetAttackCooldown", at = @At("TAIL"))
	private void fervor(CallbackInfo ci) {
		if (TacticalCombat.until(mob, "vp_fervor") > mob.level().getGameTime())
			ticksUntilNextAttack = Math.max(1, ticksUntilNextAttack / 2);
	}
}
