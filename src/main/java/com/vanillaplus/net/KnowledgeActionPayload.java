package com.vanillaplus.net;

import com.vanillaplus.VanillaPlusMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record KnowledgeActionPayload(int action) implements CustomPacketPayload {
	public static final int CLAIM = 0;
	public static final int PROJECT = 1;
	public static final Type<KnowledgeActionPayload> TYPE = new Type<>(VanillaPlusMod.id("knowledge_action"));
	public static final StreamCodec<RegistryFriendlyByteBuf, KnowledgeActionPayload> STREAM_CODEC =
			StreamCodec.composite(ByteBufCodecs.VAR_INT, KnowledgeActionPayload::action, KnowledgeActionPayload::new);
	@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
