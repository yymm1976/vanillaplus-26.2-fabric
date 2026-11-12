package com.vanillaplus.mixin;

import com.vanillaplus.world.ExtraOreVeins;
import net.minecraft.world.level.levelgen.OreVeinifier;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Adds independent vein opportunities without increasing richness inside any vein. */
@Mixin(OreVeinifier.class)
public class OreVeinifierMixin {
	@Inject(method = "create", at = @At("RETURN"), cancellable = true)
	private static void extraVeins(DensityFunction toggle, DensityFunction ridged, DensityFunction gap,
			PositionalRandomFactory random, CallbackInfoReturnable<NoiseChunk.BlockStateFiller> cir) {
		cir.setReturnValue(ExtraOreVeins.wrap(cir.getReturnValue(), random));
	}
}
