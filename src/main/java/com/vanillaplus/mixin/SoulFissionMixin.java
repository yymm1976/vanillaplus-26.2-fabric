package com.vanillaplus.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.vanillaplus.expansion.SoulFission;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.SculkSpreader;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.PositionSource;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.minecraft.world.level.block.entity.SculkCatalystBlockEntity$CatalystListener")
public class SoulFissionMixin {
	@Shadow @Final private PositionSource positionSource;
	@WrapOperation(method = "handleGameEvent", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/SculkSpreader;addCursors(Lnet/minecraft/core/BlockPos;I)V"))
	private void capture(SculkSpreader spreader, BlockPos death, int xp, Operation<Void> original,
			ServerLevel level, Holder<GameEvent> event, GameEvent.Context context, Vec3 source) {
		var pos = positionSource.getPosition(level);
		if (pos.isEmpty()) {
			original.call(spreader, death, xp);
			return;
		}
		// 留住余息 (design 3.5): the witness records the catalyst really absorbing
		// a death's experience. This is observed whatever the outcome below, so a
		// player never has to own or enable a collector to see it happen.
		com.vanillaplus.knowledge.KnowledgeObservers.catalystAbsorbed(level, BlockPos.containing(pos.get()),
				context.sourceEntity());
		if (!SoulFission.absorb(level, BlockPos.containing(pos.get()), xp)) {
			original.call(spreader, death, xp);
		}
	}
}
