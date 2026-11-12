package com.vanillaplus.mixin;
import com.vanillaplus.combat.CombatManager;
import com.vanillaplus.config.VanillaPlusConfig;
import com.vanillaplus.expansion.OceanRelic;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Guardian;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(targets = "net.minecraft.world.entity.monster.Guardian$GuardianAttackGoal")
public class RelicGuardianAttackMixin {
	@Shadow @Final private Guardian guardian;
	@Shadow private int attackTime;
	@Inject(method = "tick", at = @At("HEAD"), cancellable = true)
	private void boilingLaser(CallbackInfo ci) {
		var target = guardian.getTarget();
		if (!OceanRelic.awakened(guardian) || target == null || !guardian.hasLineOfSight(target)
				|| attackTime < guardian.getAttackDuration() - 1 || !(guardian.level() instanceof ServerLevel level)) return;
		var source = OceanRelic.electric(level, guardian);
		if (target instanceof ServerPlayer player && CombatManager.trySpecialParry(player, source))
			guardian.hurtServer(level, OceanRelic.electric(level, player), (float) VanillaPlusConfig.relicLaserDamage);
		else target.hurtServer(level, source, (float) VanillaPlusConfig.relicLaserDamage);
		guardian.setTarget(null); ci.cancel();
	}
}
