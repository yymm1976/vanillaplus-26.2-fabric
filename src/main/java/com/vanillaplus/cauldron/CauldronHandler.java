package com.vanillaplus.cauldron;

import com.vanillaplus.knowledge.KnowledgeIds;
import com.vanillaplus.knowledge.KnowledgeManager;
import com.vanillaplus.mixin.CauldronInteractionDispatcherAccessor;
import com.vanillaplus.tag.ModItemTags;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.core.cauldron.CauldronInteractions;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Cauldron processing of design section 4: 洗涤、退火、熔毁 and 蜜脾批量处理.
 *
 * <p>Reactions are registered into vanilla's water-cauldron dispatcher, so the
 * fire source under the cauldron selects the reaction and no global block-use
 * interception is needed. Every reaction reports whether it really changed
 * something: a refused operation returns {@link InteractionResult#PASS}, which
 * leaves the item, the water layer and the experience untouched — and, per user
 * ruling A5, prints no reason anywhere.
 */
public final class CauldronHandler {
	private CauldronHandler() {
	}

	/** 个人费用：洗涤 15 级、剥离 10 级（design 4.2）. */
	public static final int WASH_LEVELS = 15;
	public static final int STRIP_LEVELS = 10;
	/** 液态经验费用：洗涤 315 点、剥离 160 点（design 4.2）. */
	public static final int WASH_POINTS = 315;
	public static final int STRIP_POINTS = 160;

	private static final int ANNEAL_LEVELS = 1;
	private static final int ANNEAL_DURABILITY = 50;
	private static final int WAX_PER_COMB = 4;
	private static final int WAX_MAX = 16;
	/** 普通附魔每级返还 2 点经验（design 4.3）. */
	private static final int XP_PER_ENCHANTMENT_LEVEL = 2;

	private static final CauldronInteraction EQUIPMENT = CauldronHandler::processEquipment;
	private static final CauldronInteraction TORCH = CauldronHandler::processTorch;

	public static void init() {
		CauldronInteractionDispatcherAccessor water =
				(CauldronInteractionDispatcherAccessor) CauldronInteractions.WATER;
		water.invokePut(ModItemTags.EQUIPMENT, EQUIPMENT);
		water.invokePut(Items.TORCH, TORCH);
		water.invokePut(Items.SOUL_TORCH, TORCH);

	}

	// ------------------------------------------------------------------
	// Heat sources (design 4.1: 普通火、灵魂火、点燃的普通／灵魂营火)
	// ------------------------------------------------------------------

	private enum Heat {
		NONE, FIRE, SOUL_FIRE, CAMPFIRE, SOUL_CAMPFIRE;

		boolean heated() {
			return this != NONE;
		}

		boolean soul() {
			return this == SOUL_FIRE || this == SOUL_CAMPFIRE;
		}
	}

	private static Heat heatUnder(Level level, BlockPos pos) {
		BlockState below = level.getBlockState(pos.below());
		if (below.is(Blocks.FIRE)) {
			return Heat.FIRE;
		}
		if (below.is(Blocks.SOUL_FIRE)) {
			return Heat.SOUL_FIRE;
		}
		boolean lit = below.hasProperty(CampfireBlock.LIT) && below.getValue(CampfireBlock.LIT);
		if (below.is(Blocks.CAMPFIRE) && lit) {
			return Heat.CAMPFIRE;
		}
		if (below.is(Blocks.SOUL_CAMPFIRE) && lit) {
			return Heat.SOUL_CAMPFIRE;
		}
		return Heat.NONE;
	}

	private static boolean hasWater(BlockState state) {
		return state.is(Blocks.WATER_CAULDRON)
				&& state.getValue(LayeredCauldronBlock.LEVEL) > 0;
	}

	private static void lowerWater(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.is(Blocks.WATER_CAULDRON)) {
			LayeredCauldronBlock.lowerFillLevel(state, level, pos);
		}
	}

	// ------------------------------------------------------------------
	// Equipment reactions
	// ------------------------------------------------------------------

	private static InteractionResult processEquipment(BlockState state, Level level, BlockPos pos, Player player,
			InteractionHand hand, ItemStack stack) {
		if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
			return InteractionResult.PASS;
		}

		Heat heat = heatUnder(level, pos);
		if (LiquidXp.isHolding((net.minecraft.server.level.ServerLevel) level, pos)) return InteractionResult.PASS;

		// The EQUIPMENT registration shadows vanilla's dye-wash entry in the
		// dispatcher (first matching tag wins), so an unheated cauldron must
		// reproduce it here or leather armour could never be washed again.
		if (!heat.heated() && stack.has(DataComponents.DYED_COLOR)) {
			stack.remove(DataComponents.DYED_COLOR);
			serverPlayer.awardStat(Stats.CLEAN_ARMOR);
			LayeredCauldronBlock.lowerFillLevel(state, level, pos);
			return InteractionResult.SUCCESS;
		}
		if (!heat.heated() || !hasWater(state)) {
			return InteractionResult.PASS;
		}

		if (heat.soul()) {
			return washEntry(serverPlayer, level, pos, hand);
		}
		if (heat == Heat.FIRE) {
			return melt(serverPlayer, level, pos, stack) ? InteractionResult.SUCCESS : InteractionResult.PASS;
		}
		return anneal(serverPlayer, level, pos, stack) ? InteractionResult.SUCCESS : InteractionResult.PASS;
	}

	/**
	 * 洗涤入口. Plain use pays with personal levels; sneak-use offers the choice
	 * of source when a face-adjacent experience cauldron exists (design 4.2).
	 */
	private static InteractionResult washEntry(ServerPlayer player, Level level, BlockPos pos, InteractionHand hand) {
		if (!KnowledgeManager.hasPermission(player, KnowledgeIds.PERM_CAULDRON_WASH)) {
			return InteractionResult.PASS;
		}
		if (!hasCurse(player.getItemInHand(hand))) {
			return InteractionResult.PASS;
		}
		if (player.isShiftKeyDown() && level instanceof net.minecraft.server.level.ServerLevel serverLevel
				&& !LiquidXp.adjacent(serverLevel, pos).isEmpty()) {
			openPayment(player, XpPaymentData.ACTION_WASH, pos, hand);
			return InteractionResult.SUCCESS;
		}
		return performWash(player, pos, new XpPaymentData.Option(true, 0L, WASH_LEVELS), hand)
				? InteractionResult.SUCCESS
				: InteractionResult.PASS;
	}

	/**
	 * Re-validated wash. Everything is read again here — permission, the held
	 * item, the cauldron's position, its heat, its water and the chosen source's
	 * balance — and only then is anything spent (design 4.2).
	 */
	public static boolean performWash(ServerPlayer player, BlockPos cauldron, XpPaymentData.Option source) {
		InteractionHand hand = hasCurse(player.getMainHandItem()) ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
		return performWash(player, cauldron, source, hand);
	}

	public static boolean performWash(ServerPlayer player, BlockPos cauldron, XpPaymentData.Option source,
			InteractionHand hand) {
		if (!(player.level() instanceof net.minecraft.server.level.ServerLevel level)
				|| !validWork(player, cauldron) || LiquidXp.isHolding(level, cauldron)
				|| source.cost() != (source.personal() ? WASH_LEVELS : WASH_POINTS)) {
			return false;
		}
		BlockState state = level.getBlockState(cauldron);
		if (!hasWater(state) || !heatUnder(level, cauldron).soul()) {
			return false;
		}
		if (!KnowledgeManager.hasPermission(player, KnowledgeIds.PERM_CAULDRON_WASH)) {
			return false;
		}
		ItemStack equipment = player.getItemInHand(hand);
		if (equipment.isEmpty() || !equipment.is(ModItemTags.EQUIPMENT) || !hasCurse(equipment)) {
			return false;
		}
		if (!payable(player, level, cauldron, source)) {
			return false;
		}

		ItemEnchantments before = equipment.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
		ItemEnchantments after = stripCurses(before);
		if (after.size() == before.size()) {
			return false;
		}
		if (!charge(player, level, cauldron, source)) {
			return false;
		}
		equipment.set(DataComponents.ENCHANTMENTS, after);
		lowerWater(level, cauldron);
		KnowledgeManager.record(player, KnowledgeIds.EVENT_WASH_DONE);
		return true;
	}

	/**
	 * Regular fire: destroy the equipment and refund its core material by the
	 * design 4.3 formula plus 2 experience points per ordinary enchantment
	 * level. Nothing recoverable means the item is neither destroyed nor paid
	 * for with water.
	 */
	private static boolean melt(ServerPlayer player, Level level, BlockPos pos, ItemStack stack) {
		if (!KnowledgeManager.hasPermission(player, KnowledgeIds.PERM_ANNEAL_MELT)) {
			return false;
		}
		MeltResult result = meltResult(stack);
		if (result.isEmpty()) {
			return false;
		}
		stack.shrink(1);
		for (ItemStack refund : result.materials()) {
			ItemStack remaining = refund.copy();
			if (!player.getInventory().add(remaining)) {
				player.drop(remaining, false);
			}
		}
		if (result.experience() > 0) {
			player.giveExperiencePoints(result.experience());
		}
		lowerWater(level, pos);
		KnowledgeManager.record(player, KnowledgeIds.EVENT_MELT_DONE);
		return true;
	}

	/**
	 * Campfire: spend one experience level to pull the equipment back from the
	 * edge. Broken equipment is not annealed — only reforging lifts the broken
	 * state.
	 */
	private static boolean anneal(ServerPlayer player, Level level, BlockPos pos, ItemStack stack) {
		if (!KnowledgeManager.hasPermission(player, KnowledgeIds.PERM_ANNEAL_MELT)) {
			return false;
		}
		if (!stack.isDamageableItem()) {
			return false;
		}
		int damage = stack.getDamageValue();
		if (damage == 0 || stack.isBroken()) {
			return false;
		}
		if (player.experienceLevel < ANNEAL_LEVELS) {
			return false;
		}
		player.giveExperienceLevels(-ANNEAL_LEVELS);
		stack.setDamageValue(Math.max(0, damage - ANNEAL_DURABILITY));
		lowerWater(level, pos);
		KnowledgeManager.record(player, KnowledgeIds.EVENT_ANNEAL_DONE);
		return true;
	}

	// ------------------------------------------------------------------
	// 蜜脾批量处理 (design 4.1)
	// ------------------------------------------------------------------

	/**
	 * 蜜脾批量加工：主手普通火把、副手蜜脾，右键有水的热锅。无知识门槛，
	 * 一蜜脾最多四支、单次最多十六支、消耗一层水、免经验。数量按实际两手物品
	 * 计算，不足四支按一份蜜脾计。
	 */
	private static InteractionResult processTorch(BlockState state, Level level, BlockPos pos, Player player,
			InteractionHand hand, ItemStack stack) {
		if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
			return InteractionResult.PASS;
		}
		if (LiquidXp.isHolding((net.minecraft.server.level.ServerLevel) level, pos)
				|| hand != InteractionHand.MAIN_HAND || !stack.is(Items.TORCH)
				|| !heatUnder(level, pos).heated() || !hasWater(state)) {
			return InteractionResult.PASS;
		}
		ItemStack combs = player.getItemInHand(hand == InteractionHand.MAIN_HAND
				? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
		if (!combs.is(Items.HONEYCOMB)) {
			return InteractionResult.PASS;
		}

		int torches = stack.getCount();
		int available = combs.getCount() * WAX_PER_COMB;
		int n = Math.min(Math.min(torches, WAX_MAX), available);
		if (n <= 0) {
			return InteractionResult.PASS;
		}
		int combsUsed = (n + WAX_PER_COMB - 1) / WAX_PER_COMB;

		ItemStack product = new ItemStack(com.vanillaplus.item.ModItems.WATERPROOF_TORCH, n);
		if (!serverPlayer.getInventory().add(product)) {
			serverPlayer.drop(product, false);
		}
		stack.shrink(n);
		combs.shrink(combsUsed);
		lowerWater(level, pos);
		KnowledgeManager.record(serverPlayer, KnowledgeIds.EVENT_WAX_BATCH);
		return InteractionResult.SUCCESS;
	}

	// ------------------------------------------------------------------
	// Shared helpers
	// ------------------------------------------------------------------

	/** Opens the payment chooser for a fully resolved list of available sources. */
	public static void openPayment(ServerPlayer player, int action, BlockPos work) {
		openPayment(player, action, work, InteractionHand.MAIN_HAND);
	}

	private static void openPayment(ServerPlayer player, int action, BlockPos work, InteractionHand hand) {
		if (!(player.level() instanceof net.minecraft.server.level.ServerLevel level)) {
			return;
		}
		List<XpPaymentData.Option> options = new ArrayList<>(4);
		if (action == XpPaymentData.ACTION_WASH) {
			options.add(new XpPaymentData.Option(true, 0L, WASH_LEVELS));
			for (BlockPos pot : LiquidXp.adjacent(level, work)) {
				options.add(new XpPaymentData.Option(false, pot.asLong(), WASH_POINTS));
			}
		} else {
			options.add(new XpPaymentData.Option(true, 0L, STRIP_LEVELS));
			for (BlockPos pot : LiquidXp.adjacent(level, work)) {
				options.add(new XpPaymentData.Option(false, pot.asLong(), STRIP_POINTS));
			}
		}
		XpPaymentData data = new XpPaymentData(action, work.asLong(), options);
		net.minecraft.world.MenuProvider provider = new net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider<XpPaymentData>() {
			@Override
			public net.minecraft.world.inventory.AbstractContainerMenu createMenu(int id,
					net.minecraft.world.entity.player.Inventory inventory,
					net.minecraft.world.entity.player.Player menuPlayer) {
				return new XpPaymentMenu(id, inventory, data, hand);
			}

			@Override
			public XpPaymentData getScreenOpeningData(ServerPlayer who) {
				return data;
			}

			@Override
			public net.minecraft.network.chat.Component getDisplayName() {
				return net.minecraft.network.chat.Component.translatable("vanillaplus.xp_source.title");
			}
		};
		player.openMenu(provider);
	}

	/**
	 * Source availability, re-read at execution time. A personal source needs
	 * the levels; a cauldron needs to still be one of the six neighbours, still
	 * hold water and still carry the full price. No automatic top-up and no
	 * mixing of the two sources (design 4.2).
	 */
	private static boolean payable(ServerPlayer player, net.minecraft.server.level.ServerLevel level,
			BlockPos work, XpPaymentData.Option source) {
		if (source.cost() <= 0 || !validWork(player, work)) return false;
		if (source.personal()) {
			return player.experienceLevel >= source.cost();
		}
		BlockPos pot = BlockPos.of(source.pos());
		if (!isFaceAdjacent(work, pot) || !LiquidXp.isHolding(level, pot)) {
			return false;
		}
		return LiquidXp.stored(level, pot) >= source.cost();
	}

	private static boolean charge(ServerPlayer player, net.minecraft.server.level.ServerLevel level,
			BlockPos work, XpPaymentData.Option source) {
		if (!payable(player, level, work, source)) {
			return false;
		}
		if (source.personal()) {
			player.giveExperienceLevels(-source.cost());
			return true;
		}
		return LiquidXp.spend(level, BlockPos.of(source.pos()), source.cost());
	}

	/** Source availability from another facility (the grindstone's strip). */
	public static boolean sourceAvailable(ServerPlayer player, BlockPos work, XpPaymentData.Option source) {
		return player.level() instanceof net.minecraft.server.level.ServerLevel level
				&& payable(player, level, work, source);
	}

	/** Spends the chosen source exactly once, after a fresh availability check. */
	public static boolean chargeSource(ServerPlayer player, BlockPos work, XpPaymentData.Option source) {
		return player.level() instanceof net.minecraft.server.level.ServerLevel level
				&& charge(player, level, work, source);
	}

	private static boolean isFaceAdjacent(BlockPos work, BlockPos pot) {
		for (Direction direction : Direction.values()) {
			if (work.relative(direction).equals(pot)) {
				return true;
			}
		}
		return false;
	}

	public static boolean validWork(ServerPlayer player, BlockPos work) {
		return player.isAlive() && !player.isSpectator() && player.distanceToSqr(work.getX() + .5,
				work.getY() + .5, work.getZ() + .5) <= 64;
	}

	private static boolean hasCurse(ItemStack stack) {
		ItemEnchantments enchantments = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
		for (Holder<Enchantment> holder : enchantments.keySet()) {
			if (holder.is(EnchantmentTags.CURSE)) {
				return true;
			}
		}
		return false;
	}

	private static ItemEnchantments stripCurses(ItemEnchantments enchantments) {
		ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(enchantments);
		mutable.removeIf(holder -> holder.is(EnchantmentTags.CURSE));
		return mutable.toImmutable();
	}

	// ------------------------------------------------------------------
	// 熔毁结算 (design 4.3)
	// ------------------------------------------------------------------

	/** The result of one melt: at most one material stack plus experience points. */
	private record MeltResult(List<ItemStack> materials, int experience) {
		boolean isEmpty() {
			return materials.isEmpty() && experience <= 0;
		}
	}

	/** A core material with the original recipe amount this slot type needs. */
	private record CoreMaterial(Item material, int amount, Item nugget) {
	}

	/** 头盔、胸甲、护腿、靴子（design 4.3）. */
	private static final int[] ARMOUR_AMOUNTS = {5, 8, 7, 4};
	/** 剑、镐、斧、锹、锄（design 4.3）. */
	private static final int[] TOOL_AMOUNTS = {2, 3, 3, 1, 2};

	private static final Map<Item, CoreMaterial> CORE_MATERIALS = buildCoreMaterials();

	private static Map<Item, CoreMaterial> buildCoreMaterials() {
		Map<Item, CoreMaterial> map = new LinkedHashMap<>();
		armour(map, Items.LEATHER, null,
				Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS);
		armour(map, Items.COPPER_INGOT, Items.COPPER_NUGGET,
				Items.COPPER_HELMET, Items.COPPER_CHESTPLATE, Items.COPPER_LEGGINGS, Items.COPPER_BOOTS);
		armour(map, Items.IRON_INGOT, Items.IRON_NUGGET,
				Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS);
		armour(map, Items.GOLD_INGOT, Items.GOLD_NUGGET,
				Items.GOLDEN_HELMET, Items.GOLDEN_CHESTPLATE, Items.GOLDEN_LEGGINGS, Items.GOLDEN_BOOTS);
		armour(map, Items.DIAMOND, null,
				Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS);
		// 下界合金装备只按其钻石底材结算，不返还下界合金锭或模板。
		armour(map, Items.DIAMOND, null,
				Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS);

		tools(map, Items.OAK_PLANKS, null, Items.WOODEN_SWORD, Items.WOODEN_PICKAXE, Items.WOODEN_AXE,
				Items.WOODEN_SHOVEL, Items.WOODEN_HOE);
		tools(map, Items.COBBLESTONE, null, Items.STONE_SWORD, Items.STONE_PICKAXE, Items.STONE_AXE,
				Items.STONE_SHOVEL, Items.STONE_HOE);
		tools(map, Items.COPPER_INGOT, Items.COPPER_NUGGET, Items.COPPER_SWORD, Items.COPPER_PICKAXE,
				Items.COPPER_AXE, Items.COPPER_SHOVEL, Items.COPPER_HOE);
		tools(map, Items.IRON_INGOT, Items.IRON_NUGGET, Items.IRON_SWORD, Items.IRON_PICKAXE, Items.IRON_AXE,
				Items.IRON_SHOVEL, Items.IRON_HOE);
		tools(map, Items.GOLD_INGOT, Items.GOLD_NUGGET, Items.GOLDEN_SWORD, Items.GOLDEN_PICKAXE,
				Items.GOLDEN_AXE, Items.GOLDEN_SHOVEL, Items.GOLDEN_HOE);
		tools(map, Items.DIAMOND, null, Items.DIAMOND_SWORD, Items.DIAMOND_PICKAXE, Items.DIAMOND_AXE,
				Items.DIAMOND_SHOVEL, Items.DIAMOND_HOE);
		tools(map, Items.DIAMOND, null, Items.NETHERITE_SWORD, Items.NETHERITE_PICKAXE, Items.NETHERITE_AXE,
				Items.NETHERITE_SHOVEL, Items.NETHERITE_HOE);

		map.put(Items.TURTLE_HELMET, new CoreMaterial(Items.TURTLE_SCUTE, 5, null));
		map.put(Items.WOLF_ARMOR, new CoreMaterial(Items.ARMADILLO_SCUTE, 6, null));
		// 盾的配方是 6 木板 + 1 铁锭，重盾还含沉重核心：底板可回收，
		// 沉重核心永不返还（design 4.3）。
		map.put(Items.SHIELD, new CoreMaterial(Items.OAK_PLANKS, 6, null));
		if (com.vanillaplus.item.ModItems.BULWARK_SHIELD != null) {
			map.put(com.vanillaplus.item.ModItems.BULWARK_SHIELD, new CoreMaterial(Items.OAK_PLANKS, 6, null));
		}
		return Map.copyOf(map);
	}

	private static void armour(Map<Item, CoreMaterial> map, Item material, Item nugget, Item... items) {
		for (int i = 0; i < items.length && i < ARMOUR_AMOUNTS.length; i++) {
			map.put(items[i], new CoreMaterial(material, ARMOUR_AMOUNTS[i], nugget));
		}
	}

	private static void tools(Map<Item, CoreMaterial> map, Item material, Item nugget, Item... items) {
		for (int i = 0; i < items.length && i < TOOL_AMOUNTS.length; i++) {
			map.put(items[i], new CoreMaterial(material, TOOL_AMOUNTS[i], nugget));
		}
	}

	private static MeltResult meltResult(ItemStack stack) {
		List<ItemStack> materials = new ArrayList<>(2);
		CoreMaterial core = CORE_MATERIALS.get(stack.getItem());
		if (core != null && stack.isDamageableItem()) {
			double ratio = stack.isBroken()
					? 0.0
					: 1.0 - (double) stack.getDamageValue() / Math.max(1, stack.getMaxDamage());
			double raw = core.amount() * (0.25 + 0.25 * ratio);
			raw = Math.min(raw, core.amount() / 2.0);
			int whole = (int) Math.floor(raw);
			if (whole > 0) {
				materials.add(new ItemStack(core.material(), whole));
			}
			// 小于一份且该材料已有原版粒状单位时按粒结算，向下取整；没有粒状
			// 单位的材料不为回收新增碎屑物品。
			double fraction = raw - whole;
			if (core.nugget() != null && fraction > 0.0) {
				int nuggets = (int) Math.floor(fraction * 9.0);
				if (nuggets > 0) {
					materials.add(new ItemStack(core.nugget(), nuggets));
				}
			}
		}

		int experience = 0;
		ItemEnchantments enchantments = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
		for (var entry : enchantments.entrySet()) {
			if (entry.getKey().is(EnchantmentTags.CURSE)) {
				continue;
			}
			experience += entry.getIntValue() * XP_PER_ENCHANTMENT_LEVEL;
		}
		return new MeltResult(List.copyOf(materials), experience);
	}
}
