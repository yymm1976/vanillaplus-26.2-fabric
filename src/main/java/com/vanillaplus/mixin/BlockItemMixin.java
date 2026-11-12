package com.vanillaplus.mixin;

import com.vanillaplus.knowledge.KnowledgeProgress;
import com.vanillaplus.expansion.CoopProject;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Observe successful placements instead of attempted right clicks. */
@Mixin(BlockItem.class)
public class BlockItemMixin {
	@Inject(method = "placeBlock", at = @At("RETURN"))
	private void placed(BlockPlaceContext context, BlockState state, CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ() || !(context.getLevel() instanceof ServerLevel level)
				|| !(context.getPlayer() instanceof ServerPlayer player)) return;
		var pos = context.getClickedPos();
		if (state.is(Blocks.CONDUIT) || state.is(Blocks.PRISMARINE) || state.is(Blocks.PRISMARINE_BRICKS)
				|| state.is(Blocks.DARK_PRISMARINE) || state.is(Blocks.SEA_LANTERN))
			KnowledgeProgress.recordFramePlacement(player, pos);
		if (state.is(Blocks.CAULDRON) || state.is(Blocks.SCULK_CATALYST))
			CoopProject.get(level.getServer()).placed(player, level, pos);
	}
}
