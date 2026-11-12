package com.vanillaplus.net;

import com.vanillaplus.VanillaPlusMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * "书与讲台分享单条已知且可分享的下一成就预览资格" (design 6.8), sent from the
 * achievement screen with the node the player selected.
 *
 * <p>The client only names a node. The server confirms the sharer really may
 * pass that node on, and the receiver only ever gains a preview right — never a
 * completion, a reward, a real visit or a casting permission.
 */
public record SharePreviewPayload(String node) implements CustomPacketPayload {
	public static final Type<SharePreviewPayload> TYPE =
			new Type<>(VanillaPlusMod.id("share_preview"));

	public static final StreamCodec<RegistryFriendlyByteBuf, SharePreviewPayload> STREAM_CODEC =
			StreamCodec.composite(ByteBufCodecs.STRING_UTF8, SharePreviewPayload::node,
					SharePreviewPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
