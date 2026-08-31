package com.vanillaplus.mixin;

import com.vanillaplus.config.VanillaPlusConfig;
import com.vanillaplus.crisis.CrisisManager;
import com.vanillaplus.crisis.LeaderHelper;
import com.vanillaplus.world.WorldEventHandler;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hostile-mob spawn rules (blueprint sections 3.3 and 6.1): leaders, biome
 * equipment and, above crisis 70, the infestation that makes a kill spawn
 * silverfish.
 *
 * <p>Everything here is hostile-mob only. Applying it to {@code Mob} at large
 * would put infestation on cattle, sheep and villagers.
 */
@Mixin(Mob.class)
public class MobMixin {
	@Inject(method = "finalizeSpawn", at = @At("HEAD"))
	private void vanillaplus$onFinalizeSpawn(
			ServerLevelAccessor level,
			DifficultyInstance difficulty,
			EntitySpawnReason reason,
			SpawnGroupData spawnData,
			CallbackInfoReturnable<SpawnGroupData> cir) {
		Mob self = (Mob) (Object) this;
		LeaderHelper.tryMakeLeader(self, level, reason);
		WorldEventHandler.applyEquipment(self, level);

		if (!(self instanceof Monster)) {
			return;
		}
		if (CrisisManager.isInfestedHigh() && level.getRandom().nextFloat() < VanillaPlusConfig.crisisInfestedChance) {
			self.addEffect(new MobEffectInstance(MobEffects.INFESTED, MobEffectInstance.INFINITE_DURATION, 0, false, true));
		}
	}
}
