package com.vanillaplus.casting;

import com.vanillaplus.VanillaPlusMod;
import com.vanillaplus.fx.CastingEffects;
import com.vanillaplus.knowledge.KnowledgeIds;
import com.vanillaplus.knowledge.KnowledgeManager;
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

			int cooldown = tryCast(serverPlayer, stack, castHand, 0);
			if (cooldown > 0) {
				InteractionHand other = castHand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
				ItemStack second = player.getItemInHand(other);
				if (second.is(Items.ENCHANTED_BOOK)) tryCast(serverPlayer, second, other, cooldown);
				else if (castHand == hand && second.is(net.minecraft.tags.ItemTags.SWORDS))
					com.vanillaplus.combat.CombatManager.onUseSword(serverPlayer, second);
				else if (castHand == hand && second.has(DataComponents.BLOCKS_ATTACKS)
						&& !second.isBroken() && !player.getCooldowns().isOnCooldown(second)) player.startUsingItem(other);
				// A cast triggered by a book in the other hand must not swallow
				// the use of the hand that was actually clicked (bow draw, food,
				// potions). Blueprint section 3.2 wants both to happen.
				return castHand == hand ? InteractionResult.SUCCESS : InteractionResult.PASS;
			}
			return InteractionResult.PASS;
		});
	}

	private static int tryCast(ServerPlayer player, ItemStack book, InteractionHand hand, int simultaneousCooldown) {
		if (simultaneousCooldown == 0 && player.getCooldowns().isOnCooldown(new ItemStack(Items.ENCHANTED_BOOK))) {
			return 0;
		}

		ItemEnchantments enchantments = book.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
		if (enchantments.isEmpty()) {
			return 0;
		}

		SpellDefinition spell = null;
		Identifier spellId = null;
		for (var entry : enchantments.entrySet()) {
			Optional<Identifier> id = entry.getKey().unwrapKey().map(key -> key.identifier());
			Optional<SpellDefinition> definition = id.flatMap(EnchantmentCastingRegistry::get);
			if (definition.isEmpty() || !mayCast(player, definition.get(), id.get())) {
				continue;
			}
			spell = definition.get();
			spellId = id.get();
			break;
		}
		if (spell == null) {
			return 0;
		}

		SpellContext context = new SpellContext(
				player,
				(net.minecraft.server.level.ServerLevel) player.level(),
				book,
				hand
		);
		// Blueprint 3.2: a cast that cannot happen must cost nothing at all.
		if (!spell.precondition().test(context)) {
			return 0;
		}

		// Blueprint ruling 13 and the Infinity passive: an infinity book in the
		// inventory waives the arrow cost, and arrow-spell casts are XP-free as
		// well ("对这些附魔书释放的箭矢效果，同时免 XP 消耗") — the double
		// waiver is the ruling's stated intent, not a bug.
		//
		// v0.12 design 3.1 makes that waiver its own knowledge node: the book
		// only pays off once 箭无虚耗 is held (any two advanced groups plus the
		// book). An old save keeps the waiver it always had through the legacy
		// permission granted by KnowledgeMigration.
		boolean hasInfinity = hasInfinityBook(player)
				&& KnowledgeManager.hasPermission(player, KnowledgeIds.PERM_CAST_INFINITY);
		int xpCost = hasInfinity && spell.arrowCost() > 0 ? 0 : spell.xpCost();
		if (player.experienceLevel < xpCost) {
			return 0;
		}

		boolean needsArrows = spell.arrowCost() > 0 && !hasInfinity;
		if (needsArrows && countArrows(player) < spell.arrowCost()) {
			return 0;
		}

		player.giveExperienceLevels(-xpCost);
		int cooldown = Math.max(simultaneousCooldown, spell.cooldownTicks());
		player.getCooldowns().addCooldown(Identifier.withDefaultNamespace("enchanted_book"), cooldown);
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
		return cooldown;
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

	/**
	 * v0.12 design 3.1: a spell is castable when its group is known. A save
	 * migrated from the pre-v0.12 categories may instead hold the single spell,
	 * which is accepted as well so nobody loses a book they could really use.
	 */
	private static boolean mayCast(ServerPlayer player, SpellDefinition spell, Identifier spellId) {
		return KnowledgeManager.hasPermission(player, spell.group())
				|| KnowledgeManager.hasLegacySpell(player, spellId);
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
