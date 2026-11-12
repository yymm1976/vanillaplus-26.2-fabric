package com.vanillaplus.mixin;

import com.vanillaplus.crisis.CrisisEvent;
import com.vanillaplus.crisis.CrisisReportData;
import com.vanillaplus.knowledge.KnowledgeProgress;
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

	/** State seen at the end of the previous tick, for round detection. */
	@Unique
	private TrialSpawnerState vanillaplus$lastState = TrialSpawnerState.INACTIVE;

	@Accessor("stateAccessor")
	abstract TrialSpawner.StateAccessor getStateAccessor();

	@Inject(method = "applyOminous", at = @At("HEAD"))
	private void vanillaplus$clearOrdinaryRound(ServerLevel level, BlockPos pos, CallbackInfo ci) {
		KnowledgeProgress.finishTrialRound(level, pos, false);
	}

	@Inject(method = "tickServer", at = @At("HEAD"))
	private void vanillaplus$reportTrial(ServerLevel level, BlockPos pos, boolean ominous, CallbackInfo ci) {
		// 试炼归来 (design 3.5 / 7): leaving ACTIVE means one round was really
		// finished. The state is read before the tick body recomputes it, so this
		// is exactly the transition, not a player merely standing near the cage.
		TrialSpawnerState current = getStateAccessor().getState();
		if (current == TrialSpawnerState.WAITING_FOR_REWARD_EJECTION && vanillaplus$lastState != current) {
			KnowledgeProgress.finishTrialRound(level, pos, !ominous);
		} else if (vanillaplus$lastState == TrialSpawnerState.ACTIVE && current != TrialSpawnerState.ACTIVE) {
			KnowledgeProgress.finishTrialRound(level, pos, false);
		}
		vanillaplus$lastState = current;

		if (vanillaplus$reported || current != TrialSpawnerState.ACTIVE) {
			return;
		}
		vanillaplus$reported = true;
		CrisisReportData.reportOnce(level, trialKey(level, pos), CrisisEvent.TRIAL);
	}

	/** Every mob this spawner creates is tagged, so damage to it can be attributed. */
	@Inject(method = "spawnMob", at = @At("RETURN"))
	private void vanillaplus$tagTrialMob(ServerLevel level, BlockPos pos,
			org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<java.util.Optional<java.util.UUID>> cir) {
		cir.getReturnValue().ifPresent(mob -> KnowledgeProgress.registerTrialMob(level, pos, mob));
	}

	@Unique
	private static String trialKey(ServerLevel level, BlockPos pos) {
		return "trial:" + level.dimension().identifier() + ":" + pos.asLong();
	}
}
