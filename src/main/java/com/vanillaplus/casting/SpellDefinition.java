package com.vanillaplus.casting;

import com.vanillaplus.unlock.UnlockKey;

import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Definition of an enchanted-book direct-cast spell.
 *
 * <p>Values come from blueprint section 3.2; the unlock category comes from the
 * global hidden unlock system.
 *
 * <p>{@code precondition} guards the environmental rules the blueprint writes
 * into individual spells (channeling needs thunder, sweeping needs a free hand,
 * respiration needs breath to refill). Blueprint 3.2 also demands that a
 * rejected cast costs nothing at all, so the caller has to test it before
 * experience, arrows and the shared cooldown are spent.
 */
public record SpellDefinition(
		UnlockKey unlock,
		int xpCost,
		int cooldownTicks,
		int arrowCost,
		Predicate<SpellContext> precondition,
		Consumer<SpellContext> effect) {

	public SpellDefinition(UnlockKey unlock, int xpCost, int cooldownTicks, Consumer<SpellContext> effect) {
		this(unlock, xpCost, cooldownTicks, 0, ctx -> true, effect);
	}

	public SpellDefinition(
			UnlockKey unlock, int xpCost, int cooldownTicks, int arrowCost, Consumer<SpellContext> effect) {
		this(unlock, xpCost, cooldownTicks, arrowCost, ctx -> true, effect);
	}

	public SpellDefinition(
			UnlockKey unlock, int xpCost, int cooldownTicks,
			Predicate<SpellContext> precondition, Consumer<SpellContext> effect) {
		this(unlock, xpCost, cooldownTicks, 0, precondition, effect);
	}

	public SpellDefinition {
		effect = effect == null ? ctx -> {
		} : effect;
		precondition = precondition == null ? ctx -> true : precondition;
	}
}
