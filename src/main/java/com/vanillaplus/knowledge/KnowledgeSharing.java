package com.vanillaplus.knowledge;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.LecternBlockEntity;

/**
 * 书与讲台分享 (design 6.8).
 *
 * <p>A book carries at most one shared preview right in its own custom data —
 * the player's own pages, author, name and every other component stay exactly
 * as they were, and the book is never consumed. Using the book, or using a
 * lectern that holds it, grants the reader the preview: never the completion,
 * the reward, the real visit or the casting permission.
 */
public final class KnowledgeSharing {
	private KnowledgeSharing() {
	}

	/** Custom-data key holding the shared node id. */
	public static final String SHARED_NODE = "vp_shared_node";

	/** 牧师的收藏：笔记只提供有关成就的预览资格（design 3.4）. */
	private static final java.util.List<String> NOTE_PREVIEWS =
			java.util.List.of("omen/raid", "omen/brew", "omen/dragon");

	public static void init() {
		UseItemCallback.EVENT.register((Player player, Level level, InteractionHand hand) ->
				readBook(player, level, hand));

		// 失传炼金笔记：阅读只开放相邻成就的预览，绝不直接授予知识。
		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)
					|| !player.getItemInHand(hand).is(com.vanillaplus.item.ModItems.LOST_ALCHEMY_NOTES)) {
				return InteractionResult.PASS;
			}
			for (String node : NOTE_PREVIEWS) {
				KnowledgeManager.grantPreview(serverPlayer, node);
			}
			return InteractionResult.PASS;
		});

		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)
					|| !level.getBlockState(hit.getBlockPos()).is(Blocks.LECTERN)
					|| !(level.getBlockEntity(hit.getBlockPos()) instanceof LecternBlockEntity lectern)) {
				return InteractionResult.PASS;
			}
			grant(serverPlayer, lectern.getBook());
			// Vanilla keeps its own lectern interaction.
			return InteractionResult.PASS;
		});
	}

	private static InteractionResult readBook(Player player, Level level, InteractionHand hand) {
		if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
			return InteractionResult.PASS;
		}
		ItemStack stack = player.getItemInHand(hand);
		if (!isBook(stack)) {
			return InteractionResult.PASS;
		}
		grant(serverPlayer, stack);
		// Reading the book still works exactly as vanilla.
		return InteractionResult.PASS;
	}

	private static void grant(ServerPlayer reader, ItemStack book) {
		String node = nodeOf(book);
		if (node != null) {
			KnowledgeManager.grantPreview(reader, node);
		}
	}

	/** Records the chosen shareable node on the book the player is holding. */
	public static boolean writeShare(ServerPlayer player, String nodeId) {
		ItemStack book = heldBook(player);
		if (book == null) {
			return false;
		}
		CustomData.update(DataComponents.CUSTOM_DATA, book, tag -> tag.putString(SHARED_NODE, nodeId));
		return true;
	}

	public static String nodeOf(ItemStack stack) {
		if (!isBook(stack)) {
			return null;
		}
		CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
		String node = tag.getStringOr(SHARED_NODE, "");
		return node.isEmpty() ? null : node;
	}

	private static boolean isBook(ItemStack stack) {
		return stack.is(Items.WRITABLE_BOOK) || stack.is(Items.WRITTEN_BOOK);
	}

	private static ItemStack heldBook(ServerPlayer player) {
		if (isBook(player.getMainHandItem())) {
			return player.getMainHandItem();
		}
		if (isBook(player.getOffhandItem())) {
			return player.getOffhandItem();
		}
		return null;
	}
}
