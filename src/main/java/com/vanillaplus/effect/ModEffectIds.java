package com.vanillaplus.effect;

import com.vanillaplus.VanillaPlusMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffect;

/**
 * IDs for new VanillaPlus status effects.
 *
 * <p>Vanilla effects such as Luck, Bad Luck and Infested are reused directly;
 * only effects that do not exist in vanilla are listed here.
 */
public final class ModEffectIds {
	private ModEffectIds() {
	}

	public static final ResourceKey<MobEffect> FRENZY = create("frenzy");
	public static final ResourceKey<MobEffect> LAVA_BLOOD = create("lava_blood");
	public static final ResourceKey<MobEffect> VOID_CLOAK = create("void_cloak");
	public static final ResourceKey<MobEffect> GRAVITY_SHIFT = create("gravity_shift");
	public static final ResourceKey<MobEffect> DEEP_FROST = create("deep_frost");
	public static final ResourceKey<MobEffect> THORNS_AURA = create("thorns_aura");
	public static final ResourceKey<MobEffect> VULNERABILITY = create("vulnerability");

	private static ResourceKey<MobEffect> create(String name) {
		return ResourceKey.create(Registries.MOB_EFFECT, VanillaPlusMod.id(name));
	}
}
