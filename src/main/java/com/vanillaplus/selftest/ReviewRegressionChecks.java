package com.vanillaplus.selftest;

import com.mojang.authlib.GameProfile;
import com.vanillaplus.fletching.FletchingMenu;
import com.vanillaplus.fletching.FletchingRecipes;
import com.vanillaplus.mapexplorer.LeyLineMapHandler;
import com.vanillaplus.mixin.MapItemSavedDataAccessor;
import com.vanillaplus.potion.ModPotions;
import com.vanillaplus.world.OpenedChestData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.OminousBottleAmplifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import java.util.List;
import java.util.UUID;

/** Runtime regressions run only under -PselfTest in the disposable test world. */
final class ReviewRegressionChecks {
	private ReviewRegressionChecks() {}

	private static void require(boolean value, String message) {
		if (!value) throw new AssertionError(message);
	}

	private static ServerPlayer player(MinecraftServer server) {
		return new ServerPlayer(server, server.overworld(),
				new GameProfile(UUID.randomUUID(), "VPRegression"), ClientInformation.createDefault());
	}

	static String fletching(MinecraftServer server) {
		var level = server.overworld();
		BlockPos pos = new BlockPos(2, 129, 2);
		var previous = level.getBlockState(pos);
		require(previous.isAir(), "test position must be empty");
		level.setBlock(pos, Blocks.FLETCHING_TABLE.defaultBlockState(), 3);
		try {
			ServerPlayer player = player(server);
			player.setPos(2.5, 130, 2.5);
			var all = FletchingRecipes.resolveEntries(server.getRecipeManager());
			// Model the opening snapshot after the first catalogue recipe is filtered out.
			var menu = new FletchingMenu(1, player.getInventory(), all.subList(1, all.size()),
					ContainerLevelAccess.create(level, pos));
			player.getInventory().setItem(0, new ItemStack(Items.GLOWSTONE_DUST, 2));
			player.getInventory().setItem(1, new ItemStack(Items.ARROW, 1));
			require(menu.clickMenuButton(player, 0), "two dust in one stack must pay the spectral recipe");
			require(player.getInventory().countItem(Items.SPECTRAL_ARROW) == 2, "filtered row 0 must craft spectral arrows");
			require(player.getInventory().countItem(Items.GLOWSTONE_DUST) == 0, "consume exactly two dust");
			player.getInventory().clearContent();
			player.getInventory().setItem(0, new ItemStack(Items.GLOWSTONE_DUST, 1));
			player.getInventory().setItem(1, new ItemStack(Items.ARROW, 1));
			require(!menu.clickMenuButton(player, 0), "one dust must fail");
			require(player.getInventory().getItem(0).getCount() == 1 && player.getInventory().getItem(1).getCount() == 1,
					"failed craft must not consume materials");
			require(!menu.clickMenuButton(player, -1) && !menu.clickMenuButton(player, 99), "reject invalid rows");
			player.setPos(40, 130, 40);
			require(!menu.stillValid(player), "distant menu must close");
			player.setPos(2.5, 130, 2.5);
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
			require(!menu.stillValid(player) && !menu.clickMenuButton(player, 0), "removed table must refuse crafting");
			return "stacked payment, atomic refusal, filtered rows, invalid buttons, distance and removal";
		} finally {
			level.setBlock(pos, previous, 3);
		}
	}

