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
	@org.spongepowered.asm.mixin.Shadow private boolean dragonKilled;

	@com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod(method = "setDragonKilled")
	private void vanillaplus$finishKnowledge(net.minecraft.world.entity.boss.enderdragon.EnderDragon dragon,
			com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original) {
		boolean before = dragonKilled;
		original.call(dragon);
		if (!before && dragonKilled) com.vanillaplus.knowledge.KnowledgeProgress.onDragonKilled(dragon);
	}

	// tryRespawn also runs when a crystal is placed with the portal incomplete;
	// only respawnDragon executes after all four crystals are verified.
	@Inject(method = "respawnDragon", require = 0, at = @At("HEAD"))
	private void vanillaplus$reportDragonRespawn(java.util.List<net.minecraft.world.entity.boss.enderdragon.EndCrystal> crystals,
			CallbackInfo ci) {
		CrisisManager.onEvent(CrisisEvent.DRAGON_RESPAWN);
	}
}
