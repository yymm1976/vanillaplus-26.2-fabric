package com.vanillaplus.combat;

import com.vanillaplus.config.VanillaPlusConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Lightweight sword parry window state.
 *
 * <p>Only records the window ticks and the sword snapshot that was used when
 * the parry began. All damage modification happens in LivingEntityMixin#hurtServer
 * via CombatManager.
 *
 * <p>Every query also pins the state to the exact player entity that opened it:
 * a respawned or re-logged player is a different entity whose {@code tickCount}
 * starts over, so an absolute tick window owned by the old instance must never
 * apply to the new one.
 */
public final class ParryState {
	private final int ownerId;
	private final int startTick;
	private final int successUntil;
	private final int failUntil;
	private final ItemStack swordSnapshot;
	private final ItemStack raisedSword;
	private final net.minecraft.world.InteractionHand hand;

	public ParryState(ServerPlayer player, ItemStack swordSnapshot) {
		this.ownerId = player.getId();
		this.startTick = player.tickCount;
		this.successUntil = startTick + VanillaPlusConfig.swordParryWindowTicks;
		this.failUntil = startTick + VanillaPlusConfig.swordParryFailWindowTicks;
		this.swordSnapshot = swordSnapshot.copy();
		this.raisedSword = swordSnapshot;
		this.hand = player.getMainHandItem() == swordSnapshot
				? net.minecraft.world.InteractionHand.MAIN_HAND : net.minecraft.world.InteractionHand.OFF_HAND;
	}

	public boolean belongsTo(ServerPlayer player) {
		return player.getId() == ownerId;
	}
	public boolean isWithin(ServerPlayer player, int ticks) {
		return belongsTo(player) && player.tickCount >= startTick && player.tickCount - startTick < ticks;
	}

	public boolean isActive(ServerPlayer player) {
		return belongsTo(player) && player.tickCount >= startTick && player.tickCount < successUntil;
	}

	public boolean isBlocking(ServerPlayer player) {
		return belongsTo(player) && player.tickCount <= failUntil;
	}

	public boolean isDone(ServerPlayer player) {
		return !belongsTo(player) || player.tickCount > failUntil;
	}

	/**
	 * Raising the sword is one discrete action, so the window cannot be re-opened
	 * while a previous attempt is still running. Without this, holding a sword and
	 * spamming right-click refreshes the 4 tick success window forever.
	 */
	public boolean canReopen(ServerPlayer player) {
		return !belongsTo(player) || player.tickCount > failUntil;
	}

	public ItemStack swordSnapshot() {
		return swordSnapshot;
	}

	public boolean holdsRaisedSword(ServerPlayer player) {
		return player.getItemInHand(hand) == raisedSword && !raisedSword.isBroken();
	}

	public net.minecraft.world.InteractionHand hand() { return hand; }
}
