package com.vanillaplus.mixin;
import com.vanillaplus.expansion.SettlementEcology;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.ai.behavior.WorkAtPoi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(WorkAtPoi.class)
public class VillagerWorkMixin {
	@Inject(method = "checkExtraStartConditions(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/npc/villager/Villager;)Z", at = @At("HEAD"), cancellable = true)
	private void strike(ServerLevel level, Villager villager, CallbackInfoReturnable<Boolean> cir) {
		if (SettlementEcology.penalized(villager)) cir.setReturnValue(false);
	}
}
