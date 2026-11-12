package com.vanillaplus.net;

import com.vanillaplus.VanillaPlusMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * "在成就界面主动研究" (design 3.3), sent from the achievement screen.
 *
 * <p>The payload deliberately carries nothing: the client only says "the player
 * pressed study". Which sherds are held, whether the whole set is present and
 * which node that completes are all decided by the server from the real
 * inventory, so a modified client cannot claim a study it never did.
 */
public record StudySherdsPayload() implements CustomPacketPayload {
	public static final Type<StudySherdsPayload> TYPE =
			new Type<>(VanillaPlusMod.id("study_sherds"));

	public static final StreamCodec<RegistryFriendlyByteBuf, StudySherdsPayload> STREAM_CODEC =
			StreamCodec.unit(new StudySherdsPayload());

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
