package com.vanillaplus.handler;

import com.vanillaplus.alchemy.UnkindAlchemyHandler;
import com.vanillaplus.config.VanillaPlusConfig;
import com.vanillaplus.resonance.EnchantmentResonance;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.phys.AABB;
import com.vanillaplus.combat.CombatManager;
import com.vanillaplus.crisis.CrisisManager;
import com.vanillaplus.luck.ExtremeLuckHandler;
import com.vanillaplus.selftest.VanillaPlusSelfTest;
import com.vanillaplus.trim.TrimAttributeManager;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerPlayer;

/**
 * Server-side periodic handlers.
 *
 * <p>Refreshes functional trim attribute modifiers and ticks sword/shield
 * combat state on server players.
 */
public final class ModServerEvents {
	private static boolean selfTestDone;

	private ModServerEvents() {
	}

	public static void init() {
		CombatManager.init();
		ExtremeLuckHandler.init();
		TrimAttributeManager.init();

		ServerLifecycleEvents.SERVER_STARTED.register(CrisisManager::setServer);
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> CrisisManager.setServer(null));

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				TrimAttributeManager.update(player);
				CombatManager.tick(player);
				ExtremeLuckHandler.tick(player);
				UnkindAlchemyHandler.applyWaterWeakness(player);
				EnchantmentResonance.tick(player);
			}

			if (server.getTickCount() % 20 == 0) {
				clearVoidCloakTargets(server);
				provokeEndermen(server);
			}

			if (VanillaPlusSelfTest.requested() && !selfTestDone && server.getTickCount() >= 20) {
				selfTestDone = true;
				VanillaPlusSelfTest.run(server);
				server.halt(false);
			}
		});
	}


	private static void clearVoidCloakTargets(net.minecraft.server.MinecraftServer server) {
		for (net.minecraft.server.level.ServerLevel level : server.getAllLevels()) {
			for (ServerPlayer player : level.players()) {
				if (!UnkindAlchemyHandler.hasVoidCloak(player)) {
					continue;
				}
				AABB area = player.getBoundingBox().inflate(48.0);
				for (Monster monster : level.getEntitiesOfClass(Monster.class, area,
						mob -> mob.getTarget() == player)) {
					monster.setTarget(null);
				}
			}
		}
	}

	/**
	 * Blueprint 6.1: above crisis 70, endermen hunt low-health players on their
	 * own (落井下石). The check runs once per second; each unoccupied enderman
	 * near a struggling player rolls the configured per-second chance, so the
	 * behaviour stays probabilistic rather than a guaranteed swarm.
	 */
	private static void provokeEndermen(net.minecraft.server.MinecraftServer server) {
		if (!CrisisManager.isInfestedHigh()) {
			return;
		}
		for (net.minecraft.server.level.ServerLevel level : server.getAllLevels()) {
			for (ServerPlayer player : level.players()) {
				if (player.isCreative() || player.isSpectator()) {
					continue;
				}
				if (player.getHealth() > player.getMaxHealth() * VanillaPlusConfig.crisisEndermanHealthFraction) {
					continue;
				}
				AABB area = player.getBoundingBox().inflate(32.0);
				for (EnderMan enderman : level.getEntitiesOfClass(EnderMan.class, area,
						mob -> mob.isAlive() && mob.getTarget() == null)) {
					if (enderman.getRandom().nextDouble() < VanillaPlusConfig.crisisEndermanProvokeChance) {
						enderman.setTarget(player);
					}
				}
			}
		}
	}
}
