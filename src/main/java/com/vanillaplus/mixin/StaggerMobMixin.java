package com.vanillaplus.mixin;
import com.vanillaplus.expansion.TacticalCombat;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(Mob.class)
public class StaggerMobMixin {
	@Inject(method = "serverAiStep", at = @At("HEAD"), cancellable = true)
	private void stagger(CallbackInfo ci) { if (TacticalCombat.stunned((Mob) (Object) this)) ci.cancel(); }
}