	static String containerReplacement(MinecraftServer server) {
		var level = server.overworld();
		BlockPos pos = new BlockPos(3, 129, 2);
		var previous = level.getBlockState(pos);
		require(previous.isAir(), "test position must be empty");
		var tracked = level.getDataStorage().computeIfAbsent(OpenedChestData.TYPE);
		try {
			level.setBlock(pos, Blocks.CHEST.defaultBlockState(), 3);
			var chest = (ChestBlockEntity) level.getBlockEntity(pos);
			chest.setLootTable(ResourceKey.create(Registries.LOOT_TABLE,
					Identifier.withDefaultNamespace("chests/simple_dungeon")));
			chest.unpackLootTable(null);
			require(tracked.contains(pos), "opened real chest must be tracked");
			// A same-block property update must preserve eligibility.
			level.setBlock(pos, level.getBlockState(pos).setValue(
					net.minecraft.world.level.block.ChestBlock.WATERLOGGED, true), 3);
			require(tracked.contains(pos), "state-only change must keep tracking");
			chest.clearContent();
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
			require(!tracked.contains(pos), "block removal must forget old loot identity");
			level.setBlock(pos, Blocks.CHEST.defaultBlockState(), 3);
			var replacement = (ChestBlockEntity) level.getBlockEntity(pos);
			replacement.setItem(0, new ItemStack(Items.DIAMOND, 7));
			replacement.unpackLootTable(null);
			require(!tracked.contains(pos), "player replacement must be ineligible for refresh");
			require(replacement.getItem(0).getCount() == 7, "replacement inventory must remain intact");
			replacement.clearContent();
			return "live block removal forgets old chest; replacement stays untracked";
		} finally {
			level.setBlock(pos, previous, 3);
			tracked.remove(pos);
		}
	}

	static String brewing(MinecraftServer server) throws Exception {
		// Invoke the real transformed brewing method, including the WrapOperation.
		var brew = BrewingStandBlockEntity.class.getDeclaredMethod("doBrew", Level.class, BlockPos.class, NonNullList.class);
		brew.setAccessible(true);
		var items = NonNullList.withSize(5, ItemStack.EMPTY);
		ItemStack speed = PotionContents.createItemStack(Items.POTION, Potions.SWIFTNESS);
		var before = speed.copy();
		items.set(1, speed);
		for (int round = 0; round < 3; round++) {
			items.set(0, PotionContents.createItemStack(Items.POTION, Potions.STRENGTH));
			var bottle = new ItemStack(Items.OMINOUS_BOTTLE);
			bottle.set(DataComponents.OMINOUS_BOTTLE_AMPLIFIER, new OminousBottleAmplifier(4));
			items.set(3, bottle);
			brew.invoke(null, server.overworld(), new BlockPos(2, 129, 2), items);
			var result = items.get(0);
			require(result.get(DataComponents.POTION_CONTENTS).potion().orElseThrow().is(ModPotions.FRENZY),
					"real brew must produce frenzy");
			require(Math.abs(result.getOrDefault(DataComponents.POTION_DURATION_SCALE, 1.0f) - 1.8f) < 0.0001f,
					"grade V must apply 1.8 duration scale");
			require(result.get(DataComponents.POTION_CONTENTS).customEffects().isEmpty(), "no duplicate effects");
			require(ItemStack.matches(before, items.get(1)), "unrelated potion must remain byte-for-byte equivalent");
		}
		return "real doBrew x3: frenzy scaled, unrelated swiftness unchanged, no duplicate effects";
	}

	static String mapMarkers(MinecraftServer server) throws Exception {
		var level = server.overworld();
		ItemStack map = MapItem.create(level, 0, 0, (byte) 3, false, false);
		MapItemSavedData saved = MapItem.getSavedData(map, level);
		var access = (MapItemSavedDataAccessor) saved;
		ListTag points = new ListTag();
		for (int x : List.of(1, 2)) {
			CompoundTag point = new CompoundTag();
			point.putString("dimension", level.dimension().identifier().toString());
			point.putInt("blockX", x);
			point.putInt("blockY", 129);
			point.putInt("blockZ", 2);
			points.add(point);
		}
		CompoundTag data = new CompoundTag();
		data.put("waypoints", points);
		data.putInt("selected", 0);
		var redraw = LeyLineMapHandler.class.getDeclaredMethod("redrawDecorations", ItemStack.class,
				net.minecraft.server.level.ServerLevel.class);
		redraw.setAccessible(true);
		map.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
		redraw.invoke(null, map, level);
		require(access.vanillaplus$decorations().get("wp_1_129_2").type().equals(MapDecorationTypes.TARGET_POINT), "first target green");
		data.putInt("selected", 1);
		map.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
		redraw.invoke(null, map, level);
		require(access.vanillaplus$decorations().get("wp_1_129_2").type().equals(MapDecorationTypes.RED_MARKER), "old target turns red");
		require(access.vanillaplus$decorations().get("wp_2_129_2").type().equals(MapDecorationTypes.TARGET_POINT), "new target turns green");
		points.remove(0);
		data.put("waypoints", points);
		map.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
		redraw.invoke(null, map, level);
		require(!access.vanillaplus$decorations().containsKey("wp_1_129_2"), "evicted saved marker removed");
		require(!map.get(DataComponents.MAP_DECORATIONS).decorations().containsKey("wp_1_129_2"), "evicted item marker removed");
		return "existing marker colors change immediately; evicted keys removed from map and item";
	}

