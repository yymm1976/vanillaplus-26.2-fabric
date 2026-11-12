package com.vanillaplus.mixin;

import com.vanillaplus.world.OpenedChestData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Removal invalidates the old container's identity, including command/explosion removal. */
@Mixin(LevelChunk.class)
public class LevelChunkMixin {
	@Inject(method = "removeBlockEntity", at = @At("TAIL"))
	private void vanillaplus$forgetRemovedContainer(BlockPos pos, CallbackInfo ci) {
		if (((LevelChunk) (Object) this).getLevel() instanceof ServerLevel level) {
			level.getDataStorage().computeIfAbsent(OpenedChestData.TYPE).remove(pos);
			level.getDataStorage().computeIfAbsent(com.vanillaplus.world.OverloadResetData.TYPE).consume(pos);
			var data = com.vanillaplus.expansion.EcologyData.get(level);
			data.values.remove("loot_" + pos.asLong()); data.setDirty();
			com.vanillaplus.expansion.SettlementEcology.cancelOrder(level, pos);
			com.vanillaplus.knowledge.KnowledgeProgress.forgetBrewer(level, pos);
		}
	}
	@Inject(method = "setBlockState", at = @At("RETURN"))
	private void clearLiquid(BlockPos pos, net.minecraft.world.level.block.state.BlockState state, int flags,
			org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<net.minecraft.world.level.block.state.BlockState> cir) {
		var before = cir.getReturnValue();
		if (before == null || before.getBlock() == state.getBlock()
				|| !(((LevelChunk) (Object) this).getLevel() instanceof ServerLevel level)) return;
		if (before.is(net.minecraft.world.level.block.Blocks.TRIAL_SPAWNER))
			com.vanillaplus.knowledge.KnowledgeProgress.finishTrialRound(level, pos, false);
		boolean beforePot = before.is(net.minecraft.world.level.block.Blocks.CAULDRON)
				|| before.is(net.minecraft.world.level.block.Blocks.WATER_CAULDRON);
		boolean afterPot = state.is(net.minecraft.world.level.block.Blocks.CAULDRON)
				|| state.is(net.minecraft.world.level.block.Blocks.WATER_CAULDRON);
		if (beforePot && !afterPot) {
			var data = com.vanillaplus.expansion.EcologyData.get(level);
			data.values.remove("xp_" + pos.asLong()); data.liquidPots.remove(pos.asLong());
			data.values.remove("enabled_" + pos.asLong()); data.setDirty();
			com.vanillaplus.expansion.CoopProject.get(level.getServer()).removed(level, pos);
		} else if (before.is(net.minecraft.world.level.block.Blocks.WATER_CAULDRON)
				&& state.is(net.minecraft.world.level.block.Blocks.CAULDRON)) {
			var data = com.vanillaplus.expansion.EcologyData.get(level);
			data.values.remove("xp_" + pos.asLong()); data.liquidPots.remove(pos.asLong()); data.setDirty();
		}
		if (before.is(net.minecraft.world.level.block.Blocks.SCULK_CATALYST)) {
			com.vanillaplus.expansion.SoulFission.setEnabled(level, pos.above(), false);
			com.vanillaplus.expansion.CoopProject.get(level.getServer()).removed(level, pos);
		}
	}
}
