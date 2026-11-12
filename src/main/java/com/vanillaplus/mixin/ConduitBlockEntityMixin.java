package com.vanillaplus.mixin;

import com.vanillaplus.knowledge.KnowledgeProgress;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.ConduitBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 水中之眼 (design 3.5): the record of personally bringing a conduit from
 * inactive into its active state.
 *
 * <p>Compare activation immediately before and after the vanilla server tick. With no
 * transition there is nothing to credit, which is what keeps "取得核心不等于
 * 激活核心" true.
 */
@Mixin(ConduitBlockEntity.class)
public abstract class ConduitBlockEntityMixin {
	@com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod(method = "serverTick")
	private static void vanillaplus$watchActivation(Level level, BlockPos pos, BlockState state,
			ConduitBlockEntity conduit, com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original) {
		boolean before = conduit.isActive();
		original.call(level, pos, state, conduit);
		if (!before && conduit.isActive() && level instanceof ServerLevel serverLevel) {
			KnowledgeProgress.onConduitActivated(serverLevel, pos);
		}
	}
}