	static String advancementSync(MinecraftServer server) throws Exception {
		ServerPlayer player = player(server);
		var payloads = new java.util.ArrayList<net.fabricmc.fabric.impl.recipe.sync.ClientboundRecipeSyncPayload>();
		var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
		((net.fabricmc.fabric.impl.recipe.sync.SyncedSerializerAwareConnection) connection)
				.fabric_setSyncedRecipeSerializers(java.util.Set.of(net.minecraft.world.item.crafting.ShapedRecipe.SERIALIZER));
		var listener = new net.minecraft.server.network.ServerGamePacketListenerImpl(server, connection, player,
				net.minecraft.server.network.CommonListenerCookie.createInitial(player.getGameProfile(), false)) {
			@Override
			public void send(net.minecraft.network.protocol.Packet<?> packet) {
				if (packet instanceof net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket custom
						&& custom.payload() instanceof net.fabricmc.fabric.impl.recipe.sync.ClientboundRecipeSyncPayload sync) {
					payloads.add(sync);
				}
			}
		};
		player.connection = listener;
		var addon = net.fabricmc.fabric.impl.networking.server.ServerNetworkingImpl.getAddon(listener);
		var channelsField = net.fabricmc.fabric.impl.networking.AbstractChanneledNetworkAddon.class
				.getDeclaredField("sendableChannels");
		channelsField.setAccessible(true);
		@SuppressWarnings("unchecked")
		var channels = (java.util.Set<Identifier>) channelsField.get(addon);
		channels.add(net.fabricmc.fabric.impl.recipe.sync.ClientboundRecipeSyncPayload.TYPE.id());
		try {
			com.vanillaplus.mixin.RecipeSyncInvoker.vanillaplus$sendRecipes(player, false);
			require(!payloads.isEmpty() && !containsApple(payloads.getLast()), "locked player must receive filtered recipes");
			var dragon = server.getAdvancements().get(Identifier.withDefaultNamespace("end/kill_dragon"));
			int initial = payloads.size();
			for (String criterion : dragon.value().criteria().keySet()) player.getAdvancements().award(dragon, criterion);
			require(payloads.size() > initial && containsApple(payloads.getLast()), "award must send newly unlocked recipe immediately");
			int unlocked = payloads.size();
			for (String criterion : dragon.value().criteria().keySet()) player.getAdvancements().revoke(dragon, criterion);
			require(payloads.size() > unlocked && !containsApple(payloads.getLast()), "revoke must hide the recipe again");
			return "captured real Fabric sync payloads: hidden on join, visible after award, hidden after revoke";
		} finally {
			addon.endSession();
			player.connection = null;
		}
	}

	private static boolean containsApple(net.fabricmc.fabric.impl.recipe.sync.ClientboundRecipeSyncPayload payload) {
		return payload.entries().stream().flatMap(entry -> entry.recipes().stream()).anyMatch(holder ->
				holder.id().identifier().equals(Identifier.fromNamespaceAndPath("vanillaplus", "enchanted_golden_apple")));
	}
}
