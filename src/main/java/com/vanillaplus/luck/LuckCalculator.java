package com.vanillaplus.luck;

import com.vanillaplus.config.VanillaPlusConfig;

/**
 * Smooth soft-cap luck formula.
 *
 * <p>Approved by the user:
 * <pre>
 * multiplier = min(maxMultiplier, 1 + (maxMultiplier - 1) * (1 - exp(-luck / K)))
 * </pre>
 * The multiplier is clamped so the absolute maximum is exactly the vanilla
 * maximum times {@link VanillaPlusConfig#luckMaxMultiplier}. Bad luck (negative
 * luck levels) weakens the multiplier, but every bad-luck source stacked
 * bottoms out at {@link VanillaPlusConfig#luckBadLuckFloor} (user ruling:
 * at most half).
 */
public final class LuckCalculator {
	private LuckCalculator() {
	}

	public static double calculateMultiplier(double luck) {
		double k = VanillaPlusConfig.luckK;
		double max = Math.min(2.0, VanillaPlusConfig.luckMaxMultiplier);
		double soft = 1.0 + (max - 1.0) * (1.0 - Math.exp(-luck / k));
		return Math.min(max, Math.max(VanillaPlusConfig.luckBadLuckFloor, soft));
	}
}
