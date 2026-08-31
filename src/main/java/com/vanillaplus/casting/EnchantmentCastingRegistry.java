package com.vanillaplus.casting;

import com.vanillaplus.unlock.UnlockKey;
import net.minecraft.resources.Identifier;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Registry of enchantments that can be direct-cast from an enchanted book.
 *
 * <p>Values are taken from blueprint section 3.2; effects live in
 * {@link SpellEffects}. Where the blueprint restricts a spell to a situation
 * (thunder, a free hand, breath left to refill) the restriction is a
 * precondition, so the cast is refused before anything is spent.
 */
public final class EnchantmentCastingRegistry {
	private EnchantmentCastingRegistry() {
	}

	private static Identifier vanilla(String path) {
		return Identifier.fromNamespaceAndPath("minecraft", path);
	}

	/**
	 * Keyed by the full enchantment id on purpose: matching by path alone let any
	 * datapack or mod enchantment that happens to be called "thorns" or
	 * "knockback" cast these spells.
	 */
	private static final Map<Identifier, SpellDefinition> SPELLS = Map.ofEntries(
			Map.entry(vanilla("fire_aspect"), new SpellDefinition(UnlockKey.ELEMENTAL, 3, 100, SpellEffects::igniteArea)),
			Map.entry(vanilla("flame"), new SpellDefinition(UnlockKey.ELEMENTAL, 2, 60, 1, SpellEffects::shootFireArrow)),
			Map.entry(vanilla("frost_walker"), new SpellDefinition(UnlockKey.ELEMENTAL, 8, 300, SpellEffects::freezeWater)),
			Map.entry(vanilla("channeling"), new SpellDefinition(UnlockKey.ELEMENTAL, 5, 200,
					ctx -> ctx.level().isThundering(), SpellEffects::summonLightning)),

			Map.entry(vanilla("riptide"), new SpellDefinition(UnlockKey.TACTICAL, 12, 300, SpellEffects::dash)),
			Map.entry(vanilla("wind_burst"), new SpellDefinition(UnlockKey.TACTICAL, 4, 100, SpellEffects::launch)),
			Map.entry(vanilla("knockback"), new SpellDefinition(UnlockKey.TACTICAL, 2, 60, SpellEffects::knockback)),
			Map.entry(vanilla("sweeping_edge"), new SpellDefinition(UnlockKey.TACTICAL, 2, 60,
					SpellEffects::hasFreeHand, SpellEffects::sweep)),

			Map.entry(vanilla("looting"), new SpellDefinition(UnlockKey.FORBIDDEN, 20, 1200, SpellEffects::disarm)),
			Map.entry(vanilla("multishot"), new SpellDefinition(UnlockKey.RANGED, 3, 100, 3, SpellEffects::shootMultishot)),
			Map.entry(vanilla("piercing"), new SpellDefinition(UnlockKey.RANGED, 4, 100, 1, SpellEffects::shootPiercingArrow)),
			Map.entry(vanilla("respiration"), new SpellDefinition(UnlockKey.RANGED, 2, 600,
					ctx -> ctx.player().getAirSupply() < ctx.player().getMaxAirSupply(), SpellEffects::fillAir)),

			Map.entry(vanilla("smite"), new SpellDefinition(UnlockKey.FORBIDDEN, 5, 200, ctx -> SpellEffects.smite(ctx, true))),
			Map.entry(vanilla("bane_of_arthropods"), new SpellDefinition(UnlockKey.FORBIDDEN, 4, 200, ctx -> SpellEffects.smite(ctx, false))),
			Map.entry(vanilla("thorns"), new SpellDefinition(UnlockKey.FORBIDDEN, 6, 400, SpellEffects::thorns))
	);

	public static Optional<SpellDefinition> get(Identifier enchantmentId) {
		return Optional.ofNullable(SPELLS.get(enchantmentId));
	}

	/** Enchantment ids a book can carry to be castable. */
	public static Set<Identifier> ids() {
		return SPELLS.keySet();
	}
}
