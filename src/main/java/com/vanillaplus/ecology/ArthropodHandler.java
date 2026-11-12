package com.vanillaplus.ecology;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.AABB;

/**
 * Arthropod ecology (blueprint 6.2).
 *
 * <p>A Bane of Arthropods hit suppresses the target's Infested state and clears
 * the webs around it; the same weapon walks through cobwebs without slowing
 * down and destroys the web it touches on the same tick.
 */
public final class ArthropodHandler {
	private ArthropodHandler() {
	}

	public static void onHit(Player attacker, LivingEntity target) {
		if (attacker.level().isClientSide() || !hasBaneOfArthropods(attacker)) {
			return;
		}

		if (target.hasEffect(MobEffects.INFESTED)) {
			InfestedHelper.clearInfested(target);
		}
		target.removeEffect(MobEffects.WEAVING);
		InfestedHelper.breakNearbyWebs(target);
	}

	/**
	 * Blueprint 6.2, sweep web-breaking: a sword sweep with Bane of Arthropods
	 * also clears every cobweb inside the sweep's own damage reach, on the same
	 * tick. Called from the tail of vanilla's {@code Player#doSweepAttack}.
	 */
	public static void onSweepHit(Player attacker, AABB targetBox) {
		if (attacker.level().isClientSide() || !hasBaneOfArthropods(attacker)) {
			return;
		}
		InfestedHelper.breakWebsInBox(attacker.level(), sweepWebBox(targetBox), attacker);
	}

	/**
	 * The region whose webs a sweep clears: exactly the AABB vanilla's
	 * {@code Player#doSweepAttack} uses to pick its additional victims
	 * (target box inflated 1, 0.25, 1 — verified against 26.2 bytecode), so the
	 * broken webs and the swept entities always share one reach.
	 */
	public static AABB sweepWebBox(AABB targetBox) {
		return targetBox.inflate(1.0, 0.25, 1.0);
	}

	/**
	 * Whether this entity moves at full speed through cobwebs. Evaluated on both
	 * sides because the client predicts movement and would rubber-band otherwise.
	 */
	public static boolean walksThroughWebs(LivingEntity entity) {
		return entity instanceof Player player && hasBaneOfArthropods(player);
	}

	private static boolean hasBaneOfArthropods(Player attacker) {
		ItemStack weapon = attacker.getMainHandItem();
		if (!weapon.isEnchanted()) {
			return false;
		}
		Holder<Enchantment> bane = attacker.registryAccess()
				.lookupOrThrow(Registries.ENCHANTMENT)
				.getOrThrow(Enchantments.BANE_OF_ARTHROPODS);
		return EnchantmentHelper.getItemEnchantmentLevel(bane, weapon) > 0;
	}
}
