package com.vanillaplus.expansion;
import com.vanillaplus.VanillaPlusMod;
import com.vanillaplus.item.ModItems;
import com.vanillaplus.item.ModItemKeys;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class ExpansionItems {
	private ExpansionItems() {}
	public static Block WATERPROOF_TORCH;
	public static void register() {
		var key = ResourceKey.create(Registries.BLOCK, VanillaPlusMod.id("waterproof_torch"));
		WATERPROOF_TORCH = Registry.register(BuiltInRegistries.BLOCK, key,
				new WaterproofTorchBlock(BlockBehaviour.Properties.of().setId(key).noCollision().instabreak().lightLevel(s -> 15).sound(SoundType.WOOD)));
		ModItems.WATERPROOF_TORCH = ModItems.register(ModItemKeys.WATERPROOF_TORCH,
				p -> new BlockItem(WATERPROOF_TORCH, p), new Item.Properties());
		Item.Properties shield = new Item.Properties().durability(672)
				.component(DataComponents.BANNER_PATTERNS, net.minecraft.world.level.block.entity.BannerPatternLayers.EMPTY)
				.component(DataComponents.BASE_COLOR, net.minecraft.world.item.DyeColor.GRAY)
				.repairable(net.minecraft.tags.ItemTags.WOODEN_TOOL_MATERIALS)
				.equippableUnswappable(net.minecraft.world.entity.EquipmentSlot.OFFHAND)
				.delayedComponent(DataComponents.BLOCKS_ATTACKS, lookup -> new net.minecraft.world.item.component.BlocksAttacks(
						.25f, 0f, java.util.List.of(new net.minecraft.world.item.component.BlocksAttacks.DamageReduction(90, java.util.Optional.empty(), 0, 1)),
						new net.minecraft.world.item.component.BlocksAttacks.ItemDamageFunction(3, 1, 1),
						java.util.Optional.of(lookup.getOrThrow(net.minecraft.tags.DamageTypeTags.BYPASSES_SHIELD)),
						java.util.Optional.of(net.minecraft.sounds.SoundEvents.SHIELD_BLOCK), java.util.Optional.of(net.minecraft.sounds.SoundEvents.SHIELD_BREAK)))
				.component(DataComponents.BREAK_SOUND, net.minecraft.sounds.SoundEvents.SHIELD_BREAK);

		ModItems.BULWARK_SHIELD = ModItems.register(ModItemKeys.BULWARK_SHIELD, p -> new ShieldItem(p) {
			@Override public net.minecraft.network.chat.Component getName(net.minecraft.world.item.ItemStack stack) {
				return net.minecraft.network.chat.Component.translatable("item.vanillaplus.bulwark_shield");
			}
		}, shield);
	}
}
