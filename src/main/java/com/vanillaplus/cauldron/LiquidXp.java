package com.vanillaplus.cauldron;

import com.vanillaplus.config.VanillaPlusConfig;
import com.vanillaplus.expansion.EcologyData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;

import java.util.ArrayList;
import java.util.List;

/**
 * The single account for liquid experience stored in a cauldron.
 *
 * <p>Design 4.2: "经验锅仍为 448 点容量、瓶装每瓶七点；支付和瓶装共用实际储量，
 * 不创建平行余额". Every reader and writer — the soul collector, bottling and the
 * wash/strip payment — goes through here, so a pot can never hold one number for
 * payments and another for bottles.
 */
public final class LiquidXp {
	private LiquidXp() {
	}

	private static final String PREFIX = "xp_";

	public static int capacity() {
		return (int) VanillaPlusConfig.liquidXpCapacity;
	}

	public static int perBottle() {
		return (int) VanillaPlusConfig.liquidXpPerBottle;
	}

	public static int stored(ServerLevel level, BlockPos pos) {
		return Math.max(0, EcologyData.get(level).values.getIntOr(key(pos), 0));
	}

	public static boolean isHolding(ServerLevel level, BlockPos pos) {
		return stored(level, pos) > 0 && level.getBlockState(pos).is(Blocks.WATER_CAULDRON);
	}

	/**
	 * Writes a new balance and mirrors it onto the visible water level, so the
	 * block a player sees always matches the number the server pays with.
	 */
	public static void set(ServerLevel level, BlockPos pos, int amount) {
		int clamped = Math.max(0, Math.min(capacity(), amount));
		EcologyData data = EcologyData.get(level);
		if (clamped == 0) {
			data.values.remove(key(pos));
			data.liquidPots.remove(pos.asLong());
			if (level.getBlockState(pos).is(Blocks.WATER_CAULDRON)) {
				level.setBlock(pos, Blocks.CAULDRON.defaultBlockState(), 3);
			}
		} else {
			data.values.putInt(key(pos), clamped);
			data.liquidPots.add(pos.asLong());
			if (!level.getBlockState(pos).is(Blocks.WATER_CAULDRON)) {
				level.setBlock(pos, Blocks.WATER_CAULDRON.defaultBlockState()
						.setValue(LayeredCauldronBlock.LEVEL, levelFor(clamped)), 3);
			} else {
				level.setBlock(pos, Blocks.WATER_CAULDRON.defaultBlockState()
						.setValue(LayeredCauldronBlock.LEVEL, levelFor(clamped)), 3);
			}
		}
		data.setDirty();
	}

	public static boolean spend(ServerLevel level, BlockPos pos, int amount) {
		int current = stored(level, pos);
		if (amount <= 0 || current < amount) {
			return false;
		}
		set(level, pos, current - amount);
		return true;
	}

	public static int add(ServerLevel level, BlockPos pos, int amount) {
		int current = stored(level, pos);
		int accepted = Math.max(0, Math.min(amount, capacity() - current));
		if (accepted > 0) {
			set(level, pos, current + accepted);
		}
		return accepted;
	}

	/** The six face-adjacent positions of design 4.2 ("六面一格"). */
	public static List<BlockPos> adjacent(ServerLevel level, BlockPos work) {
		List<BlockPos> pots = new ArrayList<>(6);
		for (Direction direction : Direction.values()) {
			BlockPos candidate = work.relative(direction);
			if (isHolding(level, candidate)) {
				pots.add(candidate);
			}
		}
		return pots;
	}

	public static void sparkle(ServerLevel level, BlockPos pos) {
		level.sendParticles(ParticleTypes.SCULK_SOUL, pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5, 5,
				.25, .2, .25, .01);
	}

	private static int levelFor(int amount) {
		int capacity = capacity();
		return Math.max(1, Math.min(3, 1 + amount * 3 / Math.max(1, capacity)));
	}

	private static String key(BlockPos pos) {
		return PREFIX + pos.asLong();
	}
}
