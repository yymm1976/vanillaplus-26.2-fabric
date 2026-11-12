package com.vanillaplus.mixin;

import com.vanillaplus.expansion.TacticalCombat;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RangedAttackGoal.class)
public class LeaderRangedSpeedMixin {
	@Shadow @Final private Mob mob;
	@Shadow private int attackTime;
	@Inject(method = "tick", at = @At("HEAD"))
	private void fervor(CallbackInfo ci) {
		if (attackTime > 1 && TacticalCombat.until(mob, "vp_fervor") > mob.level().getGameTime()) attackTime--;
	}
}
