package com.vanillaplus.cauldron;

import com.vanillaplus.mixin.CauldronInteractionDispatcherAccessor;
import com.vanillaplus.tag.ModItemTags;
import com.vanillaplus.unlock.UnlockKey;
import com.vanillaplus.unlock.UnlockManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.core.cauldron.CauldronInteractions;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.enchantment.Repairable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Cauldron physical processing: wash / melt / anneal (blueprint section 7.3).
 *
 * <p>Registered into the vanilla water-cauldron dispatcher with an accessor, so
 * the fire source under the cauldron selects the reaction and no global
 * block-use interception is needed. The whole reaction set is gated behind the
 * cauldron archaeology unlock (blueprint section 4.1). Every reaction reports
 * whether it actually changed something: a failed precondition returns
 * {@link InteractionResult#PASS}, so neither the water layer nor the
 * experience is consumed on a no-op.
 */
public final class CauldronHandler {
	private CauldronHandler() {
	}

	private static final int WASH_XP_LEVELS = 1;
	private static final int ANNEAL_XP_LEVELS = 1;
	private static final int ANNEAL_DURABILITY = 50;
	private static final int MELT_MATERIAL_COUNT = 1;

	private static final CauldronInteraction PROCESS = CauldronHandler::process;

	public static void init() {
		((CauldronInteractionDispatcherAccessor) CauldronInteractions.WATER)
				.invokePut(ModItemTags.EQUIPMENT, PROCESS);
	}

	private static InteractionResult process(BlockState state, Level world, BlockPos pos, Player player,
			InteractionHand hand, ItemStack stack) {
		if (world.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
			return InteractionResult.PASS;
		}

		BlockState below = world.getBlockState(pos.below());
		boolean heated = below.is(Blocks.SOUL_FIRE) || below.is(Blocks.SOUL_CAMPFIRE)
				|| below.is(Blocks.FIRE) || below.is(Blocks.CAMPFIRE);

		// The EQUIPMENT registration shadows vanilla's dye-wash entry in the
		// dispatcher (first matching tag wins), so an unheated cauldron must
		// reproduce it here or leather armour could never be washed again.
		if (!heated && stack.has(DataComponents.DYED_COLOR)) {
			stack.remove(DataComponents.DYED_COLOR);
			serverPlayer.awardStat(Stats.CLEAN_ARMOR);
			LayeredCauldronBlock.lowerFillLevel(state, world, pos);
			return InteractionResult.SUCCESS;
		}

		if (!UnlockManager.hasUnlock(serverPlayer, UnlockKey.CAULDRON_ARCHEOLOGY)) {
			return InteractionResult.PASS;
		}

		InteractionResult result;
		if (below.is(Blocks.SOUL_FIRE) || below.is(Blocks.SOUL_CAMPFIRE)) {
			result = wash(serverPlayer, stack);
		} else if (below.is(Blocks.FIRE)) {
			result = melt(serverPlayer, stack);
		} else if (below.is(Blocks.CAMPFIRE)) {
			result = anneal(serverPlayer, stack);
		} else {
			return InteractionResult.PASS;
		}

		if (result == InteractionResult.PASS) {
			return result;
		}

		LayeredCauldronBlock.lowerFillLevel(state, world, pos);
		return result;
	}

	/**
	 * Soul fire: strip every enchantment. Curses stay because vanilla treats
	 * them as inseparable from the item, same rule as the grindstone.
	 */
	private static InteractionResult wash(ServerPlayer player, ItemStack stack) {
		ItemEnchantments before = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
		ItemEnchantments after = stripNonCurses(before);
		if (after.size() == before.size()) {
			return InteractionResult.PASS;
		}
		if (player.experienceLevel < WASH_XP_LEVELS) {
			return InteractionResult.PASS;
		}

		player.giveExperienceLevels(-WASH_XP_LEVELS);
		stack.set(DataComponents.ENCHANTMENTS, after);
		return InteractionResult.SUCCESS;
	}

	private static ItemEnchantments stripNonCurses(ItemEnchantments enchantments) {
		ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(enchantments);
		mutable.removeIf(holder -> !holder.is(EnchantmentTags.CURSE));
		return mutable.toImmutable();
	}

	/**
	 * Regular fire: destroy the equipment, refund one experience level per
	 * enchantment level and one unit of its own repair material.
	 */
	private static InteractionResult melt(ServerPlayer player, ItemStack stack) {
		ItemEnchantments enchantments = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
		int experience = 0;
		for (var entry : enchantments.entrySet()) {
			experience += entry.getIntValue();
		}

		ItemStack refund = refundMaterial(stack);
		// Nothing to refund means the melt is a pure destruction: refuse with
		// PASS so the item, the water level and the client's hand animation all
		// stay untouched (P1-1, round-12 audit).
		if (experience <= 0 && refund.isEmpty()) {
			return InteractionResult.PASS;
		}

		stack.shrink(1);
		if (experience > 0) {
			player.giveExperienceLevels(experience);
		}
		if (!refund.isEmpty()) {
			if (!player.getInventory().add(refund)) {
				player.drop(refund, false);
			}
		}
		return InteractionResult.SUCCESS;
	}

	private static ItemStack refundMaterial(ItemStack stack) {
		Repairable repairable = stack.get(DataComponents.REPAIRABLE);
		if (repairable == null) {
			return ItemStack.EMPTY;
		}
		for (Holder<Item> holder : repairable.items()) {
			return new ItemStack(holder.value(), MELT_MATERIAL_COUNT);
		}
		return ItemStack.EMPTY;
	}

	/**
	 * Campfire: spend one experience level to pull the equipment back from the
	 * edge. Broken equipment is not annealed — only reforging lifts the broken
	 * state (blueprint sections 5.1 and 5.2 of the task book).
	 */
	private static InteractionResult anneal(ServerPlayer player, ItemStack stack) {
		if (!stack.isDamageableItem()) {
			return InteractionResult.PASS;
		}
		int damage = stack.getDamageValue();
		if (damage == 0 || stack.isBroken()) {
			return InteractionResult.PASS;
		}
		if (player.experienceLevel < ANNEAL_XP_LEVELS) {
			return InteractionResult.PASS;
		}

		player.giveExperienceLevels(-ANNEAL_XP_LEVELS);
		stack.setDamageValue(Math.max(0, damage - ANNEAL_DURABILITY));
		return InteractionResult.SUCCESS;
	}
}
