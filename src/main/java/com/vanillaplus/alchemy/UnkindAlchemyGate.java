package com.vanillaplus.alchemy;

import com.vanillaplus.unlock.UnlockKey;
import com.vanillaplus.unlock.UnlockManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Unkind alchemy gate (blueprint section 4.2): an Ominous Bottle may only
 * enter a brewing stand once the 【击退劫掠】 advancement is complete.
 *
 * <p>The decision is taken where the server enforces it, so every insertion
 * path is covered. The menu slot answers for the player who is actually
 * clicking: vanilla gives {@code mayPlace} no player argument, but every
 * placement runs inside {@code AbstractContainerMenu#doClick}, where
 * {@link com.vanillaplus.mixin.MenuClickMixin} captures the clicker into
 * {@link com.vanillaplus.util.MenuClickCapture}
 * (P1-2, round-12 audit — the old nearest-player heuristic authorised by
 * whoever stood closest). The automated hopper path has no player context and
 * is refused by design: unlocking the stand is a personal advancement, and
 * automation may not launder items past it.
 *
 * <p>The two entry points are deliberately separate (P2-新1, round-13
 * audit): the capture is a ThreadLocal that can outlive its click when
 * {@code doClick} throws between the capture and the clear (the server
 * swallows the packet exception and keeps the thread). If the hopper path
 * consulted the same capture, a stale clicker could authorise an automated
 * insertion. Refusing automation without ever reading the capture makes the
 * leak harmless even when it happens.
 */
public final class UnkindAlchemyGate {
	private UnkindAlchemyGate() {
	}

	/** Menu slot path: the captured clicker must personally hold the unlock. */
	public static boolean allowsOminousBottleFromClick(Level level) {
		if (level == null || level.isClientSide()) {
			return true;
		}

		// Null here means a non-click insertion reached the slot callback —
		// refused, same as automation.
		Player player = com.vanillaplus.util.MenuClickCapture.get();
		return player instanceof ServerPlayer serverPlayer
				&& UnlockManager.hasUnlock(serverPlayer, UnlockKey.FORBIDDEN);
	}

	/**
	 * Automation path (hoppers, pipes): always refused on the server. Never
	 * reads the clicker capture, so a ThreadLocal leaked by a crashed click
	 * cannot launder a bottle past the advancement.
	 */
	public static boolean allowsOminousBottleFromAutomation(Level level) {
		return level == null || level.isClientSide();
	}
}
