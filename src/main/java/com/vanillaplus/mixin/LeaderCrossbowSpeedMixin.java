package com.vanillaplus.mixin;

import com.vanillaplus.expansion.TacticalCombat;
import net.minecraft.world.entity.ai.goal.RangedCrossbowAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RangedCrossbowAttackGoal.class)
public class LeaderCrossbowSpeedMixin {
	@Shadow @Final private Monster mob;
	@Shadow private int attackDelay;
	@Inject(method = "tick", at = @At("HEAD"))
	private void fervor(CallbackInfo ci) {
		if (attackDelay > 1 && TacticalCombat.until(mob, "vp_fervor") > mob.level().getGameTime()) attackDelay--;
	}
}
