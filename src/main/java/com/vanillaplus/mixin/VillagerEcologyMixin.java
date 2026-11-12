package com.vanillaplus.mixin;

import com.vanillaplus.expansion.SettlementEcology;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Villager.class)
public class VillagerEcologyMixin {
	@Inject(method = "customServerAiStep", at = @At("TAIL"))
	private void ecology(ServerLevel level, CallbackInfo ci) { SettlementEcology.tick((Villager) (Object) this, level); }
	@Inject(method = {"canRestock", "shouldRestock"}, at = @At("HEAD"), cancellable = true)
	private void strike(CallbackInfoReturnable<Boolean> cir) {
		if (SettlementEcology.penalized((Villager) (Object) this)) cir.setReturnValue(false);
	}
	@Inject(method = "restock", at = @At("HEAD"), cancellable = true)
	private void stopRestock(CallbackInfo ci) { if (SettlementEcology.penalized((Villager) (Object) this)) ci.cancel(); }
	@Inject(method = "updateSpecialPrices", at = @At("TAIL"))
	private void doublePrice(Player player, CallbackInfo ci) {
		Villager self = (Villager) (Object) this;
		if (SettlementEcology.penalized(self)) for (var offer : self.getOffers()) offer.addToSpecialPriceDiff(offer.getCostA().getCount());
	}
}
