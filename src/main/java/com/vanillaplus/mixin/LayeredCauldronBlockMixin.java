package com.vanillaplus.mixin;

import com.vanillaplus.cauldron.LiquidXp;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LayeredCauldronBlock.class)
public class LayeredCauldronBlockMixin {
	@Inject(method = "entityInside", at = @At("HEAD"), cancellable = true)
	private void protectEntityInteraction(BlockState state, Level world, BlockPos pos,
			net.minecraft.world.entity.Entity entity, net.minecraft.world.entity.InsideBlockEffectApplier effects,
			boolean moved, CallbackInfo ci) {
		if (world instanceof ServerLevel level && LiquidXp.isHolding(level, pos)) ci.cancel();
	}
	@Inject(method = "lowerFillLevel", at = @At("HEAD"), cancellable = true)
	private static void protectBalance(BlockState state, Level world, BlockPos pos, CallbackInfo ci) {
		if (world instanceof ServerLevel level && LiquidXp.isHolding(level, pos)) ci.cancel();
	}
	@Inject(method = "handlePrecipitation", at = @At("HEAD"), cancellable = true)
	private void protectRain(BlockState state, Level world, BlockPos pos, net.minecraft.world.level.biome.Biome.Precipitation rain, CallbackInfo ci) {
		if (world instanceof ServerLevel level && LiquidXp.isHolding(level, pos)) ci.cancel();
	}
	@Inject(method = "receiveStalactiteDrip", at = @At("HEAD"), cancellable = true)
	private void protectDrip(BlockState state, Level world, BlockPos pos, net.minecraft.world.level.material.Fluid fluid, CallbackInfo ci) {
		if (world instanceof ServerLevel level && LiquidXp.isHolding(level, pos)) ci.cancel();
	}
}
