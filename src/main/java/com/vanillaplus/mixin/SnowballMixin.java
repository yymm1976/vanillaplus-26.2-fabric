package com.vanillaplus.mixin;
import com.vanillaplus.expansion.TacticalCombat;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(Snowball.class)
public class SnowballMixin {
	@Inject(method = "onHitEntity", at = @At("HEAD"))
	private void interrupt(EntityHitResult hit, CallbackInfo ci) {
		if (!hit.getEntity().level().isClientSide() && hit.getEntity() instanceof LivingEntity target) TacticalCombat.snowball(target);
	}
}
