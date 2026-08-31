package com.vanillaplus.trim;

import com.vanillaplus.config.VanillaPlusConfig;

/**
 * Number of functional trim pieces currently worn.
 *
 * <p>Each armor piece can carry one trim; same/different material effects
 * stack per piece (blueprint section 2.1).
 */
public record TrimCounts(
		int copper,
		int redstone,
		int ironNetherite,
		int emerald) {

	public static final TrimCounts NONE = new TrimCounts(0, 0, 0, 0);

	public double luckFromTrims() {
		return emerald * VanillaPlusConfig.trimLuckPerPiece;
	}

	public boolean isEmpty() {
		return copper == 0 && redstone == 0 && ironNetherite == 0 && emerald == 0;
	}
}
