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
 * R4 alone → ×0.2, R4+V4 → ×1.0, V4 alone → ×1.8, R4+V3 → ×0.4.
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

	/** The incoming-damage multiplier a net grade produces; documented, not applied. */
	public static double multiplierFor(int netGrade) {
		return (25.0 - 5.0 * netGrade) / 25.0;
	}
}
