package com.vanillaplus.luck;

import com.vanillaplus.trim.FunctionalTrimHelper;
import com.vanillaplus.trim.TrimCounts;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/**
 * Aggregates all luck sources and exposes the final loot multiplier.
 *
 * <p>Sources currently included:
 * <ul>
 *   <li>Emerald functional trims: +0.5 per piece.</li>
 *   <li>Vanilla Luck effect: +1 per level.</li>
 *   <li>Vanilla Bad Luck effect: -1 per level (user ruling 2026-08-30: bad
 *       luck weakens the treasure multiplier). Every bad-luck source stacks,
 *       and {@link LuckCalculator} floors the result at the configured
 *       half-strength bound.</li>
 *   <li>Extreme luck (unkind alchemy) will be added with that system.</li>
 * </ul>
 */
public final class LuckManager {
	private LuckManager() {
	}

	public static double getLuckLevel(ServerPlayer player) {
		double luck = 0.0;

		TrimCounts trims = FunctionalTrimHelper.from(player);
		luck += trims.luckFromTrims();

		MobEffectInstance luckEffect = player.getEffect(MobEffects.LUCK);
		if (luckEffect != null) {
			luck += luckEffect.getAmplifier() + 1.0;
		}

		MobEffectInstance unluckEffect = player.getEffect(MobEffects.UNLUCK);
		if (unluckEffect != null) {
			luck -= unluckEffect.getAmplifier() + 1.0;
		}

		return luck;
	}

	public static double getMultiplier(ServerPlayer player) {
		return LuckCalculator.calculateMultiplier(getLuckLevel(player));
	}
}
