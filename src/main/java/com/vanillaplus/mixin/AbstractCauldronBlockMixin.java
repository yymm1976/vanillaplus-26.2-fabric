package com.vanillaplus.mixin;

import com.vanillaplus.cauldron.LiquidXp;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractCauldronBlock.class)
public class AbstractCauldronBlockMixin {
	@com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod(method = "useItemOn")
	private InteractionResult protectLiquid(ItemStack stack, BlockState state, Level world, BlockPos pos, Player player,
			InteractionHand hand, BlockHitResult hit, com.llamalad7.mixinextras.injector.wrapoperation.Operation<InteractionResult> original) {
		// Bottling has already run through SoulFission; every vanilla water use is blocked.
		if (world instanceof ServerLevel level && LiquidXp.isHolding(level, pos)) return InteractionResult.SUCCESS;
		boolean filling = stack.is(net.minecraft.world.item.Items.WATER_BUCKET) || stack.is(net.minecraft.world.item.Items.POTION)
				&& stack.getOrDefault(net.minecraft.core.component.DataComponents.POTION_CONTENTS,
						net.minecraft.world.item.alchemy.PotionContents.EMPTY).potion().map(p -> p.is(net.minecraft.world.item.alchemy.Potions.WATER)).orElse(false);
		InteractionResult result = original.call(stack, state, world, pos, player, hand, hit);
		if (filling && result.consumesAction() && !world.isClientSide()
				&& player instanceof net.minecraft.server.level.ServerPlayer server
				&& world.getBlockState(pos).is(net.minecraft.world.level.block.Blocks.WATER_CAULDRON)
				&& world.getBlockState(pos) != state)
			com.vanillaplus.knowledge.KnowledgeManager.record(server, com.vanillaplus.knowledge.KnowledgeIds.EVENT_CAULDRON_FILLED);
		return result;
	}
}
