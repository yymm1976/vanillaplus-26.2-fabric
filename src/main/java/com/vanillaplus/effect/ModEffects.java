package com.vanillaplus.effect;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffect;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * MobEffect registration helper for VanillaPlus.
 *
 * <p>Actual effect instances are created in the systems that need them
 * (mainly unkind alchemy and deep frost), then registered here.
 */
public final class ModEffects {
	private ModEffects() {
	}

	public static void registerAll() {
		register(ModEffectIds.FRENZY, new FrenzyEffect());
		register(ModEffectIds.LAVA_BLOOD, new LavaBloodEffect());
		register(ModEffectIds.VOID_CLOAK, new VoidCloakEffect());
		register(ModEffectIds.GRAVITY_SHIFT, new GravityShiftEffect());
		register(ModEffectIds.DEEP_FROST, new DeepFrostEffect());
		register(ModEffectIds.THORNS_AURA, new ThornsAuraEffect());
		register(ModEffectIds.VULNERABILITY, new VulnerabilityEffect());
	}

	public static MobEffect register(ResourceKey<MobEffect> key, MobEffect effect) {
		return Registry.register(BuiltInRegistries.MOB_EFFECT, key, effect);
	}

	/**
	 * Resolved holders are cached: the per-tick paths (frenzy shield checks, void
	 * cloak sweeps) would otherwise pay two registry lookups per call. The cache
	 * is read from server tick loops and mixin hooks that can fire on any
	 * thread, so it must be thread safe (P0-2, round-12 audit).
	 */
	private static final Map<ResourceKey<MobEffect>, Holder<MobEffect>> HOLDER_CACHE = new ConcurrentHashMap<>();

	public static Holder<MobEffect> holder(ResourceKey<MobEffect> key) {
		return HOLDER_CACHE.computeIfAbsent(key,
				k -> BuiltInRegistries.MOB_EFFECT.wrapAsHolder(BuiltInRegistries.MOB_EFFECT.getValueOrThrow(k)));
	}
}
