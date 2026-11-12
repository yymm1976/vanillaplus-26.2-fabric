package com.vanillaplus.net;

import com.vanillaplus.knowledge.KnowledgeGraph;
import com.vanillaplus.knowledge.KnowledgeIds;
import com.vanillaplus.knowledge.KnowledgeManager;
import com.vanillaplus.knowledge.KnowledgeSharing;
import com.vanillaplus.item.ModItems;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * The two client-to-server requests of the achievement screen.
 *
 * <p>Both run the same way: the client asks, the server re-reads the real
 * inventory, the real node graph and the real permission state, and only then
 * records anything. Neither payload carries an amount, a balance or a
 * completion flag.
 */
public final class KnowledgeNetwork {
	private KnowledgeNetwork() {
	}

	public static void init() {
		PayloadTypeRegistry.serverboundPlay().register(KnowledgeActionPayload.TYPE, KnowledgeActionPayload.STREAM_CODEC);
		ServerPlayNetworking.registerGlobalReceiver(KnowledgeActionPayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			if (!player.isAlive() || player.isSpectator()) return;
			if (payload.action() == KnowledgeActionPayload.CLAIM) {
				KnowledgeManager.evaluate(player);
				KnowledgeManager.deliverGrants(player, KnowledgeManager.state(player));
			} else if (payload.action() == KnowledgeActionPayload.PROJECT) {
				com.vanillaplus.expansion.CoopMenu.open(player);
			}
		});
		PayloadTypeRegistry.serverboundPlay().register(StudySherdsPayload.TYPE, StudySherdsPayload.STREAM_CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SharePreviewPayload.TYPE, SharePreviewPayload.STREAM_CODEC);

		ServerPlayNetworking.registerGlobalReceiver(StudySherdsPayload.TYPE,
				(payload, context) -> studySherds(context.player()));
		ServerPlayNetworking.registerGlobalReceiver(SharePreviewPayload.TYPE,
				(payload, context) -> share(context.player(), payload.node()));
	}

	/**
	 * Studies whichever sherd the player really holds. The sherds are the whole
	 * existing set (design 3.3): they are checked, never consumed, and no extra
	 * experience is charged.
	 */
	public static boolean studySherds(ServerPlayer player) {
		if (!player.isAlive() || player.isSpectator()) return false;
		boolean studied = false;
		if (holds(player, ModItems.SWORD_BOOK_SHERD)) {
			studied |= KnowledgeManager.record(player, KnowledgeIds.EVENT_RESEARCH_SHERDS_STRIP);
		}
		if (holds(player, ModItems.CAULDRON_FLAME_SHERD)) {
			studied |= KnowledgeManager.record(player, KnowledgeIds.EVENT_RESEARCH_SHERDS_WASH);
		}
		return studied;
	}

	/** Writes one shareable preview right into the book the player holds. */
	public static boolean share(ServerPlayer player, String nodeId) {
		if (!player.isAlive() || player.isSpectator() || nodeId == null || KnowledgeGraph.get(nodeId) == null
				|| !KnowledgeManager.mayShare(player, nodeId)) {
			return false;
		}
		return KnowledgeSharing.writeShare(player, nodeId);
	}

	private static boolean holds(ServerPlayer player, net.minecraft.world.item.Item item) {
		for (ItemStack stack : player.getInventory()) {
			if (stack.is(item)) {
				return true;
			}
		}
		return false;
	}
}
