package com.vanillaplus.mixin;

import com.vanillaplus.tag.ModItemTags;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Consumer;

/**
 * Broken equipment lifecycle (blueprint 5.1): equipment does not disappear at
 * zero durability, it stays at maximum damage.
 *
 * <p>The zeroed stats and the “broken” marker are vanilla 26.2 behaviour:
 * {@link ItemStack#isBroken()} reports damage == maxDamage, and
 * {@code LivingEntity#collectEquipmentChanges} skips attribute modifiers for
 * broken stacks. Only the survival of the stack is a new rule, so
 * {@code vanillaplus:broken} is deliberately not a data component — a second
 * copy of the state would desync from anvil repairs.
 */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
	@Inject(
			method = "applyDamage(ILnet/minecraft/server/level/ServerPlayer;Ljava/util/function/Consumer;)V",
			at = @At("HEAD"),
			cancellable = true
	)
	private void vanillaplus$keepBrokenEquipment(int newDamage, ServerPlayer player, Consumer<Item> onBroken, CallbackInfo ci) {
		ItemStack self = (ItemStack) (Object) this;
		if (!self.isDamageableItem() || !self.is(ModItemTags.EQUIPMENT) || newDamage < self.getMaxDamage()) {
			return;
		}

		if (player != null) {
			CriteriaTriggers.ITEM_DURABILITY_CHANGED.trigger(player, self, self.getMaxDamage());
		}
		self.setDamageValue(self.getMaxDamage());
		ci.cancel();
	}
}
