package com.vanillaplus.world;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.List;

/**
 * The goat horn ritual chooser (design 5): 潜行使用必须有实际可操作的选择界面.
 * Selecting an entry asks {@link GoatHornHandler} to run that ritual again from
 * scratch; nothing is consumed before it actually succeeds, and a ritual whose
 * conditions have lapsed simply does nothing.
 *
 * <p>A confirmed structure reset does not run immediately any more: it asks
 * for the chunks its structure covers, keeps this menu open while they load
 * (see {@link StructureRitualLoading}), and only runs the vanilla reset once
 * everything the reset touches is loaded. Closing the window cancels and
 * releases the request; nothing is ever consumed by a wait.
 */
public class RitualMenu extends AbstractContainerMenu {
	/** Data slot 0: idle. The client shows the plain row list. */
	private static final int STATE_IDLE = 0;
	/** Data slot 0: a confirmed reset is loading its structure. */
	private static final int STATE_PREPARING = 1;

	private final List<Integer> rituals;
	private final List<String> targets;
	private final List<String> targetKeys;
	private final ResourceKey<Level> dimension;
	private final net.minecraft.world.InteractionHand hand;
	private final ItemStack horn;
	private final Player owner;
	private final int[] state = new int[] { STATE_IDLE };

	/** Set while a confirmed structure reset waits for its chunks to load. */
	private StructureRitualLoading.Request pending;
	private BoundingBox pendingBounds;
	private int pendingRitual = -1;
	private String pendingTargetKey;
	private long lastUpdateTick = Long.MIN_VALUE;

	public RitualMenu(int containerId, Inventory inventory, RitualData data) {
		this(containerId, inventory, data, net.minecraft.world.InteractionHand.MAIN_HAND, List.of());
	}

	public RitualMenu(int containerId, Inventory inventory, RitualData data,
			net.minecraft.world.InteractionHand hand, List<String> targetKeys) {
		super(com.vanillaplus.fletching.ModMenus.RITUAL, containerId);
		this.rituals = data.rituals() == null ? List.of() : List.copyOf(data.rituals());
		this.targets = data.targets();
		this.targetKeys = List.copyOf(targetKeys);
		this.dimension = inventory.player.level().dimension();
		this.hand = hand;
		this.horn = inventory.player.getItemInHand(hand).copy();
		this.owner = inventory.player;
		// One synced slot: the client may show that the reset is preparing,
		// never why anything would be refused.
		this.addDataSlots(new ContainerData() {
			@Override
			public int get(int index) {
				return state[index];
			}

			@Override
			public void set(int index, int value) {
				state[index] = value;
			}

			@Override
			public int getCount() {
				return state.length;
			}
		});
	}

	public List<Integer> rituals() {
		return rituals;
	}
	public List<String> targets() { return targets; }

	/** {@code 0} while the chooser is usable, {@code 1} while a reset loads. */
	public int prepareState() {
		return state[0];
	}

	/**
	 * The server player's own tick broadcasts this menu every tick, so this is
	 * where a pending load advances. Other callers (opening a book, repeated
	 * clicks) must not speed the request up, hence the game-time guard.
	 */
	@Override
	public void broadcastChanges() {
		super.broadcastChanges();
		if (pending == null || !(owner instanceof ServerPlayer serverPlayer)) {
			return;
		}
		long tick = serverPlayer.level().getGameTime();
		if (tick == lastUpdateTick) {
			return;
		}
		lastUpdateTick = tick;
		tickPending(serverPlayer);
	}

	@Override
	public boolean clickMenuButton(Player player, int index) {
		if (!(player instanceof ServerPlayer serverPlayer) || !stillValid(player)
				|| index < 0 || index >= rituals.size() || index >= targetKeys.size()) {
			return false;
		}
		if (pending != null) {
			// A confirmed reset is already preparing; repeated clicks change nothing.
			return true;
		}
		int ritual = rituals.get(index);
		var target = GoatHornHandler.target(serverPlayer, ritual);
		if (target == null || !target.key().equals(targetKeys.get(index))) return false;
		if (ritual == RitualData.TEMPLE) {
			// The monument ritual keeps its original confirm behaviour.
			serverPlayer.closeContainer();
			return GoatHornHandler.performRitual(serverPlayer, ritual, hand);
		}
		return startPending(serverPlayer, ritual, targetKeys.get(index));
	}

	private boolean startPending(ServerPlayer player, int ritual, String targetKey) {
		BoundingBox box = GoatHornHandler.prepareReset(player, ritual, hand, targetKey);
		if (box == null || !(player.level() instanceof ServerLevel level)) {
			return false;
		}
		this.pending = StructureRitualLoading.start(level, box);
		this.pendingBounds = box;
		this.pendingRitual = ritual;
		this.pendingTargetKey = targetKey;
		this.lastUpdateTick = Long.MIN_VALUE;
		this.state[0] = STATE_PREPARING;
		return true;
	}

	private void tickPending(ServerPlayer player) {
		StructureRitualLoading.Request request = pending;
		if (request == null) {
			return;
		}
		try {
			// Cheap sanity check every tick so walking away from the structure
			// stops the loading instead of finishing it for nothing; the exact
			// target is re-resolved once everything is loaded.
			if (!stillValid(player) || !GoatHornHandler.stillByTargetStructure(player, pendingBounds)
					|| !request.advance()) {
				endPending();
				return;
			}
			if (!request.ready()) {
				return;
			}
			// Everything the reset touches is loaded; the target must still be
			// the one the player chose back when the window was open. Every
			// other condition is re-read by performRitual itself.
			var target = GoatHornHandler.target(player, pendingRitual);
			if (target == null || !target.key().equals(pendingTargetKey)) {
				endPending();
				return;
			}
		} catch (RuntimeException | Error failure) {
			// Never keep tickets alive behind a broken tick.
			endPending();
			throw failure;
		}
		executePending(player);
	}

	private void executePending(ServerPlayer player) {
		boolean success = false;
		try {
			// The loading tickets stay held until the reset itself has run:
			// releasing first could drop the chunks it is about to touch.
			success = GoatHornHandler.performRitual(player, pendingRitual, hand);
		} finally {
			endPending();
		}
		if (success) {
			player.closeContainer();
		}
	}

	/** Releases the request and returns the window to its normal state. */
	private void endPending() {
		StructureRitualLoading.Request request = pending;
		pending = null;
		pendingBounds = null;
		pendingRitual = -1;
		pendingTargetKey = null;
		state[0] = STATE_IDLE;
		if (request != null) {
			request.release();
		}
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		// Closing the window (or disconnecting) cancels the wait and drops its tickets.
		endPending();
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean stillValid(Player player) {
		// The rituals re-validate everything they need; a window must never be
		// the authority for spending a horn or resetting a structure.
		return player.isAlive() && !player.isSpectator() && player.level().dimension().equals(dimension)
				&& ItemStack.isSameItemSameComponents(horn, player.getItemInHand(hand));
	}
}
