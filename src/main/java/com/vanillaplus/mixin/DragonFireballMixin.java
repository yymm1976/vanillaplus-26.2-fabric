package com.vanillaplus.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.hurtingprojectile.DragonFireball;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Ender dragon “重战” enhancement: dragon fireballs affect a 5-block radius
 * and apply strong Slowness II (blueprint section 6.4).
 */
@Mixin(DragonFireball.class)
public class DragonFireballMixin {
	@com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = "onHit", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
	private boolean vanillaplus$breathCloud(net.minecraft.world.level.Level level, Entity entity,
			com.llamalad7.mixinextras.injector.wrapoperation.Operation<Boolean> original) {
		if (entity instanceof net.minecraft.world.entity.AreaEffectCloud cloud) {
			cloud.setRadius(5.0f);
			cloud.setRadiusPerTick(0);
			cloud.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 800, 1));
		}
		return original.call(level, entity);
	}
	@Inject(method = "onHit", require = 0, at = @At("HEAD"))
	private void vanillaplus$dragonBreathBuff(HitResult hit, CallbackInfo ci) {
		DragonFireball self = (DragonFireball) (Object) this;
		if (!(self.level() instanceof ServerLevel serverLevel)) {
			return;
		}

		Vec3 location = hit.getLocation();
		AABB area = new AABB(location, location).inflate(5.0);
		Entity owner = self.getOwner();
		for (LivingEntity target : serverLevel.getEntitiesOfClass(LivingEntity.class, area)) {
			if (target == owner) {
				continue;
			}
			target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 200, 1, false, true));
		}
	}
}
