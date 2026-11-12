package com.vanillaplus.util;

import net.minecraft.world.entity.player.Player;

/**
 * Plain holder for the player captured by {@code MenuClickMixin} at the head
 * of {@code AbstractContainerMenu#doClick}. The mixin itself cannot carry the
 * field (merging extra state into a target class is forbidden), so consumers
 * read the clicker from here.
 *
 * <p>Threading: {@code doClick} runs on the server thread and on the client's
 * own main thread for its local menus; one value per thread is exactly the
 * desired isolation, and the always-clearing head/return pair means a read
 * outside any click observes null.
 */
public final class MenuClickCapture {
	private MenuClickCapture() {
	}

	public static final ThreadLocal<Player> CLICKER = new ThreadLocal<>();

	public static void set(Player player) {
		CLICKER.set(player);
	}

	public static Player get() {
		return CLICKER.get();
	}

	public static void clear() {
		CLICKER.remove();
	}
}
