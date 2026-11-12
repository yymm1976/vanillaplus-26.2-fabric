package com.vanillaplus.mixin;

import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Gives every player avatar a synced stance slot for the sword parry
 * (round-15: the stance must animate on every client). The value is the
 * encoded attempt time and raised hand; clients poll it for a change and run
 * a fixed-length pose locally, so latency cannot cut the animation short.
 *
 * <p>Defined on {@code Avatar} rather than {@code Player} because PAL binds
 * its animation stack to avatars, and the slot lives in the target's class
 * init (mixin merges static fields after the vanilla ones) so the id
 * allocation order agrees on client and server — same pattern as the special
 * arrow type slot.
 */
@Mixin(Avatar.class)
public class AvatarMixin {
	@Unique
	private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> VANILLAPLUS$PARRY_STANCE =
			SynchedEntityData.defineId(Avatar.class, EntityDataSerializers.INT);

	@Inject(method = "defineSynchedData", at = @At("TAIL"))
	private void vanillaplus$defineParryStance(SynchedEntityData.Builder builder, CallbackInfo ci) {
		builder.define(VANILLAPLUS$PARRY_STANCE, 0);
	}
}
