package com.vanillaplus.mixin;

import com.vanillaplus.util.EntityDataHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * Leader aura: every second, nearby monsters receive the leader's buff.
 */
@Mixin(Mob.class)
public class LeaderMixin {
	@Inject(method = "tick", at = @At("HEAD"))
	private void vanillaplus$leaderAura(CallbackInfo ci) {
		Mob self = (Mob) (Object) this;
		if (self.level().isClientSide() || self.tickCount % 20 != 0) {
			return;
		}
		if (!EntityDataHelper.getBoolean(self, "vanillaplus_leader", false)) {
			return;
		}

		int type = EntityDataHelper.getInt(self, "vanillaplus_leader_type", 2);
		if (type == 0) com.vanillaplus.expansion.TacticalCombat.mark(self, "vp_fervor", self.level().getGameTime() + 40);
		if (type == 2) self.heal(0.5f);
		AABB area = self.getBoundingBox().inflate(8.0);
		List<Mob> nearby = self.level().getEntitiesOfClass(Mob.class, area,
				mob -> mob != self && mob instanceof Enemy && mob.isAlive());
		for (Mob mob : nearby) {
			switch (type) {
				case 0 -> {
					com.vanillaplus.expansion.TacticalCombat.mark(mob, "vp_fervor", self.level().getGameTime() + 40);
					mob.addEffect(new MobEffectInstance(MobEffects.SPEED, 40, 0, false, false));
					mob.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 40, 0, false, false));
				}
				case 1 -> {
					mob.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 40, 0, false, false));
					com.vanillaplus.expansion.TacticalCombat.mark(mob, "vp_iron_wall", self.level().getGameTime() + 40);
				}
				default -> mob.heal(0.5f);
			}
		}
	}
}
