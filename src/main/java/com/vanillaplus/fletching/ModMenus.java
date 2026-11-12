package com.vanillaplus.fletching;

import com.vanillaplus.VanillaPlusMod;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Registers the fletching table's menu type (blueprint 7.2, round-15).
 *
 * <p>Fabric's {@code ExtendedMenuType} is the sanctioned 26.2 path: vanilla's
 * {@code MenuType} constructor is private, and the extended type additionally
 * ships the per-open payload — the resolved recipe list the server computed —
 * through a data-aware codec, so the client screen renders without guessing.
 */
public final class ModMenus {
	public static final ExtendedMenuType<com.vanillaplus.expansion.CommissionMenu, List<Long>> COMMISSION = Registry.register(
			BuiltInRegistries.MENU, net.minecraft.resources.ResourceKey.create(Registries.MENU, VanillaPlusMod.id("commission")),
			new ExtendedMenuType<>(com.vanillaplus.expansion.CommissionMenu::new,
					ByteBufCodecs.collection(ArrayList::new, ByteBufCodecs.VAR_LONG)));
	public static final ExtendedMenuType<com.vanillaplus.expansion.CoopMenu, List<String>> COOP = Registry.register(
			BuiltInRegistries.MENU, net.minecraft.resources.ResourceKey.create(Registries.MENU, VanillaPlusMod.id("coop")),
			new ExtendedMenuType<>(com.vanillaplus.expansion.CoopMenu::new,
					ByteBufCodecs.collection(ArrayList::new, ByteBufCodecs.STRING_UTF8)));
	private ModMenus() {
	}

	/** The opening payload: resolved outputs, in {@link FletchingCatalog} order. */
	static final StreamCodec<RegistryFriendlyByteBuf, List<ItemStack>> OPENING_DATA =
			ByteBufCodecs.collection(ArrayList::new, ItemStack.STREAM_CODEC);

	/**
	 * The liquid-experience payment chooser (design 4.2). Shares this registry
	 * class because 26.2 keeps every mod menu type in one place.
	 */
	public static final ExtendedMenuType<com.vanillaplus.cauldron.XpPaymentMenu, com.vanillaplus.cauldron.XpPaymentData> XP_PAYMENT =
			Registry.register(
					BuiltInRegistries.MENU,
					net.minecraft.resources.ResourceKey.create(Registries.MENU, VanillaPlusMod.id("xp_payment")),
					new ExtendedMenuType<>(
							(containerId, inventory, data) -> new com.vanillaplus.cauldron.XpPaymentMenu(containerId, inventory, data),
							com.vanillaplus.cauldron.XpPaymentData.STREAM_CODEC));

	/** The goat horn ritual chooser (design 5). */
	public static final ExtendedMenuType<com.vanillaplus.world.RitualMenu, com.vanillaplus.world.RitualData> RITUAL =
			Registry.register(
					BuiltInRegistries.MENU,
					net.minecraft.resources.ResourceKey.create(Registries.MENU, VanillaPlusMod.id("ritual")),
					new ExtendedMenuType<>(
							(containerId, inventory, data) -> new com.vanillaplus.world.RitualMenu(containerId, inventory, data),
							com.vanillaplus.world.RitualData.STREAM_CODEC));

	public static final ExtendedMenuType<FletchingMenu, List<ItemStack>> FLETCHING = Registry.register(
			BuiltInRegistries.MENU,
			net.minecraft.resources.ResourceKey.create(Registries.MENU, VanillaPlusMod.id("fletching")),
			new ExtendedMenuType<>(
					(containerId, inventory, outputs) -> new FletchingMenu(containerId, inventory, outputs),
					OPENING_DATA));

}
