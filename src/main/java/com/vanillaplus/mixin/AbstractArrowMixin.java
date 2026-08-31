package com.vanillaplus.mixin;

import com.vanillaplus.fletching.SpecialArrowHandler;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Routes special arrow hit events to {@link SpecialArrowHandler} and gives the
 * arrow entity a synced slot for its special type.
 */
@Mixin(AbstractArrow.class)
public class AbstractArrowMixin {
	/**
	 * Lives in the target's class init (mixin merges static fields after the
	 * vanilla ones), so the id allocation order is identical on client and
	 * server. The value is mirrored to clients; the persistent copy of the same
	 * information is the arrow's custom data.
	 */
	@Unique
	private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> VANILLAPLUS$ARROW_TYPE =
			net.minecraft.network.syncher.SynchedEntityData.defineId(
					AbstractArrow.class, net.minecraft.network.syncher.EntityDataSerializers.INT);

	@Inject(method = "defineSynchedData", at = @At("TAIL"))
	private void vanillaplus$defineArrowType(SynchedEntityData.Builder builder, CallbackInfo ci) {
		builder.define(VANILLAPLUS$ARROW_TYPE, 0);
	}

	@Inject(method = "onHitBlock", at = @At("HEAD"), cancellable = true)
	private void vanillaplus$onHitBlock(BlockHitResult hitResult, CallbackInfo ci) {
		// Vanilla zeroes the delta and sets inGround here, so a bouncing arrow
		// has to skip it entirely for its reversed velocity to survive.
		if (SpecialArrowHandler.onHitBlock((AbstractArrow) (Object) this, hitResult)) {
			ci.cancel();
		}
	}

	@Inject(method = "onHitEntity", at = @At("HEAD"))
	private void vanillaplus$onHitEntity(EntityHitResult hitResult, CallbackInfo ci) {
		SpecialArrowHandler.onHitEntity((AbstractArrow) (Object) this, hitResult);
	}

	/**
	 * Blueprint v0.10: during the wither's vanilla half-health armor phase an
	 * arrow that lands is not swallowed silently — it is reflected back at its
	 * shooter. The whole vanilla hit handling is cancelled so the arrow is not
	 * grounded or consumed; its velocity is mirrored and its owner is rewritten
	 * to the wither so the returning arrow cannot re-trigger this path.
	 */
	@Inject(method = "onHitEntity", at = @At("HEAD"), cancellable = true)
	private void vanillaplus$reflectOnWitherArmor(EntityHitResult hitResult, CallbackInfo ci) {
		if (com.vanillaplus.wither.WitherCrisisHandler.reflectArrow(
				(AbstractArrow) (Object) this, hitResult.getEntity())) {
			ci.cancel();
		}
	}
}
