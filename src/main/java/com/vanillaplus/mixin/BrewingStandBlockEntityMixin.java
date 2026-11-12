package com.vanillaplus.mixin;

import com.vanillaplus.alchemy.UnkindAlchemyGate;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionBrewing;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Unkind alchemy gate for the hopper path: {@code canPlaceItem} is only
 * reached through {@code canPlaceItemThroughFace}, so it covers hoppers while
 * players are handled by {@link BrewingStandIngredientsSlotMixin}. This path
 * calls the automation entry point, which never consults the clicker capture
 * (P2-新1, round-13 audit) — a ThreadLocal leaked by a crashed menu click
 * cannot authorise a hopper, so automation can never launder an Ominous
 * Bottle past the advancement.
 *
 * <p>All ominous bottle grades brew. Ordinary distillates preserve the source
 * potion's actual duration, including long variants and duration components.
 * Extreme luck keeps its independently specified short duration.
 */
@Mixin(BrewingStandBlockEntity.class)
public class BrewingStandBlockEntityMixin {
	@Inject(method = "canPlaceItem", at = @At("HEAD"), cancellable = true)
	private void vanillaplus$gateOminousBottle(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		if (!stack.is(Items.OMINOUS_BOTTLE)) {
			return;
		}

		BrewingStandBlockEntity self = (BrewingStandBlockEntity) (Object) this;
		if (!UnkindAlchemyGate.allowsOminousBottleFromAutomation(self.getLevel())) {
			cir.setReturnValue(false);
		}
	}

	@WrapOperation(method = "doBrew", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/alchemy/PotionBrewing;mix(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;"))
	private static ItemStack vanillaplus$scaleConvertedPotion(PotionBrewing brewing, ItemStack ingredient,
			ItemStack input, Operation<ItemStack> original, net.minecraft.world.level.Level level,
			net.minecraft.core.BlockPos pos, net.minecraft.core.NonNullList<ItemStack> items) {
		boolean converts = ingredient.is(Items.OMINOUS_BOTTLE) && brewing.hasMix(input, ingredient);
		ItemStack result = original.call(brewing, ingredient, input);
		if (converts && result != input && level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
			// 另一种药效 (design 3.5): the record belongs to the player who really
			// put the bottle in, not to whoever is standing next to the stand.
			com.vanillaplus.knowledge.KnowledgeProgress.recordBrew(serverLevel, pos);
		}
		if (converts && result != input) {
			var contents = input.get(DataComponents.POTION_CONTENTS);
			boolean extreme = contents != null && contents.potion().map(p -> p.is(net.minecraft.world.item.alchemy.Potions.LUCK)).orElse(false);
			if (!extreme && contents != null) {
				int duration = 0;
				for (var effect : contents.getAllEffects()) duration = Math.max(duration, effect.getDuration());
				if (duration > 0) result.set(DataComponents.POTION_DURATION_SCALE,
						duration / 3600.0f * input.getOrDefault(DataComponents.POTION_DURATION_SCALE, 1.0f));
			}
		}
		return result;
	}
}
