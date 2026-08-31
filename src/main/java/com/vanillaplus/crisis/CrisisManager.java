package com.vanillaplus.crisis;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;

/**
 * Server-wide dynamic crisis value (blueprint section 6.1).
 *
 * <p>Hidden value shared by every player. Kills and world events raise it; a
 * player death takes a third of it away. Players only ever see the two chat
 * reminders at 40 and 70, never the number itself.
 *
 * <p>The value lives in overworld {@link CrisisSavedData}. {@link #setServer}
 * is called once when the server starts, never from a tick loop.
 */
public final class CrisisManager {
	private CrisisManager() {
	}

	private static double crisis = 0.0;
	private static boolean warned40 = false;
	private static boolean warned70 = false;
	private static MinecraftServer currentServer;
	private static CrisisSavedData savedData;

	public static double get() {
		return crisis;
	}

	public static void setServer(MinecraftServer server) {
		currentServer = server;
		if (server == null) {
			savedData = null;
			crisis = 0.0;
			warned40 = false;
			warned70 = false;
			return;
		}

		ServerLevel overworld = server.overworld();
		if (overworld == null) {
			return;
		}
		savedData = overworld.getDataStorage().computeIfAbsent(CrisisSavedData.TYPE);
		crisis = savedData.value;
		// The reminder flags follow the loaded value, so a restart neither
		// re-spams a message the world already saw nor skips one it missed.
		warned40 = crisis >= 40.0;
		warned70 = crisis >= 70.0;
	}

	public static void add(double amount) {
		crisis = Math.max(0.0, crisis + amount);
		commit();
	}

	public static void onPlayerDeath() {
		crisis = crisis * (2.0 / 3.0);
		commit();
	}

	/** Unified event entry point. */
	public static void onEvent(CrisisEvent event) {
		add(event.amount());
	}

	/**
	 * Leader squad spawn chance: linear in the crisis value with a small jump
	 * from 40 upwards (blueprint section 6.1).
	 */
	public static double getLeaderChance() {
		double chance = 0.01 + crisis * 0.001;
		if (crisis >= 40.0) {
			chance += 0.03;
		}
		return Math.min(0.5, chance);
	}

	public static boolean shouldSpawnLeader(RandomSource random) {
		return random.nextDouble() < getLeaderChance();
	}

	public static boolean isInfestedHigh() {
		return crisis > 70.0;
	}

	private static void commit() {
		if (savedData != null) {
			savedData.value = crisis;
			savedData.setDirty();
		}
		checkWarnings();
	}

	private static void checkWarnings() {
		if (currentServer == null) {
			return;
		}
		if (!warned40 && crisis >= 40.0) {
			warned40 = true;
			currentServer.getPlayerList().broadcastSystemMessage(
					Component.translatable("vanillaplus.crisis.warning.40"), false);
		}
		if (!warned70 && crisis >= 70.0) {
			warned70 = true;
			currentServer.getPlayerList().broadcastSystemMessage(
					Component.translatable("vanillaplus.crisis.warning.70"), false);
		}
	}
}
