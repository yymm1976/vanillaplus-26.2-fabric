package com.vanillaplus.mixin;

import com.vanillaplus.world.ConversionHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Watches every real {@code Mob.convertTo} and hands the pair to the knowledge
 * engine, which classifies the cause and credits the witnesses.
 *
 * <p>Vanilla routes all of its own transformations through this one method,
 * including the lightning pairs (pig to zombified piglin, villager to witch),
 * the zombie-to-drowned path and the skeleton's freeze conversion into a stray,
 * so the three witnesses of design 3.2 are fed by real conversions rather than
 * by guesses about the weather. The mod's own lightning goat is covered by the
 * thunder stamp set in {@code EntityMixin}.
 */
@Mixin(Mob.class)
public class MobConvertMixin {
	@Inject(
			method = "convertTo(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/entity/ConversionParams;Lnet/minecraft/world/entity/EntitySpawnReason;Lnet/minecraft/world/entity/ConversionParams$AfterConversion;)Lnet/minecraft/world/entity/Mob;",
			at = @At("RETURN")
	)
	private <T extends Mob> void vanillaplus$onConvert(EntityType<T> type, ConversionParams params,
			EntitySpawnReason reason, ConversionParams.AfterConversion<T> after, CallbackInfoReturnable<T> cir) {
		Mob self = (Mob) (Object) this;
		Mob converted = cir.getReturnValue();
		if (converted != null && self.level() instanceof ServerLevel serverLevel) {
			ConversionHandler.onConversion(serverLevel, converted, self);
		}
	}
}
