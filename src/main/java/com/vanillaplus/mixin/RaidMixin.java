package com.vanillaplus.mixin;

import com.vanillaplus.crisis.CrisisEvent;
import com.vanillaplus.crisis.CrisisReportData;
import com.vanillaplus.knowledge.KnowledgeProgress;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.raid.Raid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.OptionalInt;

/**
 * Raises the crisis value once per raid.
 *
 * <p>A Raid is rebuilt from {@code raids.dat} on every restart, so the
 * in-memory flag alone would credit the same still-active raid again after a
 * reload. The persisted key is the raid id vanilla assigns and persists.
 */
@Mixin(Raid.class)
public class RaidMixin {
	@Unique
	private boolean vanillaplus$reported = false;

	@Unique
	private boolean vanillaplus$credited = false;

	@Inject(method = "tick", at = @At("HEAD"))
	private void vanillaplus$reportRaid(ServerLevel level, CallbackInfo ci) {
		if (vanillaplus$reported) {
			return;
		}

		Raid self = (Raid) (Object) this;
		if (!self.isActive()) {
			return;
		}

		vanillaplus$reported = true;
		CrisisReportData.reportOnce(level, raidKey(level, self), CrisisEvent.RAID);
	}

	/**
	 * 劫后余物 (design 3.5 / 7): the raid is credited to the players who really
	 * hurt this raid's own members, plus anyone the original 村庄英雄 advancement
	 * already recorded. Standing in the village without fighting does not count.
	 */
	@Inject(method = "tick", at = @At("RETURN"))
	private void vanillaplus$creditRaidWin(ServerLevel level, CallbackInfo ci) {
		Raid self = (Raid) (Object) this;
		if (self.isStopped() || self.isLoss()) {
			KnowledgeProgress.forgetRaid(level, self);
			return;
		}
		if (vanillaplus$credited || !self.isVictory()) {
			return;
		}
		vanillaplus$credited = true;
		KnowledgeProgress.onRaidWon(level, self);
	}

	@Unique
	private static String raidKey(ServerLevel level, Raid raid) {
		OptionalInt id = level.getRaids().getId(raid);
		// The id is absent for the tick in which a raid is still being added.
		String identity = id.isPresent() ? "id" + id.getAsInt() : "center" + raid.getCenter().asLong();
		return "raid:" + level.dimension().identifier() + ":" + identity;
	}
}
