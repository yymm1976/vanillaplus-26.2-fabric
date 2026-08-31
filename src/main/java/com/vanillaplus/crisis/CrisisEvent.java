package com.vanillaplus.crisis;

import com.vanillaplus.config.VanillaPlusConfig;

/**
 * Unified crisis event types with configurable amounts.
 */
public enum CrisisEvent {
	ZOMBIE_KILL(() -> VanillaPlusConfig.crisisZombieKill),
	LEADER_KILL(() -> VanillaPlusConfig.crisisLeaderKill),
	BOSS_KILL(() -> VanillaPlusConfig.crisisBossKill),
	NETHER_ENTRY(() -> VanillaPlusConfig.crisisNetherEntry),
	END_ENTRY(() -> VanillaPlusConfig.crisisEndEntry),
	RAID(() -> VanillaPlusConfig.crisisRaid),
	TRIAL(() -> VanillaPlusConfig.crisisTrial),
	STRUCTURE_RESET(() -> VanillaPlusConfig.crisisStructureReset),
	DRAGON_RESPAWN(() -> VanillaPlusConfig.crisisDragonRespawn);

	private final java.util.function.DoubleSupplier amountSupplier;

	CrisisEvent(java.util.function.DoubleSupplier amountSupplier) {
		this.amountSupplier = amountSupplier;
	}

	public double amount() {
		return amountSupplier.getAsDouble();
	}
}
