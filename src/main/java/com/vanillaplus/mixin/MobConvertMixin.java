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
 * Awards the hidden conversion-observed progress when any mob converts.
 */
@Mixin(Mob.class)
public class MobConvertMixin {
	@Inject(
			method = "convertTo(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/entity/ConversionParams;Lnet/minecraft/world/entity/EntitySpawnReason;Lnet/minecraft/world/entity/ConversionParams$AfterConversion;)Lnet/minecraft/world/entity/Mob;",
			at = @At("HEAD")
	)
	private <T extends Mob> void vanillaplus$onConvert(EntityType<T> type, ConversionParams params,
			EntitySpawnReason reason, ConversionParams.AfterConversion<T> after, CallbackInfoReturnable<T> cir) {
		Mob self = (Mob) (Object) this;
		if (self.level() instanceof ServerLevel serverLevel) {
			ConversionHandler.onConversion(serverLevel, self.getX(), self.getY(), self.getZ());
		}
	}
}
