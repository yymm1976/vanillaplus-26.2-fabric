package com.vanillaplus.effect;

/**
 * The shared 25-point damage budget vanilla runs in
 * {@code LivingEntity#getDamageAfterMagicAbsorb}
 * ({@code i = (amp+1)*5; j = 25-i; damage *= j/25}), expressed in resistance
 * grades: every grade shifts incoming damage by 20%, and Resistance and
 * 抗性降低 cancel each other grade for grade (user ruling 2026-08-31).
 *
 * <p>Grades, not amplifiers: grade = amplifier + 1 for an effect that is
 * present, 0 when absent. The net grade is what vanilla's amplifier slot ends
 * up answering: {@code netGrade = resistanceGrade − vulnerabilityGrade}, so
 * vanilla's own formula reproduces every row of the ruling:
 * R4 alone → ×0.2, R4+V4 → ×1.0, V4 alone → ×1.8, R4+V3 → ×0.8 (net 1).
 * (An earlier comment put ×0.4 on R4+V3 — ×0.4 is net 3, i.e. R4+V1 or R3.)
 */
public final class ResistanceBudget {
	private ResistanceBudget() {
	}

	/** Vulnerability caps at grade IV, mirroring the highest vanilla resistance grade. */
	public static final int MAX_GRADE = 4;

	/**
	 * The net grade both effects produce together. Pure function: asserted
	 * directly by the self-test without a live entity.
	 */
	public static int netGrade(int resistanceGrade, int vulnerabilityGrade) {
		return resistanceGrade - vulnerabilityGrade;
	}

	/**
	 * The amplifier vanilla's {@code (amp+1)*5} step must read to answer the net
	 * grade. A net grade of 0 means "no resistance effect is in play at all",
	 * which vanilla answers with amplifier 0 before the multiplier is even
	 * applied, so 0 maps back to amplifier −1 only through the synthetic
	 * instance in {@code LivingEntityMixin} and never reaches the formula.
	 */
	public static int amplifierFor(int netGrade) {
		return netGrade - 1;
	}

	/**
	 * The amplifier the {@code getEffect(RESISTANCE)} redirect must hand to
	 * vanilla when 抗性降低 is present at any grade (P1-新1, round-12 audit).
	 * Extracted as a pure function so the self-test can assert the mixin's
	 * wiring decision without a live entity: whenever a vulnerability rides
	 * along, the answer is the net-grade amplifier — never the untouched
	 * vanilla instance, which would ignore the peel when resistance still wins
	 * (netGrade > 0). {@code vulnerabilityGrade < 0} encodes "no vulnerability"
	 * and passes the vanilla answer through.
	 */
	public static int resolvedAmplifier(int resistanceGrade, int vulnerabilityGrade) {
		if (vulnerabilityGrade < 0) {
			return amplifierFor(resistanceGrade);
		}
		return amplifierFor(netGrade(resistanceGrade,
				Math.min(vulnerabilityGrade, MAX_GRADE)));
	}

	/** The incoming-damage multiplier a net grade produces; documented, not applied. */
	public static double multiplierFor(int netGrade) {
		return (25.0 - 5.0 * netGrade) / 25.0;
	}
}
