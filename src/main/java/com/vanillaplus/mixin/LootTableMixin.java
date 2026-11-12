package com.vanillaplus.mixin;

import com.vanillaplus.luck.LootLuckScaler;
import com.vanillaplus.luck.LuckManager;
import com.vanillaplus.world.OverloadResetData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.function.Consumer;

/**
 * Applies the luck multiplier and overload double loot to a loot roll.
 *
 * <p>{@code getRandomItemsRaw(LootContext, Consumer)} is the single choke point
 * every public loot entry point funnels through, so injecting here covers both
 * container fills and entity death drops. The older {@code ObjectArrayList}
 * overload is bypassed by {@code LivingEntity.dropFromLootTable} and would have
 * left mob drops unscaled.
 */
@Mixin(LootTable.class)
public class LootTableMixin {
	@ModifyVariable(
			method = "getRandomItemsRaw(Lnet/minecraft/world/level/storage/loot/LootContext;Ljava/util/function/Consumer;)V",
			at = @At("HEAD"),
			argsOnly = true,
			ordinal = 0
	)
	private Consumer<ItemStack> vanillaplus$applyLuckAndOverload(Consumer<ItemStack> consumer, LootContext context) {
		if (consumer instanceof LootLuckScaler || consumer instanceof com.vanillaplus.expansion.CurseEcology) {
			return consumer;
		}

		ServerPlayer player = findPlayer(context);
		consumer = new com.vanillaplus.expansion.CurseEcology(consumer, context, player);
		// The multiplier may sit below 1 when bad luck is active (user ruling
		// 2026-08-30: every bad-luck source stacked bottoms out at half, see
		// LuckCalculator's floor); LuckManager subtracts UNLUCK levels and the
		// scaler shrinks whitelisted rolls accordingly.
		double luck = player != null ? LuckManager.getMultiplier(player) : 1.0;
		boolean doubled = isDoubledContainer(context);
		if (!doubled && luck == 1.0) {
			return consumer;
		}

		return new LootLuckScaler(consumer, luck, doubled ? 2.0 : 1.0, context.getLevel().getRandom());
	}

	/**
	 * Consumes the double-loot marker of an overload-refreshed container. The
	 * marker lives for exactly one open and only for the container it was
	 * written to.
	 */
	private static boolean isDoubledContainer(LootContext context) {
		if (context.hasParameter(LootContextParams.DAMAGE_SOURCE) || context.hasParameter(LootContextParams.BLOCK_STATE)) return false;
		Entity vehicle = com.vanillaplus.world.VehicleLootContext.CURRENT.get();
		if (vehicle != null) {
			boolean doubled = com.vanillaplus.util.EntityDataHelper.getBoolean(vehicle, "vp_double_loot", false);
			if (doubled) com.vanillaplus.util.EntityDataHelper.putBoolean(vehicle, "vp_double_loot", false);
			return doubled;
		}
		Vec3 origin = context.getOptionalParameter(LootContextParams.ORIGIN);
		if (origin == null) {
			return false;
		}

		ServerLevel level = context.getLevel();
		BlockPos pos = BlockPos.containing(origin);
		// A real chest roll's ORIGIN is exactly the container's block centre
		// (RandomizableContainer.unpackLootTable); a death drop's ORIGIN is the
		// dying entity's position, which for a mob standing on the chest lands
		// in the chest's block space. Only the exact centre may spend the
		// marker.
		if (!origin.equals(Vec3.atCenterOf(pos))) {
			return false;
		}
		OverloadResetData data = level.getDataStorage().computeIfAbsent(OverloadResetData.TYPE);
		if (!data.isPending(pos)) {
			return false;
		}

		// A kill at the same coordinates must not spend the chest's marker.
		if (!(level.getBlockEntity(pos) instanceof RandomizableContainer)) {
			return false;
		}

		data.consume(pos);
		return true;
	}

	private static ServerPlayer findPlayer(LootContext context) {
		Entity entity = context.getOptionalParameter(LootContextParams.THIS_ENTITY);
		if (entity instanceof ServerPlayer player) {
			return player;
		}

		Entity attacker = context.getOptionalParameter(LootContextParams.ATTACKING_ENTITY);
		if (attacker instanceof ServerPlayer player) {
			return player;
		}

		Entity lastDamage = context.getOptionalParameter(LootContextParams.LAST_DAMAGE_PLAYER);
		if (lastDamage instanceof ServerPlayer player) {
			return player;
		}

		return null;
	}
}
