package com.vanillaplus.mixin;

import com.vanillaplus.crisis.CrisisEvent;
import com.vanillaplus.crisis.CrisisReportData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawner;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Raises the crisis value once per trial spawner.
 *
 * <p>The spawner is rebuilt from its block entity data on every restart, so
 * the in-memory flag alone would credit the same still-ACTIVE spawner again
 * after a reload. The persisted key is its position, which never moves.
 */
@Mixin(TrialSpawner.class)
public abstract class TrialSpawnerMixin {
	@Unique
	private boolean vanillaplus$reported = false;

	@Accessor("stateAccessor")
	abstract TrialSpawner.StateAccessor getStateAccessor();

	@Inject(method = "tickServer", require = 0, at = @At("HEAD"))
	private void vanillaplus$reportTrial(ServerLevel level, BlockPos pos, boolean ominous, CallbackInfo ci) {
		if (vanillaplus$reported || getStateAccessor().getState() != TrialSpawnerState.ACTIVE) {
			return;
		}

		vanillaplus$reported = true;
		CrisisReportData.reportOnce(level, trialKey(level, pos), CrisisEvent.TRIAL);
	}

	@Unique
	private static String trialKey(ServerLevel level, BlockPos pos) {
		return "trial:" + level.dimension().identifier() + ":" + pos.asLong();
	}
}
