package com.vanillaplus.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.vanillaplus.item.ModItems;
import com.vanillaplus.knowledge.KnowledgeIds;
import com.vanillaplus.knowledge.KnowledgeManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Reforging (blueprint 5.1): broken equipment in the base slot and one matching
 * repair material in the addition slot restore a single durability point and
 * clear the broken component. The ordinary route leaves the template slot empty.
 *
 * <p>The two VanillaPlus sherds are an optional compatibility route: the
 * template slot only accepts items some smithing recipe names, so the
 * placeholder {@code smithing_trim} recipes exist only to widen that property
 * set. Whenever a sherd occupies the slot this mixin owns the result completely
 * — including the empty result — so a placeholder can never assemble a real
 * trim, and {@code onTake} leaves the sherd in its slot: it is a route, not a
 * material.
 *
 * <p>An empty template is never hijacked unless the take really is a reforge
 * (broken base plus its own repair material), so genuine recipes that need no
 * template — the 沉重之盾 shield + heavy core transform — still resolve through
 * vanilla, even against a broken shield.
 *
 * <p>It also owns the 沉重之盾 gate of design 3.5: a heavy core only forges a
 * bulwark shield once the core was really obtained. Without the knowledge the
 * result slot is simply empty — nothing is taken and no reason is printed
 * (user ruling A5).
 */
@Mixin(SmithingMenu.class)
public abstract class SmithingMenuMixin {
	/**
	 * True only while vanilla's {@code onTake} body is consuming the slots of a
	 * reforge. It is decided from a snapshot of the input slots taken before the
	 * vanilla body runs — never from {@code createResult}, which re-runs during
	 * the take and would overwrite the answer — and restored in a finally so a
	 * thrown take can never leak it into a later trim or upgrade.
	 */
	@Unique private boolean vanillaplus$reforgeTake;

	@Inject(method = "createResult", at = @At("HEAD"), cancellable = true)
	private void vanillaplus$reforgeBrokenEquipment(CallbackInfo ci) {
		Container inputs = ((ItemCombinerMenuAccessor) this).getInputSlots();
		ItemStack template = inputs.getItem(SmithingMenu.TEMPLATE_SLOT);
		ItemStack base = inputs.getItem(SmithingMenu.BASE_SLOT);
		ItemStack addition = inputs.getItem(SmithingMenu.ADDITIONAL_SLOT);
		boolean reforge = base.isBroken() && !addition.isEmpty() && base.isValidRepairItem(addition);
		boolean sherdTemplate = template.is(ModItems.CAULDRON_FLAME_SHERD)
				|| template.is(ModItems.SWORD_BOOK_SHERD);
		if (!sherdTemplate && (!template.isEmpty() || !reforge)) {
			// 空模板只在确实是重铸时接管，其余交回原版：让不带模板的真实配方（例如
			// 普通盾 + 沉重核心）在损坏基础件上照样能查到，没有匹配就是正常空结果。
			return;
		}

		ItemStack result = ItemStack.EMPTY;
		if (reforge) {
			result = base.copy();
			result.setDamageValue(Math.max(0, result.getMaxDamage() - 1));
		}

		ResultContainer outputs = ((ItemCombinerMenuAccessor) this).getResultSlots();
		outputs.setRecipeUsed(null);
		outputs.setItem(0, result);
		ci.cancel();
	}

	@Inject(method = "createResult", at = @At("TAIL"))
	private void vanillaplus$gateNewBulwark(CallbackInfo ci) {
		var menu = (ItemCombinerMenuAccessor) this;
		var outputs = menu.getResultSlots();
		if (outputs.getItem(0).is(ModItems.BULWARK_SHIELD)
				&& !(menu.vanillaplus$player() instanceof ServerPlayer player
						&& KnowledgeManager.hasPermission(player, KnowledgeIds.PERM_BULWARK))) {
			outputs.setItem(0, ItemStack.EMPTY);
		}
	}

	@WrapMethod(method = "onTake")
	private void vanillaplus$markReforgeTake(Player player, ItemStack stack, Operation<Void> original) {
		boolean previous = vanillaplus$reforgeTake;
		vanillaplus$reforgeTake = vanillaplus$isReforgeTake();
		try {
			original.call(player, stack);
		} finally {
			vanillaplus$reforgeTake = previous;
		}
	}

	@WrapOperation(method = "onTake", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/inventory/SmithingMenu;shrinkStackInSlot(I)V"))
	private void vanillaplus$preserveTemplateOnReforge(SmithingMenu menu, int slot, Operation<Void> original) {
		// 重塑只消耗损坏装备与 1 份修理材料：模板槽里可选的陶片不能被原版 onTake 收走。
		// 真正的纹饰/下界升级走同一个 onTake，但那时本标志为 false，三格照常消耗。
		if (vanillaplus$reforgeTake && slot == SmithingMenu.TEMPLATE_SLOT) {
			return;
		}
		original.call(menu, slot);
	}

	/**
	 * Mirrors the reforge result condition of {@code createResult}: the template
	 * is empty or one of the two VanillaPlus sherds, the base is broken and the
	 * addition is its own repair material.
	 */
	@Unique private boolean vanillaplus$isReforgeTake() {
		Container inputs = ((ItemCombinerMenuAccessor) this).getInputSlots();
		ItemStack template = inputs.getItem(SmithingMenu.TEMPLATE_SLOT);
		if (!template.isEmpty() && !template.is(ModItems.CAULDRON_FLAME_SHERD)
				&& !template.is(ModItems.SWORD_BOOK_SHERD)) {
			return false;
		}
		ItemStack base = inputs.getItem(SmithingMenu.BASE_SLOT);
		ItemStack addition = inputs.getItem(SmithingMenu.ADDITIONAL_SLOT);
		return base.isBroken() && !addition.isEmpty() && base.isValidRepairItem(addition);
	}
}
