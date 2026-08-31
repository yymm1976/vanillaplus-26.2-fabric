package com.vanillaplus.mixin;

import com.vanillaplus.util.CappedDataSlot;
import net.minecraft.world.inventory.DataSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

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
 * is {@code getfield cost}), so one redirect covers all paths;
 * {@code mayPickup} and {@code onTake} then read the already-clamped value,
 * and the client sync transmits it as-is.
 *
 * <p>{@code defaultRequire=1} makes the redirect fail startup if the call
 * sites ever vanish, so the wiring cannot silently rot.
 */
@Mixin(net.minecraft.world.inventory.AnvilMenu.class)
public abstract class AnvilMenuMixin {
	@Redirect(
			method = "createResult",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/DataSlot;set(I)V"))
	private void vanillaplus$capAnvilCost(DataSlot slot, int value) {
		slot.set(Math.min(value, CappedDataSlot.ANVIL_COST_CAP));
	}
}
