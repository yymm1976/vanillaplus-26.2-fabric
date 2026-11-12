package com.vanillaplus.archaeology;

import com.vanillaplus.cauldron.CauldronHandler;
import com.vanillaplus.cauldron.LiquidXp;
import com.vanillaplus.cauldron.XpPaymentData;
import com.vanillaplus.knowledge.KnowledgeIds;
import com.vanillaplus.knowledge.KnowledgeManager;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Precise grindstone stripping (design 4 and 4.2): holding a book and a piece
 * of enchanted equipment and using a grindstone moves the equipment's first
 * enchantment onto a book and destroys the equipment, exactly as before. Only
 * the opening condition changed — it now needs 剑与书, the sherd research node,
 * and the fee may be paid with personal levels or with one explicitly selected
 * face-adjacent experience cauldron.
 */
public final class GrindstoneHandler {
	private GrindstoneHandler() {
	}

	public static void init() { } // The vanilla grindstone menu now handles stripping.

	/**
	 * Re-validated strip. The grindstone, the two held items, the permission and
	 * the chosen source are all read again here, so a stale menu or a repeated
	 * click can never take the book twice.
	 *
	 * @return {@code true} when exactly one strip happened
	 */
	public static boolean performStrip(ServerPlayer player, BlockPos grindstone, XpPaymentData.Option source) {
		if (!(player.level() instanceof ServerLevel level)
				|| !CauldronHandler.validWork(player, grindstone)
				|| source.cost() != (source.personal() ? CauldronHandler.STRIP_LEVELS : CauldronHandler.STRIP_POINTS)
				|| !level.getBlockState(grindstone).is(Blocks.GRINDSTONE)) {
			return false;
		}
		if (!KnowledgeManager.hasPermission(player, KnowledgeIds.PERM_GRINDSTONE_STRIP)) {
			return false;
		}
		Hands hands = resolveHands(player);
		if (hands == null) {
			return false;
		}
		if (!CauldronHandler.sourceAvailable(player, grindstone, source)) {
			return false;
		}

		ItemEnchantments enchantments = hands.equipment()
				.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
		if (enchantments.isEmpty()) {
			return false;
		}
		// Move the first enchantment onto a freshly created enchanted book. The
		// held book stack is never enchanted in place: components apply to the
		// whole stack, so writing them there would enchant all 64 books at once.
		var first = enchantments.entrySet().iterator().next();
		ItemEnchantments.Mutable stored = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
		stored.set(first.getKey(), first.getIntValue());
		ItemStack enchanted = new ItemStack(Items.ENCHANTED_BOOK);
		enchanted.set(DataComponents.STORED_ENCHANTMENTS, stored.toImmutable());

		if (!CauldronHandler.chargeSource(player, grindstone, source)) {
			return false;
		}
		hands.book().shrink(1);
		hands.equipment().shrink(1);
		if (!player.getInventory().add(enchanted)) {
			player.drop(enchanted, false);
		}
		KnowledgeManager.record(player, KnowledgeIds.EVENT_STRIP_FIRST);
		return true;
	}

	private record Hands(ItemStack book, ItemStack equipment) {
	}

	/** A book in one hand and enchantable equipment in the other, or {@code null}. */
	private static Hands resolveHands(ServerPlayer player) {
		ItemStack main = player.getMainHandItem();
		ItemStack off = player.getOffhandItem();
		if (main.is(Items.BOOK) && !off.isEmpty() && hasEnchantments(off)) {
			return new Hands(main, off);
		}
		if (off.is(Items.BOOK) && !main.isEmpty() && hasEnchantments(main)) {
			return new Hands(off, main);
		}
		return null;
	}

	private static boolean hasEnchantments(ItemStack stack) {
		return !stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).isEmpty();
	}
}
