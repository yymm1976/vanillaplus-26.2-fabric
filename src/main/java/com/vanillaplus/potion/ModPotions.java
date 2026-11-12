package com.vanillaplus.potion;

import com.vanillaplus.effect.ModEffectIds;
import com.vanillaplus.effect.ModEffects;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.alchemy.Potion;

/**
 * Custom potions for unkind alchemy and extreme luck.
 *
 * <p>Blueprint section 7.1. Durations/amplitudes not fixed by the blueprint
 * use reasonable defaults and are reported in the status document.
 */
public final class ModPotions {
	private ModPotions() {
	}

	public static final ResourceKey<Potion> FRENZY = ModPotionIds.create("frenzy");
	public static final ResourceKey<Potion> LAVA_BLOOD = ModPotionIds.create("lava_blood");
	public static final ResourceKey<Potion> VOID_CLOAK = ModPotionIds.create("void_cloak");
	public static final ResourceKey<Potion> GRAVITY_SHIFT = ModPotionIds.create("gravity_shift");
	public static final ResourceKey<Potion> EXTREME_LUCK = ModPotionIds.create("extreme_luck");
	// 碎裂药水 (Potion of Sundering): the turtle-master mirror, blueprint v0.10.
	public static final ResourceKey<Potion> SUNDERING = ModPotionIds.create("sundering");
	public static final ResourceKey<Potion> LONG_SUNDERING = ModPotionIds.create("long_sundering");
	public static final ResourceKey<Potion> STRONG_SUNDERING = ModPotionIds.create("strong_sundering");

	public static void registerAll() {
		register(FRENZY, new Potion("frenzy",
				new MobEffectInstance(ModEffects.holder(ModEffectIds.FRENZY), 3600, 0, false, true)));
		register(LAVA_BLOOD, new Potion("lava_blood",
				new MobEffectInstance(ModEffects.holder(ModEffectIds.LAVA_BLOOD), 3600, 0, false, true)));
		register(VOID_CLOAK, new Potion("void_cloak",
				new MobEffectInstance(ModEffects.holder(ModEffectIds.VOID_CLOAK), 3600, 0, false, true)));
		register(GRAVITY_SHIFT, new Potion("gravity_shift",
				new MobEffectInstance(ModEffects.holder(ModEffectIds.GRAVITY_SHIFT), 3600, 0, false, true)));
		register(EXTREME_LUCK, new Potion("extreme_luck",
				new MobEffectInstance(MobEffects.LUCK, 200, 4, false, true)));
		// The turtle mirror keeps vanilla's 20s base / 40s extended window.
		// Amplifier 2/3 = grades III/IV of 抗性降低 (each grade shifts incoming
		// damage by 20%, see ResistanceBudget); Speed II is the fixed
		// "mobility for survival" price, as the turtle's Slowness never scales.
		register(SUNDERING, new Potion("sundering",
				new MobEffectInstance(ModEffects.holder(ModEffectIds.VULNERABILITY), 400, 2, false, true),
				new MobEffectInstance(MobEffects.SPEED, 400, 1, false, true)));
		register(LONG_SUNDERING, new Potion("long_sundering",
				new MobEffectInstance(ModEffects.holder(ModEffectIds.VULNERABILITY), 800, 2, false, true),
				new MobEffectInstance(MobEffects.SPEED, 800, 1, false, true)));
		register(STRONG_SUNDERING, new Potion("strong_sundering",
				new MobEffectInstance(ModEffects.holder(ModEffectIds.VULNERABILITY), 400, 3, false, true),
				new MobEffectInstance(MobEffects.SPEED, 400, 1, false, true)));
	}

	private static Potion register(ResourceKey<Potion> key, Potion potion) {
		return Registry.register(BuiltInRegistries.POTION, key, potion);
	}
}
