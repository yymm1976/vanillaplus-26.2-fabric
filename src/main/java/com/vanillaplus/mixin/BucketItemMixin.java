package com.vanillaplus.mixin;

import com.vanillaplus.knowledge.KnowledgeProgress;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

/** The last water block can activate a previously assembled conduit too. */
@Mixin(BucketItem.class)
public class BucketItemMixin {
	@WrapMethod(method = "emptyContents")
	private boolean placedWater(LivingEntity actor, Level world, BlockPos pos, BlockHitResult hit,
			Operation<Boolean> original) {
		var before = world.getBlockState(pos);
		boolean placed = original.call(actor, world, pos, hit);
		if (placed && before != world.getBlockState(pos)
				&& actor instanceof ServerPlayer player && world instanceof ServerLevel level
				&& ((BucketItem) (Object) this).getContent().is(FluidTags.WATER)
				&& level.getFluidState(pos).is(FluidTags.WATER)) {
			KnowledgeProgress.recordFramePlacement(player, pos);
		}
		return placed;
	}
}
