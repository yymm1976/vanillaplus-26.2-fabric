package com.vanillaplus.mapexplorer;

import com.vanillaplus.item.ModItems;
import com.vanillaplus.knowledge.KnowledgeIds;
import com.vanillaplus.knowledge.KnowledgeManager;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Ley line map: mark waypoints where you stand and teleport to a stored one
 * (blueprint section 4.3).
 *
 * <p>Plain right-click on a block marks the hit position, so a mark can only be
 * created somewhere the holder can physically reach. Plain right-click in the
 * air teleports to the selected mark, sneak + right-click cycles the selection.
 * All readout happens on the held map itself (round-15 ruling): every
 * same-dimension mark is drawn onto the map surface, the selected one as
 * vanilla's green target cursor and the rest as red markers, so what is armed
 * is visible without any screen panel.
 *
 * <p>Waypoints live in the map's own {@code CUSTOM_DATA} component. Vanilla
 * {@code MapItemSavedData} was evaluated and rejected: it is bound to one
 * dimension, one scale and decorated-map textures, and cannot store a
 * cross-dimensional teleport target.
 */
public final class LeyLineMapHandler {
	private LeyLineMapHandler() {
	}

	private static final String WAYPOINTS = "waypoints";
	private static final String SELECTED = "selected";
	private static final int MAX_WAYPOINTS = 10;
	private static final double XP_DISTANCE_PER_LEVEL = 100.0;
	/**
	 * Blueprint 4.3: only places the holder physically reached can be marked.
	 * The holder must stand within this radius of the targeted block, which
	 * rules out marking ledges across a chasm without tracking visit history.
	 */
	private static final double MARK_REACH_SQR = 9.0;

	public static void init() {
		UseBlockCallback.EVENT.register((Player player, Level world, InteractionHand hand, BlockHitResult hitResult) -> {
			if (world.isClientSide() || player.isShiftKeyDown()) {
				return InteractionResult.PASS;
			}
			ItemStack stack = player.getItemInHand(hand);
			if (!stack.is(ModItems.LEY_LINE_MAP)
					|| !KnowledgeManager.hasPermission(player, KnowledgeIds.PERM_LEY_LINE_MAP)) {
				// 设计 3.4/6.6：地图的使用同样落实知识条件。未解锁时不产生任何
				// 标记，也不说明原因（用户裁定 A5）。
				return InteractionResult.PASS;
			}
			// Blueprint 4.3: marking is restricted to ground the holder stands next
			// to, so a mark always names a place the holder physically reached.
			BlockPos target = hitResult.getBlockPos();
			if (target.distToCenterSqr(player.position()) > MARK_REACH_SQR) {
				return InteractionResult.PASS;
			}
			addWaypoint(stack, player, target);
			return InteractionResult.SUCCESS;
		});

		UseItemCallback.EVENT.register((Player player, Level world, InteractionHand hand) -> {
			if (world.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
				return InteractionResult.PASS;
			}
			ItemStack stack = player.getItemInHand(hand);
			if (!stack.is(ModItems.LEY_LINE_MAP)
					|| !KnowledgeManager.hasPermission(serverPlayer, KnowledgeIds.PERM_LEY_LINE_MAP)) {
				return InteractionResult.PASS;
			}
			if (serverPlayer.isShiftKeyDown()) {
				cycleWaypoint(stack);
				if (serverPlayer.level() instanceof ServerLevel level) {
					redrawDecorations(stack, level);
				}
				return InteractionResult.SUCCESS;
			}
			return teleportToSelectedWaypoint(serverPlayer, stack)
					? InteractionResult.SUCCESS
					: InteractionResult.PASS;
		});
	}

