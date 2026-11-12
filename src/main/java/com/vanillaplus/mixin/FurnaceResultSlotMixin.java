package com.vanillaplus.mixin;

import com.vanillaplus.knowledge.KnowledgeIds;
import com.vanillaplus.knowledge.KnowledgeManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.FurnaceResultSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 炉火与水 (design 3.3): "亲自从普通熔炼中取出铁锭". Taking the result out of a
 * furnace or blast furnace is the only place that can credit it — having an
 * iron ingot in the inventory must not, which is exactly what design 6.3 warns
 * about. {@code onTake} is the single funnel for taking a smelting result, so a
 * shift-click, a drag and a single click are all covered once.
 */
@Mixin(FurnaceResultSlot.class)
public class FurnaceResultSlotMixin {
	@Shadow @Final private Player player;
	@Shadow private int removeCount;
	@Inject(method = "checkTakeAchievements", at = @At("HEAD"))
	private void vanillaplus$recordIronSmelt(ItemStack stack, CallbackInfo ci) {
		if (removeCount > 0 && player instanceof ServerPlayer serverPlayer && stack.is(Items.IRON_INGOT)) {
			KnowledgeManager.record(serverPlayer, KnowledgeIds.EVENT_SMELT_IRON_TAKEN);
		}
	}

	/**
	 * 除 shift 取出外，单点、数字键换手与 Q 抛出都经由 {@code onTake}（数字键换手不做
	 * {@code remove}，Q 抛走在 {@code safeTake} 里同样落到 {@code onTake}），所以在此
	 * 补记一次；shift 取出的 {@code removeCount} 捕获保留在上面。只看真正交出的非空
	 * 铁锭，浏览熔炉、自动化与"背包里有铁锭"都不会触发，事件本身幂等。
	 */
	@Inject(method = "onTake", at = @At("HEAD"))
	private void vanillaplus$recordIronTake(Player who, ItemStack stack, CallbackInfo ci) {
		if (who instanceof ServerPlayer serverPlayer && stack.is(Items.IRON_INGOT)) {
			KnowledgeManager.record(serverPlayer, KnowledgeIds.EVENT_SMELT_IRON_TAKEN);
		}
	}
}
