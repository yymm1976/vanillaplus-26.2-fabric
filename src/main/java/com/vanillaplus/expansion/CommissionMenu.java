package com.vanillaplus.expansion;

import com.vanillaplus.knowledge.KnowledgeIds;
import com.vanillaplus.knowledge.KnowledgeManager;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import java.util.ArrayList;
import java.util.List;

public class CommissionMenu extends AbstractContainerMenu {
	private final List<Long> barrels;
	private final Villager master;
	public CommissionMenu(int id, Inventory inventory, List<Long> barrels) { this(id, inventory, barrels, null); }
	private CommissionMenu(int id, Inventory inventory, List<Long> barrels, Villager master) {
		super(com.vanillaplus.fletching.ModMenus.COMMISSION, id); this.barrels = List.copyOf(barrels); this.master = master;
	}
	public List<Long> barrels() { return barrels; }
	public static boolean open(ServerPlayer player, Villager master) {
		var job = master.getBrain().getMemory(MemoryModuleType.JOB_SITE);
		if (job.isEmpty() || !job.get().dimension().equals(player.level().dimension())) return false;
		List<Long> barrels = new ArrayList<>();
		for (Direction direction : Direction.values()) {
			BlockPos pos = job.get().pos().relative(direction);
			if (player.level().getBlockEntity(pos) instanceof BarrelBlockEntity) barrels.add(pos.asLong());
		}
		if (barrels.isEmpty()) return false;
		player.openMenu(new ExtendedMenuProvider<List<Long>>() {
			@Override public List<Long> getScreenOpeningData(ServerPlayer who) { return barrels; }
			@Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player who) { return new CommissionMenu(id, inventory, barrels, master); }
			@Override public Component getDisplayName() { return Component.translatable("vanillaplus.commission.title"); }
		});
		return true;
	}
	@Override public boolean clickMenuButton(Player player, int index) {
		if (!(player instanceof ServerPlayer server) || !stillValid(player) || index < 0 || index >= barrels.size()) return false;
		String profession = master.getVillagerData().profession().unwrapKey().orElseThrow().identifier().getPath();
		if (!KnowledgeManager.hasPermission(server, KnowledgeIds.masterContact(profession))) return false;
		BlockPos pos = BlockPos.of(barrels.get(index));
		var job = master.getBrain().getMemory(MemoryModuleType.JOB_SITE);
		if (job.isEmpty() || !job.get().dimension().equals(server.level().dimension())
				|| !SettlementEcology.validJob((ServerLevel) server.level(), master, job.get().pos())
				|| job.get().pos().distManhattan(pos) != 1
				|| !(server.level().getBlockEntity(pos) instanceof BarrelBlockEntity)) return false;
		var data = EcologyData.get((ServerLevel) server.level());
		var customer = new net.minecraft.nbt.CompoundTag();
		customer.putString("player", server.getUUID().toString()); customer.putString("master", master.getUUID().toString());
		customer.putString("profession", profession);
		if (!data.values.contains("order_" + pos.asLong())) { data.values.put("customer_" + pos.asLong(), customer); data.setDirty(); }
		server.closeContainer(); return true;
	}
	@Override public boolean stillValid(Player player) {
		return player.isAlive() && !player.isSpectator() && (master == null || master.isAlive() && !master.isBaby()
				&& master.getVillagerData().level() >= 5 && master.level() == player.level() && player.distanceToSqr(master) <= 64);
	}
	@Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
}
