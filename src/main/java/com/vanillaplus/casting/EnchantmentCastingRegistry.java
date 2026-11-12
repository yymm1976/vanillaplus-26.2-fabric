package com.vanillaplus.casting;

import com.vanillaplus.knowledge.KnowledgeIds;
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
 *
 * <p>The group each spell belongs to is the v0.12 table of design 3.1, which
 * deliberately differs from the pre-v0.12 categories: 击退 and 横扫之刃 moved
 * into 基础, 火矢/多重射击/穿透 into 基础, 水下呼吸 into 元素 and 激流/风爆 into the
 * new 位移 group. Old saves keep the individual spells they could cast through
 * {@code KnowledgeMigration}.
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
			Map.entry(vanilla("fire_aspect"), new SpellDefinition(KnowledgeIds.PERM_CAST_ELEMENTAL, 3, 100, SpellEffects::igniteArea)),
			Map.entry(vanilla("flame"), new SpellDefinition(KnowledgeIds.PERM_CAST_BASIC, 2, 60, 1, SpellEffects::shootFireArrow)),
			Map.entry(vanilla("frost_walker"), new SpellDefinition(KnowledgeIds.PERM_CAST_ELEMENTAL, 8, 300, SpellEffects::freezeWater)),
			Map.entry(vanilla("channeling"), new SpellDefinition(KnowledgeIds.PERM_CAST_ELEMENTAL, 5, 200,
					ctx -> ctx.level().isThundering(), SpellEffects::summonLightning)),

			Map.entry(vanilla("riptide"), new SpellDefinition(KnowledgeIds.PERM_CAST_MOTION, 12, 300, SpellEffects::dash)),
			Map.entry(vanilla("wind_burst"), new SpellDefinition(KnowledgeIds.PERM_CAST_MOTION, 4, 100, SpellEffects::launch)),
			Map.entry(vanilla("knockback"), new SpellDefinition(KnowledgeIds.PERM_CAST_BASIC, 2, 60, SpellEffects::knockback)),
			Map.entry(vanilla("sweeping_edge"), new SpellDefinition(KnowledgeIds.PERM_CAST_BASIC, 2, 60,
					SpellEffects::hasFreeHand, SpellEffects::sweep)),

			Map.entry(vanilla("looting"), new SpellDefinition(KnowledgeIds.PERM_CAST_SOUL, 20, 1200, SpellEffects::disarm)),
			Map.entry(vanilla("multishot"), new SpellDefinition(KnowledgeIds.PERM_CAST_BASIC, 3, 100, 3, SpellEffects::shootMultishot)),
			Map.entry(vanilla("piercing"), new SpellDefinition(KnowledgeIds.PERM_CAST_BASIC, 4, 100, 1, SpellEffects::shootPiercingArrow)),
			Map.entry(vanilla("respiration"), new SpellDefinition(KnowledgeIds.PERM_CAST_ELEMENTAL, 2, 600,
					ctx -> ctx.player().isUnderWater() && ctx.player().getAirSupply() < ctx.player().getMaxAirSupply(), SpellEffects::fillAir)),

			Map.entry(vanilla("smite"), new SpellDefinition(KnowledgeIds.PERM_CAST_SOUL, 5, 200, ctx -> SpellEffects.smite(ctx, true))),
			Map.entry(vanilla("bane_of_arthropods"), new SpellDefinition(KnowledgeIds.PERM_CAST_SOUL, 4, 200, ctx -> SpellEffects.smite(ctx, false))),
			Map.entry(vanilla("thorns"), new SpellDefinition(KnowledgeIds.PERM_CAST_SOUL, 6, 400, SpellEffects::thorns))
	);

	public static Optional<SpellDefinition> get(Identifier enchantmentId) {
		return Optional.ofNullable(SPELLS.get(enchantmentId));
	}

	/** Enchantment ids a book can carry to be castable. */
	public static Set<Identifier> ids() {
		return SPELLS.keySet();
	}
}
