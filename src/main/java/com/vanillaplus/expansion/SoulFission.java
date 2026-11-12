package com.vanillaplus.expansion;

import com.vanillaplus.cauldron.LiquidXp;
import com.vanillaplus.knowledge.KnowledgeIds;
import com.vanillaplus.knowledge.KnowledgeManager;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The soul collection device (design 4.4): a sculk catalyst with an empty
 * cauldron directly above it, storing death experience as liquid experience.
 *
 * <p>v0.12 changes the device from "works as soon as it exists" to "a
 * knowledgeable player switches it on": sneak-using the empty cauldron with an
 * empty glass bottle enables it without consuming the bottle, and ordinary use
 * keeps bottling. Breaking or replacing a key block clears the enabled state,
 * chunk unloading keeps it, and a device that is off, full or mis-assembled
 * simply lets the catalyst run its original spread — no soul is swallowed.
 *
 * <p>Old saves keep working: a cauldron that already holds liquid experience
 * counts as enabled (design section 7).
 */
public final class SoulFission {
	private SoulFission() {
	}

	private static final String ENABLED_PREFIX = "enabled_";

	public static int stored(ServerLevel level, BlockPos pos) {
		return LiquidXp.stored(level, pos);
	}

	public static boolean isEnabled(ServerLevel level, BlockPos pos) {
		var data = EcologyData.get(level);
		String key = ENABLED_PREFIX + pos.asLong();
		if (data.values.contains(key)) return data.values.getBooleanOr(key, false);
		// 旧存档的有效装置：储量为正的经验锅视为已启用（design 7）。
		if (LiquidXp.stored(level, pos) > 0) { setEnabled(level, pos, true); return true; }
		return false;
	}

	public static void setEnabled(ServerLevel level, BlockPos pos, boolean enabled) {
		EcologyData data = EcologyData.get(level);
		data.values.putBoolean(ENABLED_PREFIX + pos.asLong(), enabled);
		data.setDirty();
	}

	/** Return false when vanilla sculk spread should handle the soul. */
	public static boolean absorb(ServerLevel level, BlockPos catalyst, int experience) {
		BlockPos pos = catalyst.above();
		BlockState state = level.getBlockState(pos);
		if (!state.is(Blocks.CAULDRON) && !state.is(Blocks.WATER_CAULDRON)) {
			return false;
		}
		// 未启用、已满或结构不正确时回到催发体原有处理，不吞掉经验（design 4.4）。
		if (!isEnabled(level, pos) || experience <= 0) {
			return false;
		}
		int stored = LiquidXp.stored(level, pos);
		if (experience > LiquidXp.capacity() - stored
				|| state.is(Blocks.WATER_CAULDRON) && stored == 0) {
			return false;
		}
		if (LiquidXp.add(level, pos, experience) != experience) return false;
		LiquidXp.sparkle(level, pos);
		return true;
	}

	public static void init() {
		UseBlockCallback.EVENT.register(SoulFission::onUseBlock);
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, entity) -> {
			if (!(level instanceof ServerLevel serverLevel)) {
				return;
			}
			// 关键方块拆换后启用状态失效，重新搭建需要重新启用（design 4.4）。
			if (isEnabled(serverLevel, pos)) {
				setEnabled(serverLevel, pos, false);
			}
			if (state.is(Blocks.SCULK_CATALYST) && isEnabled(serverLevel, pos.above())) {
				setEnabled(serverLevel, pos.above(), false);
			}
		});
	}

	private static InteractionResult onUseBlock(Player player, Level world, InteractionHand hand,
			BlockHitResult hit) {
		if (world.isClientSide() || player.isSpectator()) {
			return InteractionResult.PASS;
		}
		if (!(world instanceof ServerLevel level) || !(player instanceof ServerPlayer serverPlayer)) {
			return InteractionResult.PASS;
		}


		BlockPos pos = hit.getBlockPos();
		BlockState state = level.getBlockState(pos);
		ItemStack held = player.getItemInHand(hand);

		// 启用：有知识者持空瓶潜行使用空锅，不消耗瓶（design 4.4）.
		if (state.is(Blocks.CAULDRON) && level.getBlockState(pos.below()).is(Blocks.SCULK_CATALYST)
				&& serverPlayer.isShiftKeyDown() && held.is(Items.GLASS_BOTTLE)) {
			if (!KnowledgeManager.hasPermission(serverPlayer, KnowledgeIds.PERM_SOUL_DEVICE)) {
				return InteractionResult.PASS;
			}
			setEnabled(level, pos, true);

			level.playSound(null, pos, net.minecraft.sounds.SoundEvents.SCULK_CATALYST_BLOOM,
					net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 1.0f);
			return InteractionResult.SUCCESS;
		}

		// 瓶装：普通右键，启用后可由任何玩家取用产物（design 4.4）.
		if (stored(level, pos) <= 0 || !state.is(Blocks.WATER_CAULDRON) || !held.is(Items.GLASS_BOTTLE)) {
			return InteractionResult.PASS;
		}

		int xp = stored(level, pos);
		int perBottle = LiquidXp.perBottle();
		int count = Math.min(held.getCount(), xp / perBottle);
		if (count <= 0) {
			return InteractionResult.PASS;
		}
		ItemStack filled = new ItemStack(Items.EXPERIENCE_BOTTLE, count);

		// 合作项目（design 6.1）：首次成功灌瓶完成一次性共同实践，唯一一份产出
		// 按预定领取人交付。
		if (!LiquidXp.spend(level, pos, count * perBottle)) return InteractionResult.PASS;
		held.shrink(count);
		boolean routed = CoopProject.get(level.getServer()).completeBottling(level, pos, count);
		if (!routed && !serverPlayer.getInventory().add(filled)) serverPlayer.drop(filled, false);
		KnowledgeManager.record(serverPlayer, KnowledgeIds.EVENT_BOTTLING_FIRST);
		return InteractionResult.SUCCESS;
	}

	public static void tick(ServerLevel level) {
		for (long packed : EcologyData.get(level).liquidPots) {
			BlockPos pos = BlockPos.of(packed);
			if (level.hasChunkAt(pos)) {
				level.sendParticles(ParticleTypes.SCULK_SOUL, pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5,
						1, .2, .05, .2, .005);
			}
		}
	}
}
