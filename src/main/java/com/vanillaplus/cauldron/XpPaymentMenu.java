package com.vanillaplus.cauldron;

import com.vanillaplus.archaeology.GrindstoneHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * The payment-source chooser of design 4.2: 洗涤与精准剥离 may be paid with
 * personal levels or with one explicitly selected, face-adjacent liquid
 * experience cauldron.
 *
 * <p>The menu holds no authority. Selecting an entry only asks the operation to
 * run again; the operation re-reads the permission, the held items, the chosen
 * cauldron's position, state and balance, and then spends exactly once.
 */
public class XpPaymentMenu extends AbstractContainerMenu {
	private final int action;
	private final long work;
	private final List<XpPaymentData.Option> options;
	private final net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension;
	private final net.minecraft.world.InteractionHand washHand;
	private final ItemStack washEquipment;

	public XpPaymentMenu(int containerId, Inventory inventory, XpPaymentData data) {
		this(containerId, inventory, data, net.minecraft.world.InteractionHand.MAIN_HAND);
	}

	public XpPaymentMenu(int containerId, Inventory inventory, XpPaymentData data,
			net.minecraft.world.InteractionHand washHand) {
		super(com.vanillaplus.fletching.ModMenus.XP_PAYMENT, containerId);
		this.action = data.action();
		this.work = data.work();
		this.options = data.options() == null ? List.of() : List.copyOf(data.options());
		this.dimension = inventory.player.level().dimension();
		this.washHand = washHand;
		this.washEquipment = inventory.player.getItemInHand(washHand).copy();
	}

	public List<XpPaymentData.Option> options() {
		return options;
	}

	public int action() {
		return action;
	}
	public BlockPos workPos() { return BlockPos.of(work); }

	@Override
	public boolean clickMenuButton(Player player, int index) {
		if (!(player instanceof ServerPlayer serverPlayer) || !stillValid(player)
				|| index < 0 || index >= options.size()) {
			return false;
		}
		XpPaymentData.Option option = options.get(index);
		BlockPos target = BlockPos.of(work);
		boolean done = switch (action) {
			case XpPaymentData.ACTION_WASH -> ItemStack.isSameItemSameComponents(washEquipment,
					serverPlayer.getItemInHand(washHand))
					&& CauldronHandler.performWash(serverPlayer, target, option, washHand);
			case XpPaymentData.ACTION_STRIP -> GrindstoneHandler.performStrip(serverPlayer, target, option);
			default -> false;
		};
		serverPlayer.closeContainer();
		return done;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean stillValid(Player player) {
		// The real validation happens in the operation itself, which re-reads the
		// world; a stale window must never be the thing that authorises a spend.
		BlockPos pos = BlockPos.of(work);
		return player.isAlive() && !player.isSpectator() && player.level().dimension().equals(dimension)
				&& player.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) <= 64
				&& player.level().getBlockState(pos).is(action == XpPaymentData.ACTION_WASH
						? net.minecraft.world.level.block.Blocks.WATER_CAULDRON : net.minecraft.world.level.block.Blocks.GRINDSTONE);
	}
}
