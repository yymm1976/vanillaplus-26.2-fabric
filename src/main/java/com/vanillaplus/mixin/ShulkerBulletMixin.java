package com.vanillaplus.mixin;
import com.vanillaplus.combat.CombatManager;
import com.vanillaplus.expansion.TacticalCombat;
import com.vanillaplus.util.EntityDataHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ShulkerBullet.class)
public class ShulkerBulletMixin {
	@Inject(method = "onHitEntity", at = @At("HEAD"), cancellable = true)
	private void reflect(EntityHitResult hit, CallbackInfo ci) {
		ShulkerBullet self = (ShulkerBullet) (Object) this;
		if (!(self.level() instanceof ServerLevel level)) return;
		if (EntityDataHelper.getBoolean(self, "vp_reflected", false)) {
			if (hit.getEntity() instanceof Shulker shulker) {
				TacticalCombat.expose(shulker);
				shulker.hurtServer(level, self.damageSources().mobProjectile(self, self.getOwner() instanceof LivingEntity owner ? owner : null), 4);
			}
			ci.cancel(); return; // Reflected rounds never apply levitation.
		}
		if (hit.getEntity() instanceof ServerPlayer player && self.getOwner() instanceof Shulker shooter
				&& CombatManager.trySpecialParry(player, self.damageSources().mobProjectile(self, shooter))) {
			ShulkerBullet reflected = new ShulkerBullet(level, player, shooter, net.minecraft.core.Direction.Axis.Y);
			reflected.setPos(self.position());
			EntityDataHelper.putBoolean(reflected, "vp_reflected", true);
			level.addFreshEntity(reflected); ci.cancel();
		}
	}
}
