package com.vanillaplus.combat;

import com.vanillaplus.mixin.ParryStanceAccessor;
import net.minecraft.world.entity.Entity;

/**
 * The synced marker of a parry attempt (round-15: the stance must ANIMATE on
 * every client, not just reduce damage on the server).
 *
 * <p>Transport is a vanilla synced entity-data slot declared by
 * {@code AvatarMixin}; the server stamps the attempt time and raised hand into it and the
 * value ships to every tracking client automatically. Clients never read the
 * timestamp as absolute — they watch the value CHANGE and start a fixed-length
 * pose locally, which is immune to latency drift. The slot is per-entity, so
 * death/respawn naturally resets it to 0.
 */
public final class ParryStance {
	/**
	 * Length of the parry pose on the client, in game ticks. Covers the whole
	 * parry window (success + fail) so the animation matches the mechanics.
	 */
	public static final int POSE_TICKS = 12;

	private ParryStance() {
	}

	/** Stamps a new attempt onto the synced slot (server side only). */
	public static void mark(Entity player, long gameTime) {
		mark(player, gameTime, net.minecraft.world.InteractionHand.MAIN_HAND);
	}
	public static void mark(Entity player, long gameTime, net.minecraft.world.InteractionHand hand) {
		if (player.level().isClientSide()) {
			return;
		}
		int stamp = ((int) gameTime << 1) | (hand == net.minecraft.world.InteractionHand.OFF_HAND ? 1 : 0);
		if (stamp == 0) stamp = 2;
		player.getEntityData().set(ParryStanceAccessor.vanillaplus$parryStance(), stamp);
	}

	/** Reads the synced stamp; clients poll it to detect new attempts. */
	public static int peek(Entity player) {
		return player.getEntityData().get(ParryStanceAccessor.vanillaplus$parryStance());
	}
}
