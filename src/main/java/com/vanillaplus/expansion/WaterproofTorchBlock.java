package com.vanillaplus.expansion;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** One waterloggable block with floor and wall orientations. */
public class WaterproofTorchBlock extends Block implements SimpleWaterloggedBlock {
	public static final MapCodec<WaterproofTorchBlock> CODEC = simpleCodec(WaterproofTorchBlock::new);
	public WaterproofTorchBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.FACING, Direction.UP)
				.setValue(BlockStateProperties.WATERLOGGED, false));
	}
	@Override public MapCodec<WaterproofTorchBlock> codec() { return CODEC; }
	@Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(BlockStateProperties.FACING, BlockStateProperties.WATERLOGGED);
	}
	@Override public BlockState getStateForPlacement(BlockPlaceContext context) {
		for (Direction towardSupport : context.getNearestLookingDirections()) {
			if (towardSupport == Direction.UP) continue;
			BlockState state = defaultBlockState().setValue(BlockStateProperties.FACING, towardSupport.getOpposite())
					.setValue(BlockStateProperties.WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).is(net.minecraft.tags.FluidTags.WATER));
			if (state.canSurvive(context.getLevel(), context.getClickedPos())) return state;
		}
		return null;
	}
	@Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		Direction facing = state.getValue(BlockStateProperties.FACING);
		return facing != Direction.DOWN && level.getBlockState(pos.relative(facing.getOpposite()))
				.isFaceSturdy(level, pos.relative(facing.getOpposite()), facing);
	}
	@Override protected FluidState getFluidState(BlockState state) {
		return state.getValue(BlockStateProperties.WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
	}
	@Override protected boolean canBeReplaced(BlockState state, Fluid fluid) { return false; }
	@Override protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks,
			BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
		if (state.getValue(BlockStateProperties.WATERLOGGED)) ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
		return state.canSurvive(level, pos) ? state : state.getFluidState().createLegacyBlock();
	}
	@Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return switch (state.getValue(BlockStateProperties.FACING)) {
			case EAST -> Block.box(0, 3, 5, 6, 13, 11);
			case WEST -> Block.box(10, 3, 5, 16, 13, 11);
			case SOUTH -> Block.box(5, 3, 0, 11, 13, 6);
			case NORTH -> Block.box(5, 3, 10, 11, 13, 16);
			default -> Block.box(6, 0, 6, 10, 10, 10);
		};
	}
}
