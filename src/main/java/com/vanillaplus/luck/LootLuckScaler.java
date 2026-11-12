package com.vanillaplus.luck;

import com.vanillaplus.tag.ModItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;

/**
 * Scales the item stacks produced by one loot roll.
 *
 * <p>Overload doubling applies to every stack; the luck multiplier only to the
 * {@code vanillaplus:luck_basic_loot} whitelist. Stacks are re-split at the
 * item's max stack size so downstream consumers never see an over-sized stack,
 * and a neutral or non-finite factor passes the stack through untouched rather
 * than dropping it.
 *
 * <p>Bad luck can put the factor below 1 (user ruling: every bad-luck source
 * stacked bottoms out at half). Shrinking keeps {@code count * factor} items:
 * the deterministic floor always applies, and the fractional remainder is kept
 * with that probability so small rolls are hurt fairly instead of always
 * losing the rounding.
 *
 * <p>Wrapping is never nested: {@code LootTableMixin} refuses to wrap a second
 * scaler, so a nested loot table cannot compound the factor.
 */
public final class LootLuckScaler implements Consumer<ItemStack> {
	private final Consumer<ItemStack> delegate;
	private final double luckMultiplier;
	private final double overloadFactor;
	/** {@code null} in deterministic tests: the fractional keep falls back to floor. */
	private final RandomSource random;

	public LootLuckScaler(Consumer<ItemStack> delegate, double luckMultiplier, double overloadFactor,
			RandomSource random) {
		this.delegate = delegate;
		this.luckMultiplier = luckMultiplier;
		this.overloadFactor = overloadFactor;
		this.random = random;
	}

	@Override
	public void accept(ItemStack stack) {
		double factor = stack.is(ModItemTags.LUCK_BASIC_LOOT) ? luckMultiplier * overloadFactor : overloadFactor;
		if (!Double.isFinite(factor)) {
			delegate.accept(stack);
			return;
		}
		if (factor < 1.0) {
			acceptWeakened(stack, factor);
			return;
		}
		if (factor == 1.0) {
			delegate.accept(stack);
			return;
		}

		// Hard output ceiling (P2-6, round-12 audit): the multiplier is config,
		// and max=100 stacked with overload 2 would expand one 64-stack into
		// 12800 items at the global loot choke point. The ceiling lives in the
		// config SPEC (luckMaxOutputFactor, default 8x); anything above is a
		// misconfiguration.
		factor = Math.min(factor, com.vanillaplus.config.VanillaPlusConfig.luckMaxOutputFactor);

		double expected = stack.getCount() * factor;
		long remaining = (long) Math.floor(expected);
		if (random != null && random.nextDouble() < expected - remaining) remaining++;
		int maxStack = Math.max(1, stack.getMaxStackSize());
		while (remaining > 0L) {
			int amount = (int) Math.min(remaining, maxStack);
			delegate.accept(stack.copyWithCount(amount));
			remaining -= amount;
		}
	}

	private void acceptWeakened(ItemStack stack, double factor) {
		double scaled = stack.getCount() * factor;
		int kept = (int) scaled;
		double remainder = scaled - kept;
		if (random != null && remainder > 0.0 && random.nextDouble() < remainder) {
			kept++;
		}
		if (kept == 0) {
			return;
		}
		if (kept >= stack.getCount()) {
			delegate.accept(stack);
			return;
		}
		delegate.accept(stack.copyWithCount(kept));
	}
}
