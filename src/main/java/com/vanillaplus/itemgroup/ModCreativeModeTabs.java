package com.vanillaplus.itemgroup;

import com.vanillaplus.VanillaPlusMod;
import com.vanillaplus.item.ModItems;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

/**
 * VanillaPlus creative tab so all new items are obtainable in creative mode.
 */
public final class ModCreativeModeTabs {
	private ModCreativeModeTabs() {
	}

	public static final ResourceKey<CreativeModeTab> TAB =
			ResourceKey.create(Registries.CREATIVE_MODE_TAB, VanillaPlusMod.id("tab"));

	public static void registerAll() {
		CreativeModeTab tab = FabricCreativeModeTab.builder()
				.title(Component.translatable("itemGroup.vanillaplus"))
				.icon(() -> new ItemStack(ModItems.LEY_LINE_MAP))
				.displayItems((params, output) -> {
					output.accept(ModItems.AMETHYST_ARROW);
					output.accept(ModItems.SLIME_ARROW);
					output.accept(ModItems.TORCH_ARROW);
					output.accept(ModItems.WIND_BURST_ARROW);
					output.accept(ModItems.LEY_LINE_MAP);
					output.accept(ModItems.LOST_ALCHEMY_NOTES);
					output.accept(ModItems.CAULDRON_FLAME_SHERD);
					output.accept(ModItems.SWORD_BOOK_SHERD);
					output.accept(ModItems.RARE_GOAT_HORN);
					output.accept(ModItems.BULWARK_SHIELD);
					output.accept(ModItems.WATERPROOF_TORCH);
				})
				.build();

		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, TAB, tab);
	}
}
