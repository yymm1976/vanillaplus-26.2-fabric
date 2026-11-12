package com.vanillaplus.mixin;

import com.vanillaplus.archaeology.PrecisionStripAccess;
import com.vanillaplus.cauldron.CauldronHandler;
import com.vanillaplus.cauldron.LiquidXp;
import com.vanillaplus.cauldron.XpPaymentData;
import com.vanillaplus.knowledge.KnowledgeIds;
import com.vanillaplus.knowledge.KnowledgeManager;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The vanilla input and result slots carry precise stripping and its explicit payment choice. */
@Mixin(GrindstoneMenu.class)
public abstract class GrindstoneMenuMixin extends AbstractContainerMenu implements PrecisionStripAccess {
	@Shadow @Final private Container resultSlots;
	@Shadow @Final private Container repairSlots;
	@Shadow @Final private ContainerLevelAccess access;
	@Shadow private void createResult() { throw new AssertionError(); }
	@Unique private Player vanillaplus$owner;
	@Unique private DataSlot vanillaplus$unlocked;
	@Unique private DataSlot vanillaplus$sources;
	@Unique private DataSlot vanillaplus$selected;
	protected GrindstoneMenuMixin(int id) { super(MenuType.GRINDSTONE, id); }

	@Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V", at = @At("RETURN"))
	private void initStrip(int id, Inventory inventory, ContainerLevelAccess access, CallbackInfo ci) {
		vanillaplus$owner = inventory.player;
		vanillaplus$unlocked = addDataSlot(DataSlot.standalone());
		vanillaplus$sources = addDataSlot(DataSlot.standalone());
		vanillaplus$selected = addDataSlot(DataSlot.standalone());
		vanillaplus$refresh();
	}
	@Unique private void vanillaplus$refresh() {
		if (!(vanillaplus$owner instanceof ServerPlayer player) || vanillaplus$unlocked == null) return;
		vanillaplus$unlocked.set(KnowledgeManager.hasPermission(player, KnowledgeIds.PERM_GRINDSTONE_STRIP) ? 1 : 0);
		access.execute((level, pos) -> {
			int mask = 1; // Personal levels are always an explicit option, even when insufficient.
			if (level instanceof ServerLevel server) {
				for (int i = 0; i < Direction.values().length; i++) {
					if (LiquidXp.isHolding(server, pos.relative(Direction.values()[i]))) mask |= 1 << (i + 1);
				}
			}
			vanillaplus$sources.set(mask);
		});
	}
	@Inject(method = "createResult", at = @At("HEAD"), cancellable = true)
	private void stripResult(CallbackInfo ci) {
		vanillaplus$refresh();
		if (!vanillaplus$isStripRecipe()) return;
		ItemStack output = ItemStack.EMPTY;
		if (vanillaplus$stripUnlocked() && (!(vanillaplus$owner instanceof ServerPlayer) || vanillaplus$canTakeStrip(vanillaplus$owner))) {
			var enchants = vanillaplus$equipment().getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
			var first = enchants.entrySet().iterator().next();
			var stored = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
			stored.set(first.getKey(), first.getIntValue());
			output = new ItemStack(Items.ENCHANTED_BOOK);
			output.set(DataComponents.STORED_ENCHANTMENTS, stored.toImmutable());
		}
		resultSlots.setItem(0, output);
		ci.cancel();
	}
	@Override public boolean clickMenuButton(Player player, int button) {
		if (button < 100 || button > 106 || player != vanillaplus$owner || !stillValid(player)) return false;
		vanillaplus$refresh();
		int selected = button - 100;
		if ((vanillaplus$sourceMask() & (1 << selected)) == 0) return false;
		vanillaplus$selected.set(selected);
		createResult(); broadcastChanges(); return true;
	}
	@Override public void broadcastChanges() {
		if (vanillaplus$owner instanceof ServerPlayer) { vanillaplus$refresh(); if (vanillaplus$isStripRecipe()) createResult(); }
		super.broadcastChanges();
	}
	@Unique private ItemStack vanillaplus$equipment() {
		ItemStack a = repairSlots.getItem(0), b = repairSlots.getItem(1);
		return a.is(Items.BOOK) ? b : a;
	}
	@Override public boolean vanillaplus$isStripRecipe() {
		ItemStack a = repairSlots.getItem(0), b = repairSlots.getItem(1);
		return (a.is(Items.BOOK) ^ b.is(Items.BOOK)) && !vanillaplus$equipment().isEmpty()
				&& !vanillaplus$equipment().getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).isEmpty();
	}
	@Override public boolean vanillaplus$stripUnlocked() { return vanillaplus$unlocked != null && vanillaplus$unlocked.get() != 0; }
	@Override public int vanillaplus$sourceMask() { return vanillaplus$sources == null ? 1 : vanillaplus$sources.get(); }
	@Override public int vanillaplus$selectedSource() { return vanillaplus$selected == null ? 0 : vanillaplus$selected.get(); }
	@Unique private XpPaymentData.Option vanillaplus$source(net.minecraft.core.BlockPos pos) {
		int selected = vanillaplus$selectedSource();
		return selected == 0 ? new XpPaymentData.Option(true, 0L, CauldronHandler.STRIP_LEVELS)
				: new XpPaymentData.Option(false, pos.relative(Direction.values()[selected - 1]).asLong(), CauldronHandler.STRIP_POINTS);
	}
	@Override public boolean vanillaplus$canTakeStrip(Player who) {
		if (!(who instanceof ServerPlayer player)) return vanillaplus$stripUnlocked();
		return vanillaplus$isStripRecipe() && player == vanillaplus$owner && stillValid(player)
				&& KnowledgeManager.hasPermission(player, KnowledgeIds.PERM_GRINDSTONE_STRIP)
				&& access.evaluate((level, pos) -> CauldronHandler.sourceAvailable(player, pos, vanillaplus$source(pos)), false);
	}
	@Override public void vanillaplus$takeStrip(Player who) {
		if (!(who instanceof ServerPlayer player) || !vanillaplus$canTakeStrip(who)) return;
		access.execute((level, pos) -> {
			if (!CauldronHandler.chargeSource(player, pos, vanillaplus$source(pos))) return;
			repairSlots.getItem(0).shrink(1); repairSlots.getItem(1).shrink(1);
			repairSlots.setChanged();
			level.levelEvent(1042, pos, 0);
			KnowledgeManager.record(player, KnowledgeIds.EVENT_STRIP_FIRST);
		});
	}
}
