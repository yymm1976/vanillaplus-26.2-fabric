package com.vanillaplus.mixin;

import com.vanillaplus.util.MenuClickCapture;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Exposes the acting player of a menu click to slot callbacks that vanilla
 * gives no player argument (P1-2, round-12 audit).
 *
 * <p>Every {@code Slot.mayPlace} call site in {@code AbstractContainerMenu}
 * lives inside {@code doClick} or the {@code quickMoveStack}/{@code
 * moveItemStackTo} chain it drives (26.2 bytecode: doClick plus its two
 * lambdas, quickMoveStack and moveItemStackTo all take or receive the
 * clicking {@code Player}), so a ThreadLocal captured at the head of
 * {@code doClick} covers the whole click path and a player-shaped answer is
 * available wherever the gate consults it. The value is cleared on every
 * return: the next click re-captures, and any stray read outside a click
 * sees null.
 *
 * <p>The ThreadLocal itself lives in {@link com.vanillaplus.util.MenuClickCapture}, a plain holder
 * class: the capture is written here but read by {@code UnkindAlchemyGate},
 * and neither side could reach a {@code @Unique} field on the other — a
 * shared static holder is the only channel both can see.
 */
@Mixin(AbstractContainerMenu.class)
public class MenuClickMixin {
	@Inject(method = "doClick(IILnet/minecraft/world/inventory/ContainerInput;Lnet/minecraft/world/entity/player/Player;)V",
			at = @At("HEAD"))
	private void vanillaplus$captureClicker(int slot, int button, ContainerInput input, Player player,
			CallbackInfo ci) {
		MenuClickCapture.set(player);
	}

	@Inject(method = "doClick(IILnet/minecraft/world/inventory/ContainerInput;Lnet/minecraft/world/entity/player/Player;)V",
			at = @At("RETURN"))
	private void vanillaplus$clearClicker(int slot, int button, ContainerInput input, Player player,
			CallbackInfo ci) {
		MenuClickCapture.clear();
	}
}
