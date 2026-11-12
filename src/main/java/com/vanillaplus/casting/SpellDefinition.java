package com.vanillaplus.casting;


import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Definition of an enchanted-book direct-cast spell.
 *
 * <p>Values come from blueprint section 3.2; {@code group} is the v0.12
 * casting permission the spell belongs to (design 3.1). A save migrated from
 * the pre-v0.12 categories may instead hold the individual spell, which the
 * cast manager also accepts.
 *
 * <p>{@code precondition} guards the environmental rules the blueprint writes
 * into individual spells (channeling needs thunder, sweeping needs a free hand,
 * respiration needs breath to refill). Blueprint 3.2 also demands that a
 * rejected cast costs nothing at all, so the caller has to test it before
 * experience, arrows and the shared cooldown are spent.
 */
public record SpellDefinition(
		String group,
		int xpCost,
		int cooldownTicks,
		int arrowCost,
		Predicate<SpellContext> precondition,
		Consumer<SpellContext> effect) {

	public SpellDefinition(String group, int xpCost, int cooldownTicks, Consumer<SpellContext> effect) {
		this(group, xpCost, cooldownTicks, 0, ctx -> true, effect);
	}

	public SpellDefinition(
			String group, int xpCost, int cooldownTicks, int arrowCost, Consumer<SpellContext> effect) {
		this(group, xpCost, cooldownTicks, arrowCost, ctx -> true, effect);
	}

	public SpellDefinition(
			String group, int xpCost, int cooldownTicks,
			Predicate<SpellContext> precondition, Consumer<SpellContext> effect) {
		this(group, xpCost, cooldownTicks, 0, precondition, effect);
	}

	public SpellDefinition {
		effect = effect == null ? ctx -> {
		} : effect;
		precondition = precondition == null ? ctx -> true : precondition;
	}
}