	private static void addWaypoint(ItemStack stack, Player player, BlockPos pos) {
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
			ListTag waypoints = tag.getListOrEmpty(WAYPOINTS);
			CompoundTag entry = new CompoundTag();
			entry.putString("dimension", player.level().dimension().identifier().toString());
			entry.putInt("blockX", pos.getX());
			entry.putInt("blockY", pos.getY());
			entry.putInt("blockZ", pos.getZ());

			int existing = indexOfWaypoint(waypoints, entry);
			if (existing >= 0) {
				// Re-marking the spot you already stored selects it again.
				tag.putInt(SELECTED, existing);
				return;
			}
			while (waypoints.size() >= MAX_WAYPOINTS) {
				waypoints.remove(0);
			}
			waypoints.add(entry);
			tag.put(WAYPOINTS, waypoints);
			tag.putInt(SELECTED, waypoints.size() - 1);
		});
		// Mirror the marks onto the map surface so the held view shows them
		// (blueprint 4.3, round-15 ruling: all readout happens in the hand).
		// Waypoints in another dimension than the map instance simply land
		// outside the map grid; the custom-data list and teleport are
		// dimension-agnostic, so they still work.
		if (player.level() instanceof ServerLevel serverLevel) {
			redrawDecorations(stack, serverLevel);
		}
	}

	/**
	 * Re-stamps waypoints in the map's dimension onto the map surface. Keys are
	 * position-derived, so re-adding a spot replaces its marker in place — the
	 * selected waypoint answers vanilla's green target cursor and the rest red
	 * markers, which is what makes cycling visible without a screen panel.
	 */
	private static void redrawDecorations(ItemStack stack, ServerLevel level) {
		MapItemSavedData data = MapItem.getSavedData(stack, level);
		if (data == null) {
			return;
		}
		var markers = (com.vanillaplus.mixin.MapItemSavedDataAccessor) data;
		// Update the saved map itself: vanilla only imports previously unseen keys.
		for (String key : new java.util.ArrayList<>(markers.vanillaplus$decorations().keySet())) {
			if (key.startsWith("wp_")) {
				markers.vanillaplus$removeDecoration(key);
			}
		}
		var decorations = new java.util.HashMap<>(stack.getOrDefault(DataComponents.MAP_DECORATIONS,
				net.minecraft.world.item.component.MapDecorations.EMPTY).decorations());
		decorations.keySet().removeIf(key -> key.startsWith("wp_"));
		stack.set(DataComponents.MAP_DECORATIONS, new net.minecraft.world.item.component.MapDecorations(decorations));
		CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
		ListTag waypoints = tag.getListOrEmpty(WAYPOINTS);
		if (waypoints.isEmpty()) {
			return;
		}
		int selected = Math.floorMod(tag.getIntOr(SELECTED, 0), waypoints.size());
		for (int i = 0; i < waypoints.size(); i++) {
			CompoundTag entry = waypoints.getCompoundOrEmpty(i);
			if (!entry.getStringOr("dimension", "").equals(data.dimension.identifier().toString())) {
				continue;
			}
			BlockPos pos = new BlockPos(entry.getIntOr("blockX", 0), entry.getIntOr("blockY", 0),
					entry.getIntOr("blockZ", 0));
			var type = i == selected ? MapDecorationTypes.TARGET_POINT : MapDecorationTypes.RED_MARKER;
			String key = waypointKey(pos);
			MapItemSavedData.addTargetDecoration(stack, pos, key, type);
			markers.vanillaplus$addDecoration(type, level, key, pos.getX(), pos.getZ(), 180.0, null);
		}
	}

	private static String waypointKey(BlockPos pos) {
		return "wp_" + pos.getX() + "_" + pos.getY() + "_" + pos.getZ();
	}

	private static int indexOfWaypoint(ListTag waypoints, CompoundTag entry) {
		for (int i = 0; i < waypoints.size(); i++) {
			CompoundTag other = waypoints.getCompoundOrEmpty(i);
			if (sameSpot(other, entry)) {
				return i;
			}
		}
		return -1;
	}

	private static boolean sameSpot(CompoundTag a, CompoundTag b) {
		return a.getStringOr("dimension", "").equals(b.getStringOr("dimension", ""))
				&& a.getIntOr("blockX", 0) == b.getIntOr("blockX", 0)
				&& a.getIntOr("blockY", 0) == b.getIntOr("blockY", 0)
				&& a.getIntOr("blockZ", 0) == b.getIntOr("blockZ", 0);
	}

	private static void cycleWaypoint(ItemStack stack) {
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
			int count = tag.getListOrEmpty(WAYPOINTS).size();
			if (count > 0) {
				tag.putInt(SELECTED, (tag.getIntOr(SELECTED, 0) + 1) % count);
			}
		});
	}

	private static boolean teleportToSelectedWaypoint(ServerPlayer player, ItemStack stack) {
		CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
		ListTag waypoints = tag.getListOrEmpty(WAYPOINTS);
		if (waypoints.isEmpty()) {
			return false;
		}

		int selected = Math.floorMod(tag.getIntOr(SELECTED, 0), waypoints.size());
		CompoundTag target = waypoints.getCompoundOrEmpty(selected);
		ServerLevel targetLevel = resolveLevel(player, target.getStringOr("dimension", ""));
		if (targetLevel == null) {
			return false;
		}

		BlockPos feet = new BlockPos(target.getIntOr("blockX", 0), target.getIntOr("blockY", 0) + 1,
				target.getIntOr("blockZ", 0));
		if (!isSafeLanding(targetLevel, feet)) {
			return false;
		}

		Vec3 position = new Vec3(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
		if (!targetLevel.noCollision(player, player.getBoundingBox().move(position.subtract(player.position())))) return false;
		// Blueprint 4.3 has no distance cap and no per-dimension rule, so the
		// cost is simply the raw block distance between holder and target.
		double distance = player.position().distanceTo(position);
		int xpCost = Math.max(1, (int) Math.ceil(distance / XP_DISTANCE_PER_LEVEL));
		if (player.experienceLevel < xpCost) {
			return false;
		}

		boolean moved = player.teleportTo(targetLevel, position.x, position.y, position.z,
				java.util.Set.of(), player.getYRot(), player.getXRot(), true);
		if (moved) {
			player.giveExperienceLevels(-xpCost);
		}
		return moved;
	}

	/**
	 * Waypoints live in item data another datapack, {@code /give} or another mod
	 * can rewrite, so an unparseable dimension is a refused teleport rather than
	 * an exception escaping the interaction handler.
	 */
	private static ServerLevel resolveLevel(ServerPlayer player, String dimension) {
		Identifier id;
		try {
			id = Identifier.parse(dimension);
		} catch (IllegalArgumentException e) {
			return null;
		}
		return player.level().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, id));
	}

	private static boolean isSafeLanding(ServerLevel level, BlockPos feet) {
		BlockPos head = feet.above();
		if (!level.getWorldBorder().isWithinBounds(feet)
				|| !level.isInsideBuildHeight(feet)
				|| !level.isInsideBuildHeight(head)) {
			return false;
		}
		// Blueprint 4.3 marks ground you stood on, so a missing floor means the
		// terrain changed since the mark was made.
		if (!level.getBlockState(feet.below()).isSolid()) {
			return false;
		}
		return isPassable(level, feet) && isPassable(level, head);
	}

	private static boolean isPassable(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return !state.isSolid() && state.getFluidState().isEmpty();
	}
}
