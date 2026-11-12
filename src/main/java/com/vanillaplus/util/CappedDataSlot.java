package com.vanillaplus.util;

import net.minecraft.world.inventory.DataSlot;

/**
 * A {@link DataSlot} that delegates to another slot but clamps every written
 * value to a maximum.
 *
 * <p>Clamping at the slot itself — rather than trimming after
 * {@code AnvilMenu.createResult} returns — is load-bearing: vanilla's
 * createResult checks {@code cost >= 40} mid-method and clears the result slot
 * on "Too expensive" (26.2 bytecode, three {@code bipush 40} sites), so an
 * after-the-fact cap would show a cheap price on a missing item. The sync list
 * holds this wrapper too (it is registered via {@code addDataSlot}), so
 * {@code checkAndClearUpdateFlag}, client display, {@code mayPickup} and
 * {@code onTake} all read the same clamped value.
 */
public final class CappedDataSlot extends DataSlot {
	/** Blueprint 5.2: anvil XP cost never exceeds 5 levels. */
	public static final int ANVIL_COST_CAP = 5;

	private final DataSlot delegate;
	private final int cap;

	public CappedDataSlot(DataSlot delegate, int cap) {
		this.delegate = delegate;
		this.cap = cap;
	}

	@Override
	public int get() {
		return delegate.get();
	}

	@Override
	public void set(int value) {
		delegate.set(Math.min(value, cap));
	}
}
