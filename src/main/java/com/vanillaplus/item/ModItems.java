package com.vanillaplus.item;

import com.vanillaplus.VanillaPlusMod;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.InstrumentItem;
import net.minecraft.world.item.Instruments;
import net.minecraft.world.item.WrittenBookItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.InstrumentComponent;
import net.minecraft.world.item.component.WrittenBookContent;

import java.util.List;
import java.util.function.Function;

/**
 * Item registration helper for MC 26.2.
 *
 * <p>See {@code docs/MC26.2-Fabric-学习资料.md} section 3.1 for the official
 * {@code ResourceKey}-based registration pattern.
 */
public final class ModItems {
	private ModItems() {
	}

	public static Item AMETHYST_ARROW;
	public static Item SLIME_ARROW;
	public static Item TORCH_ARROW;
	public static Item WIND_BURST_ARROW;
	public static Item LEY_LINE_MAP;
	public static Item LOST_ALCHEMY_NOTES;
	public static Item CAULDRON_FLAME_SHERD;
	public static Item SWORD_BOOK_SHERD;
	public static Item RARE_GOAT_HORN;
	public static Item BULWARK_SHIELD;
	public static Item WATERPROOF_TORCH;

	public static void registerAll() {
		AMETHYST_ARROW = register(ModItemKeys.AMETHYST_ARROW, AmethystArrowItem::new, new Item.Properties().stacksTo(64));
		SLIME_ARROW = register(ModItemKeys.SLIME_ARROW, SlimeArrowItem::new, new Item.Properties().stacksTo(64));
		TORCH_ARROW = register(ModItemKeys.TORCH_ARROW, TorchArrowItem::new, new Item.Properties().stacksTo(64));
		WIND_BURST_ARROW = register(ModItemKeys.WIND_BURST_ARROW, WindBurstArrowItem::new, new Item.Properties().stacksTo(64));

		LEY_LINE_MAP = register(ModItemKeys.LEY_LINE_MAP, LeyLineMapItem::new, new Item.Properties().stacksTo(1));
		LOST_ALCHEMY_NOTES = register(ModItemKeys.LOST_ALCHEMY_NOTES, WrittenBookItem::new,
				new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE)
						.component(DataComponents.WRITTEN_BOOK_CONTENT, alchemyNotes()));

		CAULDRON_FLAME_SHERD = register(ModItemKeys.CAULDRON_FLAME_SHERD, Item::new, new Item.Properties().stacksTo(64));
		SWORD_BOOK_SHERD = register(ModItemKeys.SWORD_BOOK_SHERD, Item::new, new Item.Properties().stacksTo(64));
		// Vanilla's own goat horn is an InstrumentItem whose play behaviour lives
		// entirely in the INSTRUMENT component; a plain Item can neither sound nor
		// show the TOOT_HORN animation. Mirror the vanilla registration
		// (Items.GOAT_HORN): an InstrumentItem with a delayed screaming-goat-horn
		// component, so ordinary use only plays and never consumes the horn.
		// Existing stacks without an explicit component fall back to this prototype
		// (PatchedDataComponentMap.get consults the item's component map), so old
		// horns keep playing; the lightning source, ritual permissions and ritual
		// consumption are untouched.
		RARE_GOAT_HORN = register(ModItemKeys.RARE_GOAT_HORN, InstrumentItem::new,
				new Item.Properties().stacksTo(1).delayedComponent(DataComponents.INSTRUMENT,
						provider -> new InstrumentComponent(provider.getOrThrow(Instruments.CALL_GOAT_HORN))));
		com.vanillaplus.expansion.ExpansionItems.register();
	}

	/**
	 * Blueprint section 4.3 makes the cleric's stock a hint book rather than a
	 * reward, so the pages are translatable components and read in whatever
	 * language the holder uses.
	 */
	private static WrittenBookContent alchemyNotes() {
		return new WrittenBookContent(
				Filterable.passThrough("Lost Alchemy Notes"),
				VanillaPlusMod.MOD_ID,
				0,
				List.of(
						Filterable.passThrough(Component.translatable("vanillaplus.book.alchemy_notes.page1")),
						Filterable.passThrough(Component.translatable("vanillaplus.book.alchemy_notes.page2"))),
				true);
	}

	public static Item register(
			ResourceKey<Item> itemKey,
			Function<Item.Properties, Item> itemFactory,
			Item.Properties settings) {
		Item item = itemFactory.apply(settings.setId(itemKey));
		return Registry.register(BuiltInRegistries.ITEM, itemKey, item);
	}
}
