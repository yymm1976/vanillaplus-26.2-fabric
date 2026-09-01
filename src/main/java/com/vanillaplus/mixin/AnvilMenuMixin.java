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
	@WrapOperation(
			method = "createResult",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/DataSlot;set(I)V"),
			require = 1)
	private void vanillaplus$capAnvilCost(DataSlot instance, int value, Operation<Void> original) {
		original.call(instance, Math.min(value, CappedDataSlot.ANVIL_COST_CAP));
	}
}
