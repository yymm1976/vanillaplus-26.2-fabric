package com.vanillaplus.fletching;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * The fletching table's menu (blueprint 7.2, round-15: arrows are made in
 * the fletching table's own UI, not the crafting table's grid). A slotless
 * recipe list: clicking an entry sends a button packet, and the server
 * assembles that catalogue recipe straight out of the player inventory.
 *
 * <p>The client copy exists only to render the list — the opening data carries
 * the resolved outputs once, and every craft resolves live on the server, so
 * a data pack changing a recipe is honoured on the next click without a sync.
 */
public class FletchingMenu extends AbstractContainerMenu {
	private final List<ItemStack> outputs;
	private final List<FletchingRecipes.Entry> entries;
	private final ContainerLevelAccess access;

	/** Empty client view; server menus must supply entries and a workbench location. */
	public FletchingMenu(int containerId, Inventory inventory) {
		this(containerId, inventory, List.of());
	}

	public FletchingMenu(int containerId, Inventory inventory, List<ItemStack> outputs) {
		super(ModMenus.FLETCHING, containerId);
		this.outputs = outputs == null ? List.of() : List.copyOf(outputs);
		this.entries = List.of();
		this.access = ContainerLevelAccess.NULL;
	}

	public FletchingMenu(int containerId, Inventory inventory, List<FletchingRecipes.Entry> entries,
			ContainerLevelAccess access) {
		super(ModMenus.FLETCHING, containerId);
		this.entries = List.copyOf(entries);
		this.outputs = entries.stream().map(FletchingRecipes.Entry::output).toList();
		this.access = access;
	}

	public List<ItemStack> outputs() {
		return outputs;
	}

	@Override
	public boolean clickMenuButton(Player player, int index) {
		if (!(player instanceof net.minecraft.server.level.ServerPlayer serverPlayer)
				|| !stillValid(player) || index < 0 || index >= entries.size()) {
			return false;
		}
		return FletchingRecipes.craft(serverPlayer, entries.get(index).key());
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		// No slots exist, so shift-clicking can never reach this.
		return ItemStack.EMPTY;
	}

	@Override
	public boolean stillValid(Player player) {
		return access.evaluate((level, pos) -> player.level() == level, true)
				&& stillValid(access, player, Blocks.FLETCHING_TABLE);
	}
}
