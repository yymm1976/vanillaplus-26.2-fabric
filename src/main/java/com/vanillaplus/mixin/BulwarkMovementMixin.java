package com.vanillaplus.mixin;

import com.vanillaplus.expansion.TacticalCombat;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Enforces rooting on client movement packets while allowing gravity and looking around. */
@Mixin(ServerGamePacketListenerImpl.class)
public class BulwarkMovementMixin {
	@Shadow public ServerPlayer player;
	@ModifyVariable(method = "handleMovePlayer", at = @At("HEAD"), argsOnly = true)
	private ServerboundMovePlayerPacket rooted(ServerboundMovePlayerPacket packet) {
		if (!player.level().getServer().isSameThread()
				|| !(TacticalCombat.bulwark(player) || TacticalCombat.stunned(player))) return packet;
		return new ServerboundMovePlayerPacket.PosRot(player.getX(), Math.min(player.getY(), packet.getY(player.getY())), player.getZ(),
				packet.getYRot(player.getYRot()), packet.getXRot(player.getXRot()), packet.isOnGround(), packet.horizontalCollision());
	}
}
