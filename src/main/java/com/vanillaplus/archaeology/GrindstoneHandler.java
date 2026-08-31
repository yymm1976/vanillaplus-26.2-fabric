package com.vanillaplus.archaeology;

import com.vanillaplus.config.VanillaPlusConfig;
import com.vanillaplus.unlock.UnlockKey;
import com.vanillaplus.unlock.UnlockManager;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.component.DataComponents;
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
 * Precise grindstone stripping: move the first enchantment from equipment to
 * a book, destroying the equipment (blueprint section 5.3).
 */
public final class GrindstoneHandler {
	private GrindstoneHandler() {
	}

	public static void init() {
		UseBlockCallback.EVENT.register((Player player, Level world, InteractionHand hand, BlockHitResult hitResult) -> {
			if (world.isClientSide()) {
				return InteractionResult.PASS;
			}
			if (!world.getBlockState(hitResult.getBlockPos()).is(Blocks.GRINDSTONE)) {
				return InteractionResult.PASS;
			}
			if (!(player instanceof ServerPlayer serverPlayer)
					|| !UnlockManager.hasUnlock(serverPlayer, UnlockKey.GRINDSTONE_ARCHEOLOGY)) {
				return InteractionResult.PASS;
			}

			ItemStack main = player.getMainHandItem();
			ItemStack off = player.getOffhandItem();
			ItemStack equipment;
			ItemStack book;
			if (main.is(Items.BOOK) && !off.isEmpty()) {
				book = main;
				equipment = off;
			} else if (off.is(Items.BOOK) && !main.isEmpty()) {
				book = off;
				equipment = main;
			} else {
				return InteractionResult.PASS;
			}

			if (serverPlayer.experienceLevel < VanillaPlusConfig.grindstoneArchaeologyLevels) {
				return InteractionResult.PASS;
			}

			ItemEnchantments enchantments = equipment.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
			if (enchantments.isEmpty()) {
				return InteractionResult.PASS;
			}

			// Move the first enchantment onto a freshly created enchanted book.
			// The held book stack is never touched: components apply to the whole
			// stack, so writing them in place would enchant all 64 books at once.
			var first = enchantments.entrySet().iterator().next();
			ItemEnchantments.Mutable stored = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
			stored.set(first.getKey(), first.getIntValue());
			ItemStack enchanted = new ItemStack(Items.ENCHANTED_BOOK);
			enchanted.set(DataComponents.STORED_ENCHANTMENTS, stored.toImmutable());

			serverPlayer.giveExperienceLevels(-VanillaPlusConfig.grindstoneArchaeologyLevels);
			book.shrink(1);
			equipment.shrink(1);
			if (!serverPlayer.getInventory().add(enchanted)) {
				serverPlayer.drop(enchanted, false);
			}
			return InteractionResult.SUCCESS;
		});
	}
}
