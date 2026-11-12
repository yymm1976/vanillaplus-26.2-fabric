package com.vanillaplus.expansion;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import java.util.List;

/** Voluntary input submission and recipient selection; all actions are server-owned. */
public class CoopMenu extends AbstractContainerMenu {
	private final List<String> options;
	public CoopMenu(int id, Inventory inventory, List<String> options) {
		super(com.vanillaplus.fletching.ModMenus.COOP, id);
		this.options = List.copyOf(options);
	}
	public List<String> options() { return options; }
	public static void open(ServerPlayer player) {
		List<String> options = CoopProject.get(player.level().getServer()).options(player);
		player.openMenu(new ExtendedMenuProvider<List<String>>() {
			@Override public List<String> getScreenOpeningData(ServerPlayer who) { return options; }
			@Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player who) { return new CoopMenu(id, inventory, options); }
			@Override public Component getDisplayName() { return Component.translatable("vanillaplus.coop.title"); }
		});
	}
	@Override public boolean clickMenuButton(Player player, int index) {
		if (!(player instanceof ServerPlayer server) || !stillValid(player) || index < 0 || index >= options.size()) return false;
		boolean changed = CoopProject.get(server.level().getServer()).act(server, options.get(index));
		if (changed) open(server);
		return changed;
	}
	@Override public boolean stillValid(Player player) { return player.isAlive() && !player.isSpectator(); }
	@Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
}
