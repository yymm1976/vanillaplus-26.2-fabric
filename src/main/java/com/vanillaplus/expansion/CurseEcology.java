package com.vanillaplus.expansion;

import com.vanillaplus.config.VanillaPlusConfig;
import com.vanillaplus.crisis.CrisisManager;
import com.vanillaplus.luck.LuckManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import java.util.function.Consumer;

public record CurseEcology(Consumer<ItemStack> output, LootContext context, ServerPlayer player) implements Consumer<ItemStack> {
	public static double probability(double crisis, double luck) {
		return Math.min(VanillaPlusConfig.curseMaxChance, VanillaPlusConfig.curseBaseChance
				+ Math.max(0, crisis) * VanillaPlusConfig.curseCrisisSlope + Math.max(0, luck) * VanillaPlusConfig.curseLuckSlope);
	}
	@Override public void accept(ItemStack stack) {
		Vec3 origin = context.getOptionalParameter(LootContextParams.ORIGIN);
		boolean chest = !context.hasParameter(LootContextParams.DAMAGE_SOURCE) && !context.hasParameter(LootContextParams.BLOCK_STATE)
				&& (com.vanillaplus.world.VehicleLootContext.CURRENT.get() != null
						|| origin != null && origin.equals(Vec3.atCenterOf(BlockPos.containing(origin)))
				&& context.getLevel().getBlockEntity(BlockPos.containing(origin)) instanceof RandomizableContainer);
		if (chest && stack.isDamageableItem() && !stack.getEnchantments().isEmpty()
				&& context.getLevel().getRandom().nextDouble() < probability(CrisisManager.get(), player == null ? context.getLuck() : LuckManager.getLuckLevel(player))) {
			var registry = context.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
			var binding = registry.getOrThrow(Enchantments.BINDING_CURSE);
			var vanishing = registry.getOrThrow(Enchantments.VANISHING_CURSE);
			var curse = binding.value().canEnchant(stack) && context.getLevel().getRandom().nextBoolean() ? binding : vanishing;
			if (curse.value().canEnchant(stack)) {
				var changed = new ItemEnchantments.Mutable(stack.getEnchantments()); changed.set(curse, 1);
				stack.set(DataComponents.ENCHANTMENTS, changed.toImmutable());
			}
		}
		output.accept(stack);
	}
}
