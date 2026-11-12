package com.vanillaplus.fletching;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

/**
 * Opens the fletching table's own UI on right-click (blueprint 7.2,
 * round-15: vanilla's fletching table has no screen — this mod gives it the
 * arrow bench one; the crafting table keeps working for everything else).
 *
 * <p>Server-side open only: {@code openMenu} sends the menu id and the
 * opening payload (the resolved recipe list), and the client maps the menu
 * type to {@code FletchingScreen}.
 */
public final class FletchingTableHandler {
	private FletchingTableHandler() {
	}

	public static void init() {
		// Touch the menu type now, not at first open: the built-in registry
		// freeze happens during server start-up, after mod entrypoints.
		var menuType = com.vanillaplus.fletching.ModMenus.FLETCHING;
		UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
			if (player.isSpectator() || player.isShiftKeyDown() || world.isClientSide()
					|| !world.getBlockState(hitResult.getBlockPos()).is(Blocks.FLETCHING_TABLE)) {
				return InteractionResult.PASS;
			}
			if (!(player instanceof ServerPlayer serverPlayer)) {
				return InteractionResult.PASS;
			}
			var entries = FletchingRecipes.resolveEntries(world.getServer().getRecipeManager());
			var outputs = entries.stream().map(FletchingRecipes.Entry::output).toList();
			var access = net.minecraft.world.inventory.ContainerLevelAccess.create(world, hitResult.getBlockPos());
			MenuProvider provider = new ExtendedMenuProvider<java.util.List<ItemStack>>() {
				@Override
				public net.minecraft.world.inventory.AbstractContainerMenu createMenu(int id,
						net.minecraft.world.entity.player.Inventory inventory,
						net.minecraft.world.entity.player.Player player) {
					return new FletchingMenu(id, inventory, entries, access);
				}

				@Override
				public java.util.List<ItemStack> getScreenOpeningData(ServerPlayer who) {
					return outputs;
				}

				@Override
				public Component getDisplayName() {
					return Component.translatable("block.minecraft.fletching_table");
				}
			};
			serverPlayer.openMenu(provider);
			return InteractionResult.SUCCESS;
		});
	}
}
