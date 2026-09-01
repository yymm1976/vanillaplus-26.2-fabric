package com.vanillaplus.mixin;

import com.vanillaplus.crisis.CrisisEvent;
import com.vanillaplus.crisis.CrisisManager;
import net.minecraft.world.level.dimension.end.EnderDragonFight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EnderDragonFight.class)
public class EnderDragonFightMixin {
	// tryRespawn also runs when a crystal is placed with the portal incomplete;
	// only respawnDragon executes after all four crystals are verified.
	@Inject(method = "respawnDragon", require = 0, at = @At("HEAD"))
	private void vanillaplus$reportDragonRespawn(java.util.List<net.minecraft.world.entity.boss.enderdragon.EndCrystal> crystals,
			CallbackInfo ci) {
		CrisisManager.onEvent(CrisisEvent.DRAGON_RESPAWN);
	}
}
