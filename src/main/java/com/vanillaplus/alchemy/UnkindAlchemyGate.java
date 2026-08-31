package com.vanillaplus.alchemy;

import com.vanillaplus.unlock.UnlockKey;
import com.vanillaplus.unlock.UnlockManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Unkind alchemy gate (blueprint section 4.2): an Ominous Bottle may only
 * enter a brewing stand once the 【击退劫掠】 advancement is complete.
 *
 * <p>The decision is taken where the server enforces it, so every insertion
 * path is covered: the menu slot for players and {@code canPlaceItem} for
 * hoppers. A menu on the client has no block entity behind its slots, so the
 * client cannot evaluate the advancement and predicts "allowed"; the server
 * then bounces a rejected bottle back into the player's inventory.
 */
public final class UnkindAlchemyGate {
	private UnkindAlchemyGate() {
	}

	/** How far from the stand an unlocked player still counts as the alchemist. */
	private static final double REACH = 16.0;

	public static boolean allowsOminousBottle(Level level, BlockPos pos) {
		if (level == null || level.isClientSide()) {
			return true;
		}

		Player player = level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, REACH, false);
		return player instanceof ServerPlayer serverPlayer
				&& UnlockManager.hasUnlock(serverPlayer, UnlockKey.FORBIDDEN);
	}
}
