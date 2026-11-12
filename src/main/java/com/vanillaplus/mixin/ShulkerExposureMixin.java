package com.vanillaplus.mixin;
import com.vanillaplus.expansion.TacticalCombat;
import net.minecraft.world.entity.monster.Shulker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
@Mixin(Shulker.class)
public class ShulkerExposureMixin {
	@ModifyVariable(method = "setRawPeekAmount", at = @At("HEAD"), argsOnly = true)
	private int holdOpen(int amount) { return TacticalCombat.exposed((Shulker) (Object) this) ? 100 : amount; }
}
