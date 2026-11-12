package com.vanillaplus.config;

import com.vanillaplus.VanillaPlusMod;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Central, file-overridable configuration for VanillaPlus.
 *
 * <p>All gameplay numbers that are not fixed by the design blueprint are kept
 * here instead of being scattered through code. A {@code config/vanillaplus.json}
 * file can override the defaults at startup.
 *
 * <p>{@link #SPEC} is the single source of truth for name, range and default.
 * The fields only ever hold values that passed validation, and a file is applied
 * either as a whole or not at all.
 */
public final class VanillaPlusConfig {
	private VanillaPlusConfig() {
	}

	/**
	 * key -> {minimum, default, maximum}.
	 *
	 * <p>The bounds are not taste: a zero parry window or a zero luck divisor
	 * turns a feature into a no-op or into NaN, and a NaN loot multiplier makes
	 * whole loot stacks disappear.
	 */
	private static final Map<String, double[]> SPEC = Map.ofEntries(
			Map.entry("settlementRadius", new double[] {8, 32, 96}),
			Map.entry("settlementMinWorkers", new double[] {3, 5, 100}),
			Map.entry("settlementMonopolyRatio", new double[] {0.5, 0.8, 1}),
			Map.entry("settlementHasteTicks", new double[] {200, 6000, 24000}),
			Map.entry("artisanRadius", new double[] {2, 8, 32}),
			Map.entry("chainLightningDamage", new double[] {1, 4, 20}),
			Map.entry("chainLightningRange", new double[] {2, 8, 16}),
			Map.entry("chainLightningStaggerTicks", new double[] {1, 20, 100}),
			Map.entry("relicGuardianHealth", new double[] {80, 240, 1000}),
			Map.entry("relicLaserDamage", new double[] {4, 16, 50}),
			Map.entry("relicGridDamage", new double[] {1, 4, 20}),
			Map.entry("relicSpongeDrop", new double[] {16, 64, 256}),
			Map.entry("liquidXpPerBottle", new double[] {3, 7, 50}),
			Map.entry("liquidXpCapacity", new double[] {64, 448, 8192}),
			Map.entry("curseBaseChance", new double[] {0, 0.05, 1}),
			Map.entry("curseCrisisSlope", new double[] {0, 0.002, 0.02}),
			Map.entry("curseLuckSlope", new double[] {0, 0.05, 0.5}),
			Map.entry("curseMaxChance", new double[] {0, 0.8, 1}),

			Map.entry("luckK", new double[] {0.1, 1.5, 1000.0}),
			Map.entry("luckMaxMultiplier", new double[] {1.0, 2.0, 100.0}),
			// User ruling 2026-08-30: bad luck weakens the treasure multiplier,
			// and every bad-luck source stacked bottoms out at one half.
			Map.entry("luckBadLuckFloor", new double[] {0.0, 0.5, 1.0}),
			// Hard output ceiling for one loot stack regardless of configured
			// luck (P2-6, round-12 audit): a misconfigured max=100 stacked with
			// overload 2 would otherwise expand one 64-stack into 12800 items.
			Map.entry("luckMaxOutputFactor", new double[] {1.0, 8.0, 64.0}),

			Map.entry("trimReachPerPiece", new double[] {0.0, 0.5, 10.0}),
			Map.entry("trimAttackSpeedPerPiece", new double[] {0.0, 0.10, 10.0}),
			Map.entry("trimKnockbackResistancePerPiece", new double[] {0.0, 0.25, 1.0}),
			Map.entry("trimLuckPerPiece", new double[] {0.0, 0.5, 10.0}),

			Map.entry("swordParryWindowTicks", new double[] {1.0, 4.0, 100.0}),
			Map.entry("swordParryFailWindowTicks", new double[] {1.0, 10.0, 100.0}),
			Map.entry("swordParrySuccessReduction", new double[] {0.0, 0.75, 1.0}),
			Map.entry("swordParryFailReduction", new double[] {0.0, 0.30, 1.0}),
			Map.entry("swordParryAttackCooldownTicks", new double[] {0.0, 10.0, 1000.0}),

			Map.entry("shieldDurabilityIntervalTicks", new double[] {1.0, 10.0, 1000.0}),
			Map.entry("shieldSlowAmount", new double[] {-1.0, -0.5, 0.0}),

			Map.entry("badLuckDurationTicks", new double[] {0.0, 6000.0, 72000.0}),

			Map.entry("crisisInfestedChance", new double[] {0.0, 0.7, 1.0}),
			Map.entry("crisisZombieKill", new double[] {0.0, 0.1, 1000.0}),
			Map.entry("crisisLeaderKill", new double[] {0.0, 1.0, 1000.0}),
			Map.entry("crisisBossKill", new double[] {0.0, 10.0, 1000.0}),
			Map.entry("crisisNetherEntry", new double[] {0.0, 2.0, 1000.0}),
			Map.entry("crisisEndEntry", new double[] {0.0, 5.0, 1000.0}),
			Map.entry("crisisRaid", new double[] {0.0, 5.0, 1000.0}),
			Map.entry("crisisTrial", new double[] {0.0, 3.0, 1000.0}),
			Map.entry("crisisStructureReset", new double[] {0.0, 1.0, 1000.0}),
			Map.entry("crisisDragonRespawn", new double[] {0.0, 10.0, 1000.0}),
			Map.entry("crisisEndermanHealthFraction", new double[] {0.0, 0.3, 1.0}),
			Map.entry("crisisEndermanProvokeChance", new double[] {0.0, 0.1, 1.0}),

			Map.entry("grindstoneArchaeologyLevels", new double[] {1.0, 10.0, 1000.0}),

			Map.entry("thornsDurationTicks", new double[] {1.0, 100.0, 72000.0}),
			Map.entry("thornsReflectFraction", new double[] {0.0, 1.0, 1.0}),

			// Wither crisis (blueprint v0.10): the blue-skull chance and its
			// bonus damage both ride the crisis curve; the charge is the
			// anti-cheese displacement that breaks the 3x3 tunnel meta.
			Map.entry("witherBlueSkullBaseChance", new double[] {0.0, 0.05, 1.0}),
			Map.entry("witherBlueSkullCrisisPerPoint", new double[] {0.0, 0.005, 0.01}),
			Map.entry("witherBlueSkullMaxChance", new double[] {0.0, 0.60, 1.0}),
			Map.entry("witherBlueSkullExtraDamagePer20", new double[] {0.0, 1.0, 10.0}),
			// Hard ceiling of the crisis bonus on one blue-skull hit (P2-新1,
			// round-12 audit): an unbounded crisis x per-20 product one-shots
			// full netherite in a long world. 8.0 means a hit can at most
			// double vanilla's own 8.0.
			Map.entry("witherBlueSkullMaxBonusDamage", new double[] {0.0, 8.0, 20.0}),
			Map.entry("witherBlueSkullVulnerabilitySeconds", new double[] {0.0, 5.0, 15.0}),

			Map.entry("witherChargeIntervalSeconds", new double[] {4.0, 10.0, 30.0}),
			Map.entry("witherChargeCrisisPerPoint", new double[] {0.0, 0.005, 0.02}),
			Map.entry("witherChargeSpeed", new double[] {0.3, 1.05, 2.0}),
			Map.entry("witherChargeDurationTicks", new double[] {10.0, 26.0, 60.0}),
			Map.entry("witherChargeImpactDamage", new double[] {0.0, 6.0, 15.0}),
			Map.entry("witherChargeMinDistance", new double[] {2.0, 4.0, 16.0}),
			Map.entry("witherChargeMaxDistance", new double[] {16.0, 28.0, 48.0}));

	// Settlement and ocean expansion (blueprint v0.11).
	public static double settlementRadius;
	public static double settlementMinWorkers;
	public static double settlementMonopolyRatio;
	public static double settlementHasteTicks;
	public static double artisanRadius;
	public static double chainLightningDamage;
	public static double chainLightningRange;
	public static double chainLightningStaggerTicks;
	public static double relicGuardianHealth;
	public static double relicLaserDamage;
	public static double relicGridDamage;
	public static double relicSpongeDrop;
	public static double liquidXpPerBottle;
	public static double liquidXpCapacity;
	public static double curseBaseChance;
	public static double curseCrisisSlope;
	public static double curseLuckSlope;
	public static double curseMaxChance;

	// Lucky system (blueprint section 2.2)
	public static float luckK;
	public static float luckMaxMultiplier;
	public static double luckBadLuckFloor;
	public static double luckMaxOutputFactor;

	// Functional trims (blueprint section 2.1)
	public static double trimReachPerPiece;
	public static double trimAttackSpeedPerPiece;
	public static double trimKnockbackResistancePerPiece;
	public static double trimLuckPerPiece;

	// Sword parry (blueprint section 3.1)
	public static int swordParryWindowTicks;
	public static int swordParryFailWindowTicks;
	public static float swordParrySuccessReduction;
	public static float swordParryFailReduction;
	public static int swordParryAttackCooldownTicks;

	// Shield (blueprint section 3.1)
	public static int shieldDurabilityIntervalTicks;
	public static double shieldSlowAmount;

	// Extreme luck (blueprint section 7.1)
	public static int badLuckDurationTicks;

	// Crisis events (blueprint section 6.1)
	public static double crisisInfestedChance;
	public static double crisisZombieKill;
	public static double crisisLeaderKill;
	public static double crisisBossKill;
	public static double crisisNetherEntry;
	public static double crisisEndEntry;
	public static double crisisRaid;
	public static double crisisTrial;
	public static double crisisStructureReset;
	public static double crisisDragonRespawn;
	// Enderman 落井下石 (blueprint 6.1): below this health fraction a player looks
	// vulnerable, and each nearby idle enderman rolls the chance once per second.
	public static double crisisEndermanHealthFraction;
	public static double crisisEndermanProvokeChance;

	// Grindstone archaeology (blueprint section 5.3)
	public static int grindstoneArchaeologyLevels;

	// Thorns aura (blueprint section 3.2)
	public static int thornsDurationTicks;
	public static double thornsReflectFraction;

	// Wither crisis (blueprint v0.10 supplement)
	public static double witherBlueSkullBaseChance;
	public static double witherBlueSkullCrisisPerPoint;
	public static double witherBlueSkullMaxChance;
	public static double witherBlueSkullExtraDamagePer20;
	public static double witherBlueSkullMaxBonusDamage;
	public static double witherBlueSkullVulnerabilitySeconds;

	public static double witherChargeIntervalSeconds;
	public static double witherChargeCrisisPerPoint;
	public static double witherChargeSpeed;
	public static int witherChargeDurationTicks;
	public static double witherChargeImpactDamage;
	public static double witherChargeMinDistance;
	public static double witherChargeMaxDistance;

	static {
		// SPEC holds the defaults, so the fields are valid even before load().
		apply(resolve(new JsonObject(), new ArrayList<>()), new ArrayList<>());
	}

	public static void load() {
		Path path = FabricLoader.getInstance().getConfigDir().resolve("vanillaplus.json");
		if (!Files.exists(path)) {
			saveDefaults(path);
			return;
		}

		JsonObject root;
		try (Reader reader = Files.newBufferedReader(path)) {
			root = JsonParser.parseReader(reader).getAsJsonObject();
		} catch (Exception e) {
			VanillaPlusMod.LOGGER.warn("Could not read vanillaplus.json, keeping the current values", e);
			return;
		}

		List<String> notes = new ArrayList<>();
		Map<String, Double> values = resolve(root, notes);
		warnAboutUnknownKeys(root, notes);
		apply(values, notes);
		if (!notes.isEmpty()) {
			VanillaPlusMod.LOGGER.warn("vanillaplus.json was applied with corrections: {}", String.join("; ", notes));
		}
	}

	private static Map<String, Double> resolve(JsonObject root, List<String> notes) {
		Map<String, Double> values = new HashMap<>();
		for (Map.Entry<String, double[]> entry : SPEC.entrySet()) {
			String key = entry.getKey();
			double[] spec = entry.getValue();
			double value = spec[1];

			JsonElement element = root.get(key);
			if (element != null) {
				if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
					notes.add(key + " is not a number, using " + spec[1]);
				} else {
					double parsed = element.getAsDouble();
					if (!Double.isFinite(parsed)) {
						notes.add(key + " is not finite, using " + spec[1]);
					} else if (parsed < spec[0] || parsed > spec[2]) {
						value = Math.min(spec[2], Math.max(spec[0], parsed));
						notes.add(key + "=" + parsed + " clamped to " + value);
					} else {
						value = parsed;
					}
				}
			}
			values.put(key, value);
		}
		return values;
	}

	private static void warnAboutUnknownKeys(JsonObject root, List<String> notes) {
		for (String key : root.keySet()) {
			if (!SPEC.containsKey(key)) {
				notes.add("unknown key " + key + " is ignored");
			}
		}
	}

	private static void apply(Map<String, Double> values, List<String> notes) {
		settlementRadius = values.get("settlementRadius");
		settlementMinWorkers = values.get("settlementMinWorkers");
		settlementMonopolyRatio = values.get("settlementMonopolyRatio");
		settlementHasteTicks = values.get("settlementHasteTicks");
		artisanRadius = values.get("artisanRadius");
		chainLightningDamage = values.get("chainLightningDamage");
		chainLightningRange = values.get("chainLightningRange");
		chainLightningStaggerTicks = values.get("chainLightningStaggerTicks");
		relicGuardianHealth = values.get("relicGuardianHealth");
		relicLaserDamage = values.get("relicLaserDamage");
		relicGridDamage = values.get("relicGridDamage");
		relicSpongeDrop = values.get("relicSpongeDrop");
		liquidXpPerBottle = values.get("liquidXpPerBottle");
		liquidXpCapacity = values.get("liquidXpCapacity");
		curseBaseChance = values.get("curseBaseChance");
		curseCrisisSlope = values.get("curseCrisisSlope");
		curseLuckSlope = values.get("curseLuckSlope");
		curseMaxChance = values.get("curseMaxChance");

		luckK = floatOf(values, "luckK");
		luckMaxMultiplier = floatOf(values, "luckMaxMultiplier");
		luckBadLuckFloor = values.get("luckBadLuckFloor");
		luckMaxOutputFactor = values.get("luckMaxOutputFactor");

		trimReachPerPiece = values.get("trimReachPerPiece");
		trimAttackSpeedPerPiece = values.get("trimAttackSpeedPerPiece");
		trimKnockbackResistancePerPiece = values.get("trimKnockbackResistancePerPiece");
		trimLuckPerPiece = values.get("trimLuckPerPiece");

		swordParryWindowTicks = intOf(values, "swordParryWindowTicks", notes);
		swordParryFailWindowTicks = intOf(values, "swordParryFailWindowTicks", notes);
		swordParrySuccessReduction = floatOf(values, "swordParrySuccessReduction");
		swordParryFailReduction = floatOf(values, "swordParryFailReduction");
		swordParryAttackCooldownTicks = intOf(values, "swordParryAttackCooldownTicks", notes);

		shieldDurabilityIntervalTicks = intOf(values, "shieldDurabilityIntervalTicks", notes);
		shieldSlowAmount = values.get("shieldSlowAmount");

		badLuckDurationTicks = intOf(values, "badLuckDurationTicks", notes);

		crisisInfestedChance = values.get("crisisInfestedChance");
		crisisZombieKill = values.get("crisisZombieKill");
		crisisLeaderKill = values.get("crisisLeaderKill");
		crisisBossKill = values.get("crisisBossKill");
		crisisNetherEntry = values.get("crisisNetherEntry");
		crisisEndEntry = values.get("crisisEndEntry");
		crisisRaid = values.get("crisisRaid");
		crisisTrial = values.get("crisisTrial");
		crisisStructureReset = values.get("crisisStructureReset");
		crisisDragonRespawn = values.get("crisisDragonRespawn");
		crisisEndermanHealthFraction = values.get("crisisEndermanHealthFraction");
		crisisEndermanProvokeChance = values.get("crisisEndermanProvokeChance");

		grindstoneArchaeologyLevels = intOf(values, "grindstoneArchaeologyLevels", notes);

		thornsDurationTicks = intOf(values, "thornsDurationTicks", notes);
		thornsReflectFraction = values.get("thornsReflectFraction");

		witherBlueSkullBaseChance = values.get("witherBlueSkullBaseChance");
		witherBlueSkullCrisisPerPoint = values.get("witherBlueSkullCrisisPerPoint");
		witherBlueSkullMaxChance = values.get("witherBlueSkullMaxChance");
		witherBlueSkullExtraDamagePer20 = values.get("witherBlueSkullExtraDamagePer20");
		witherBlueSkullMaxBonusDamage = values.get("witherBlueSkullMaxBonusDamage");
		witherBlueSkullVulnerabilitySeconds = values.get("witherBlueSkullVulnerabilitySeconds");

		witherChargeIntervalSeconds = values.get("witherChargeIntervalSeconds");
		witherChargeCrisisPerPoint = values.get("witherChargeCrisisPerPoint");
		witherChargeSpeed = values.get("witherChargeSpeed");
		witherChargeDurationTicks = intOf(values, "witherChargeDurationTicks", notes);
		witherChargeImpactDamage = values.get("witherChargeImpactDamage");
		witherChargeMinDistance = values.get("witherChargeMinDistance");
		witherChargeMaxDistance = values.get("witherChargeMaxDistance");
	}

	private static float floatOf(Map<String, Double> values, String key) {
		return values.get(key).floatValue();
	}

	/**
	 * Whole numbers only: a fractional tick count rounds up rather than silently
	 * turning a 0.5 tick parry window into "never parry".
	 */
	private static int intOf(Map<String, Double> values, String key, List<String> notes) {
		double value = values.get(key);
		int rounded = (int) Math.round(value);
		if (rounded != value) {
			notes.add(key + "=" + value + " rounded to " + rounded);
		}
		return rounded;
	}

	private static void saveDefaults(Path path) {
		try {
			Files.createDirectories(path.getParent());
			JsonObject root = new JsonObject();
			for (Map.Entry<String, double[]> entry : SPEC.entrySet()) {
				root.addProperty(entry.getKey(), entry.getValue()[1]);
			}
			Files.writeString(path, root.toString());
		} catch (Exception e) {
			VanillaPlusMod.LOGGER.warn("Could not save default vanillaplus.json", e);
		}
	}
}
