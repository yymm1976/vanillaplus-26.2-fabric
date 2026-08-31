package com.vanillaplus.casting;

import com.vanillaplus.VanillaPlusMod;
import com.vanillaplus.fx.CastingEffects;
import com.vanillaplus.unlock.UnlockManager;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;

import java.util.Optional;

/**
 * Handles right-click direct casting from enchanted books.
 *
 * <p>All enchanted books share one cooldown on {@link Items#ENCHANTED_BOOK},
 * which also provides the vanilla shield-style cooldown readout on the item.
 */
public final class EnchantmentCastManager {
	private EnchantmentCastManager() {
	}

	public static void init() {
		UseItemCallback.EVENT.register((Player player, Level world, InteractionHand hand) -> {
			if (world.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
				return InteractionResult.PASS;
			}

			ItemStack stack = player.getItemInHand(hand);
			InteractionHand castHand = hand;
			if (!stack.is(Items.ENCHANTED_BOOK)) {
				InteractionHand other = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
				ItemStack otherStack = player.getItemInHand(other);
				if (otherStack.is(Items.ENCHANTED_BOOK)) {
					stack = otherStack;
					castHand = other;
				}
			}
			if (!stack.is(Items.ENCHANTED_BOOK)) {
				return InteractionResult.PASS;
			}

			if (tryCast(serverPlayer, stack, castHand)) {
				// A cast triggered by a book in the other hand must not swallow
				// the use of the hand that was actually clicked (bow draw, food,
				// potions). Blueprint section 3.2 wants both to happen.
				return castHand == hand ? InteractionResult.SUCCESS : InteractionResult.PASS;
			}
			return InteractionResult.PASS;
		});
	}

	private static boolean tryCast(ServerPlayer player, ItemStack book, InteractionHand hand) {
		if (player.getCooldowns().isOnCooldown(book)) {
			return false;
		}

		ItemEnchantments enchantments = book.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
		if (enchantments.isEmpty()) {
			return false;
		}

		SpellDefinition spell = null;
		Identifier spellId = null;
		for (var entry : enchantments.entrySet()) {
			Optional<Identifier> id = entry.getKey().unwrapKey().map(key -> key.identifier());
			Optional<SpellDefinition> definition = id.flatMap(EnchantmentCastingRegistry::get);
			if (definition.isEmpty() || !UnlockManager.hasUnlock(player, definition.get().unlock())) {
				continue;
			}
			spell = definition.get();
			spellId = id.get();
			break;
		}
		if (spell == null) {
			return false;
		}

		SpellContext context = new SpellContext(
				player,
				(net.minecraft.server.level.ServerLevel) player.level(),
				book,
				hand
		);
		// Blueprint 3.2: a cast that cannot happen must cost nothing at all.
		if (!spell.precondition().test(context)) {
			return false;
		}

		// Blueprint ruling 13 and the Infinity passive: an infinity book in the
		// inventory waives the arrow cost, and arrow-spell casts are XP-free as
		// well ("对这些附魔书释放的箭矢效果，同时免 XP 消耗") — the double
		// waiver is the ruling's stated intent, not a bug.
		boolean hasInfinity = hasInfinityBook(player);
		int xpCost = hasInfinity && spell.arrowCost() > 0 ? 0 : spell.xpCost();
		if (player.experienceLevel < xpCost) {
			return false;
		}

		boolean needsArrows = spell.arrowCost() > 0 && !hasInfinity;
		if (needsArrows && countArrows(player) < spell.arrowCost()) {
			return false;
		}

		player.giveExperienceLevels(-xpCost);
		player.getCooldowns().addCooldown(book, spell.cooldownTicks());
		if (needsArrows) {
			consumeArrows(player, spell.arrowCost());
		}

		try {
			spell.effect().accept(context);
		} catch (RuntimeException e) {
			// The experience, arrows and cooldown stay spent: the effect may have
			// applied partially, and refunding it would be a duplication vector.
			VanillaPlusMod.LOGGER.error("Spell {} failed for {}", spellId, player.getName().getString(), e);
		}
		CastingEffects.playCast(context);
		return true;
	}


	/**
	 * Arrows available in the main inventory, the crafting slots and the carried
	 * stack. Amount 0 selects vanilla's count-only mode.
	 */
	private static int countArrows(ServerPlayer player) {
		return countOrRemoveArrows(player, 0);
	}

	private static void consumeArrows(ServerPlayer player, int amount) {
		countOrRemoveArrows(player, amount);
	}

	private static int countOrRemoveArrows(ServerPlayer player, int amount) {
		return player.getInventory().clearOrCountMatchingItems(
				stack -> stack.is(Items.ARROW), amount, player.inventoryMenu.getCraftSlots());
	}

	private static boolean hasInfinityBook(ServerPlayer player) {
		return player.getInventory().contains(EnchantmentCastManager::hasInfinityEnchantment);
	}

	private static boolean hasInfinityEnchantment(ItemStack stack) {
		if (!stack.is(Items.ENCHANTED_BOOK)) {
			return false;
		}
		ItemEnchantments enchantments = stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
		for (Holder<Enchantment> holder : enchantments.keySet()) {
			if (holder.is(Enchantments.INFINITY)) {
				return true;
			}
		}
		return false;
	}
}
