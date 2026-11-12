package com.vanillaplus.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.vanillaplus.util.CappedDataSlot;
import net.minecraft.world.inventory.DataSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Anvil XP cost cap (blueprint 5.2, ruling 2026-08-31): every path through the
 * anvil — material repair, enchantment merge and rename — costs at most 5
 * levels; the exponential cumulative penalty is abolished.
 *
 * <p>The cap clamps every {@code cost.set} inside {@code createResult} at the
 * write point. An after-the-fact trim cannot work: vanilla's createResult
 * checks {@code cost >= 40} mid-method and clears the result slot on "Too
 * expensive" (26.2 bytecode: three {@code bipush 40} sites), which would show
 * a 5-level price on a missing item. All seven {@code DataSlot.set} call sites
 * in createResult write to the menu's own cost slot (bytecode: every receiver
 * is {@code getfield cost}), so one wrap covers all paths;
 * {@code mayPickup} and {@code onTake} then read the already-clamped value,
 * and the client sync transmits it as-is.
 *
 * <p>{@link WrapOperation} instead of {@code @Redirect} (P0-5, round-12
 * audit): a redirect claims the call sites exclusively and hard-conflicts
 * with any other mod touching them, while a wrap composes and still calls the
 * original {@code set} with the clamped value. The explicit {@code require = 1}
 * keeps the cap load-bearing — a silently missing wrap would bring the
 * "Too expensive" prices back.
 */
@Mixin(net.minecraft.world.inventory.AnvilMenu.class)
public abstract class AnvilMenuMixin {
	@org.spongepowered.asm.mixin.Shadow private DataSlot cost;
	@org.spongepowered.asm.mixin.Unique private boolean vp$artisan;
	@org.spongepowered.asm.mixin.injection.Inject(method = "createResult", at = @At("RETURN"))
	private void artisanRepair(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		var menu = (ItemCombinerMenuAccessor) this;
		var base = menu.getInputSlots().getItem(0);
		var output = menu.getResultSlots().getItem(0);
		if (!output.isEmpty()) output.set(net.minecraft.core.component.DataComponents.REPAIR_COST, 0);
		vp$artisan = !base.isEmpty() && base.isDamageableItem() && !output.isEmpty()
				&& output.getDamageValue() < base.getDamageValue()
				&& menu.vanillaplus$access().evaluate(com.vanillaplus.expansion.SettlementEcology::artisanAt, false);
		if (vp$artisan && cost.get() > 0) cost.set(Math.max(1, (cost.get() + 1) / 2));
	}

	/**
	 * 熟悉的村庄 (design 3.4): 使用过工匠修补. {@code vp$artisan} was decided by
	 * {@code createResult}, so reading it as the item is taken records a repair
	 * an artisan really performed — not merely standing near an anvil.
	 */
	@org.spongepowered.asm.mixin.injection.Inject(method = "onTake", at = @At("HEAD"))
	private void vanillaplus$recordArtisanRepair(net.minecraft.world.entity.player.Player player,
			net.minecraft.world.item.ItemStack stack,
			org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		if (vp$artisan && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
			com.vanillaplus.knowledge.KnowledgeManager.record(serverPlayer,
					com.vanillaplus.knowledge.KnowledgeIds.EVENT_ARTISAN_REPAIR);
		}
	}

	@org.spongepowered.asm.mixin.Unique private boolean vp$takingArtisan;
	@com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod(method = "onTake")
	private void takeArtisan(net.minecraft.world.entity.player.Player player, net.minecraft.world.item.ItemStack stack, Operation<Void> original) {
		vp$takingArtisan = vp$artisan;
		try { original.call(player, stack); } finally { vp$takingArtisan = false; }
	}
	@WrapOperation(method = "onTake", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/inventory/ContainerLevelAccess;execute(Ljava/util/function/BiConsumer;)V"))
	private void preserveAnvil(net.minecraft.world.inventory.ContainerLevelAccess access,
			java.util.function.BiConsumer<net.minecraft.world.level.Level, net.minecraft.core.BlockPos> action, Operation<Void> original) {
		if (vp$takingArtisan) original.call(access, (java.util.function.BiConsumer<net.minecraft.world.level.Level, net.minecraft.core.BlockPos>)
				(level, pos) -> level.levelEvent(1030, pos, 0));
		else original.call(access, action);
	}
	@WrapOperation(
			method = "createResult",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/DataSlot;set(I)V"),
			require = 1)
	private void vanillaplus$capAnvilCost(DataSlot instance, int value, Operation<Void> original) {
		original.call(instance, Math.min(value, CappedDataSlot.ANVIL_COST_CAP));
	}
}
