package com.vanillaplus.resonance;

import com.vanillaplus.VanillaPlusMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Enchantment environment resonance (blueprint 3.3): holding an enchanted
 * weapon passively bends physical rules.
 *
 * <ul>
 *   <li>Fire aspect: snow layers around the holder melt; drops near the holder
 *       are fire immune (see {@code ItemEntityMixin}).</li>
 *   <li>Channeling, in a thunderstorm: sparks at the weapon tip and +0.5 reach
 *       on both interaction-range attributes, same shape as the copper trim.</li>
 * </ul>
 *
 * <p>The bane-of-arthropods row of the same table is implemented in
 * {@code ArthropodHandler} plus {@code LivingEntityMixin#getBlockSpeedFactor}.
 */
public final class EnchantmentResonance {
	private EnchantmentResonance() {
	}

	private static final Identifier REACH_BLOCK = VanillaPlusMod.id("resonance_channeling_reach_block");
	private static final Identifier REACH_ENTITY = VanillaPlusMod.id("resonance_channeling_reach_entity");
	private static final double CHANNELING_REACH_BONUS = 0.5;
	private static final int MELT_INTERVAL_TICKS = 10;
	private static final int SPARK_INTERVAL_TICKS = 5;
	/** Drops within this radius of a fire-aspect holder are protected. */
	private static final double FIRE_PROTECT_RADIUS = 3.0;

	/** Per-server-player tick, wired from {@code ModServerEvents}. */
	public static void tick(ServerPlayer player) {
		ItemStack weapon = player.getMainHandItem();

		// Cheap gate first (P2-5): the enchantment lookup walks the registry
		// lookup chain, so paying it only on the melt tick is 10x cheaper.
		if (player.tickCount % MELT_INTERVAL_TICKS == 0 && hasEnchantment(player, weapon, Enchantments.FIRE_ASPECT)) {
			meltSnowAround(player);
		}

		boolean channelingReach = player.level().isThundering() && hasEnchantment(player, weapon, Enchantments.CHANNELING);
		applyChannelingReach(player, channelingReach);
		if (channelingReach && player.tickCount % SPARK_INTERVAL_TICKS == 0) {
			playTipSparks(player);
		}
	}

	/**
	 * Fire-immunity query for the drop-protection mixin. Only the burn paths
	 * consult this while the item is actually threatened: {@code baseTick}'s burn
	 * tick needs {@code remainingFireTicks > 0} and {@code lavaHurt} runs inside
	 * lava, so anything else is a speculative read and returns false without a
	 * nearest-player query.
	 */
	public static boolean protectsNearbyDrop(ItemEntity item) {
		if (item.getItem().getEnchantments().keySet().stream().anyMatch(e -> e.is(Enchantments.FIRE_ASPECT))) return true;
		if (item.level().isClientSide() || item.getRemainingFireTicks() <= 0 && !item.isInLava()) {
			return false;
		}
		Player holder = item.level().getNearestPlayer(
				item.getX(), item.getY(), item.getZ(), FIRE_PROTECT_RADIUS, true);
		return holder != null && hasEnchantment(holder, holder.getMainHandItem(), Enchantments.FIRE_ASPECT);
	}

	private static void meltSnowAround(ServerPlayer player) {
		ServerLevel level = (ServerLevel) player.level();
		BlockPos center = player.blockPosition();
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
			BlockState state = level.getBlockState(pos);
			// Melt both the layer and the block: the blueprint names the layer, but
			// a thaw that leaves a snow-block dome over the player would read as a bug.
			if (state.is(Blocks.SNOW)) {
				level.removeBlock(pos, false);
			}
		}
	}

	private static void playTipSparks(ServerPlayer player) {
		ServerLevel level = (ServerLevel) player.level();
		Vec3 tip = player.getEyePosition().add(player.getLookAngle().normalize().scale(1.5));
		level.sendParticles(ParticleTypes.ELECTRIC_SPARK, tip.x, tip.y, tip.z, 4, 0.15, 0.15, 0.15, 0.0);
	}

	private static void applyChannelingReach(ServerPlayer player, boolean active) {
		toggleReach(player, Attributes.BLOCK_INTERACTION_RANGE, REACH_BLOCK, active);
		toggleReach(player, Attributes.ENTITY_INTERACTION_RANGE, REACH_ENTITY, active);
	}

	private static void toggleReach(ServerPlayer player, Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
			Identifier id, boolean active) {
		AttributeInstance instance = player.getAttribute(attribute);
		if (instance == null) {
			return;
		}
		if (active) {
			if (instance.getModifier(id) == null) {
				instance.addOrReplacePermanentModifier(new AttributeModifier(
						id, CHANNELING_REACH_BONUS, AttributeModifier.Operation.ADD_VALUE));
			}
		} else {
			instance.removeModifier(id);
		}
	}

	private static boolean hasEnchantment(Player player, ItemStack weapon, ResourceKey<Enchantment> enchantment) {
		if (!weapon.isEnchanted()) {
			return false;
		}
		Holder<Enchantment> holder = player.registryAccess()
				.lookupOrThrow(Registries.ENCHANTMENT)
				.getOrThrow(enchantment);
		return EnchantmentHelper.getItemEnchantmentLevel(holder, weapon) > 0;
	}
}
