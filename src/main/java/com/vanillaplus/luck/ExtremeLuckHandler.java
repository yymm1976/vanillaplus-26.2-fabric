package com.vanillaplus.luck;

import com.vanillaplus.config.VanillaPlusConfig;
import com.vanillaplus.util.EntityDataHelper;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Switches the player to long Bad Luck when an extreme luck effect ends.
 *
 * <p>Extreme luck is represented by a high-amplifier vanilla Luck effect
 * (amplifier >= 4). Blueprint section 7.1 requires a seamless transition.
 *
 * <p>The "this player is riding extreme luck" marker is entity data, so it
 * survives a server restart and it is carried over by {@link #init()}'s respawn
 * copy: dying while the effect is up used to drop the pending bad luck, which
 * made death the cheapest way to escape it.
 *
 * <p>The per-tick read below consults an in-memory mirror of that marker
 * instead of the component: 26.2 {@code CustomData} exposes no read-only view,
 * so every entity-data read copies the whole tag, and this handler runs for
 * every player every tick. The mirror is rehydrated once per login and kept in
 * step on every transition, so the persisted marker remains what survives a
 * restart (a restart while the bad-luck debt is pending still pays it).
 */
public final class ExtremeLuckHandler {
	private static final String MARKER = "vanillaplus_extreme_luck";
	private static final int EXTREME_AMPLIFIER = 4;

	private static final Set<UUID> MARKED = ConcurrentHashMap.newKeySet();

	private ExtremeLuckHandler() {
	}

	public static void init() {
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			// One entity-data read per login instead of one tag copy per tick.
			if (EntityDataHelper.getBoolean(handler.getPlayer(), MARKER, false)) {
				MARKED.add(handler.getPlayer().getUUID());
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			// The player entity is null when a connection is dropped before the
			// player is set up (login-phase kick, handshake failure).
			if (handler.player != null) {
				MARKED.remove(handler.player.getUUID());
			}
		});
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
			// The set covers the normal path; the old player's data is still read
			// so a marker written by any other path can never be lost on respawn.
			boolean marked = MARKED.remove(oldPlayer.getUUID())
					|| EntityDataHelper.getBoolean(oldPlayer, MARKER, false);
			if (marked) {
				EntityDataHelper.putBoolean(newPlayer, MARKER, true);
				MARKED.add(newPlayer.getUUID());
			}
		});
	}

	public static void tick(ServerPlayer player) {
		boolean marked = MARKED.contains(player.getUUID());
		boolean extreme = isExtremeLuck(player);
		if (marked == extreme) {
			return;
		}

		if (extreme) {
			MARKED.add(player.getUUID());
		} else {
			MARKED.remove(player.getUUID());
		}
		EntityDataHelper.putBoolean(player, MARKER, extreme);
		if (!extreme) {
			player.addEffect(new MobEffectInstance(MobEffects.UNLUCK,
					VanillaPlusConfig.badLuckDurationTicks, 0, false, true));
		}
	}

	private static boolean isExtremeLuck(ServerPlayer player) {
		MobEffectInstance luck = player.getEffect(MobEffects.LUCK);
		return luck != null && luck.getAmplifier() >= EXTREME_AMPLIFIER;
	}
}
