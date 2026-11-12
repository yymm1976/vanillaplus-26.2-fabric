package com.vanillaplus.expansion;

import com.vanillaplus.config.VanillaPlusConfig;
import com.vanillaplus.knowledge.KnowledgeIds;
import com.vanillaplus.knowledge.KnowledgeManager;
import com.vanillaplus.util.EntityDataHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.phys.AABB;

import java.util.List;

public final class SettlementEcology {
	private SettlementEcology() {}
	public static void init() {
		net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
			if (!(player instanceof ServerPlayer server) || player.isSpectator() || !player.isShiftKeyDown()
					|| !(entity instanceof Villager master) || master.isBaby() || master.getVillagerData().level() < 5)
				return net.minecraft.world.InteractionResult.PASS;
			String profession = master.getVillagerData().profession().unwrapKey().orElseThrow().identifier().getPath();
			if (!KnowledgeManager.hasPermission(server, KnowledgeIds.masterContact(profession))) return net.minecraft.world.InteractionResult.PASS;
			return CommissionMenu.open(server, master) ? net.minecraft.world.InteractionResult.SUCCESS : net.minecraft.world.InteractionResult.PASS;
		});
	}
	private static final String STRIKE_DAY = "vp_strike_day";
	private record Inspection(long day, long tick) {}
	private static final java.util.Map<Villager, Inspection> INSPECTIONS = new java.util.WeakHashMap<>();
	public static boolean penalized(Villager villager) {
		if (!(villager.level() instanceof ServerLevel level) || villager.isBaby()) return false;
		long day = Math.floorDiv(level.getOverworldClockTime(), 24000);
		if (EntityDataHelper.getTag(villager).getLongOr(STRIKE_DAY, -1) == day) return true;
		Inspection last = INSPECTIONS.get(villager);
		long now = level.getGameTime();
		if (last != null && last.day == day && now >= last.tick && now - last.tick < 100) return false;
		INSPECTIONS.put(villager, new Inspection(day, now));
		boolean trapped = !villager.isSleeping();
		for (Direction direction : Direction.Plane.HORIZONTAL) {
			if (level.noCollision(villager, villager.getBoundingBox().move(direction.getStepX(), 0, direction.getStepZ()))) {
				trapped = false;
				break;
			}
		}
		List<Villager> workers = level.getEntitiesOfClass(Villager.class,
				villager.getBoundingBox().inflate(VanillaPlusConfig.settlementRadius),
				v -> !v.isBaby() && !v.getVillagerData().profession().is(VillagerProfession.NONE)
						&& !v.getVillagerData().profession().is(VillagerProfession.NITWIT));
		var professions = workers.stream().collect(java.util.stream.Collectors.groupingBy(
				v -> v.getVillagerData().profession(), java.util.stream.Collectors.counting()));
		boolean monopoly = workers.size() >= VanillaPlusConfig.settlementMinWorkers
				&& professions.values().stream().anyMatch(count -> count >= workers.size() * VanillaPlusConfig.settlementMonopolyRatio);
		if (trapped || monopoly) {
			var tag = EntityDataHelper.getTag(villager);
			tag.putLong(STRIKE_DAY, day);
			EntityDataHelper.setTag(villager, tag);
			return true;
		}
		return false;
	}

	public static void tick(Villager villager, ServerLevel level) {
		if (villager.tickCount % 100 != 0 || villager.isBaby()) return;
		boolean strike = penalized(villager);
		long clock = Math.floorMod(level.getOverworldClockTime(), 24000);
		// Vanilla's meeting schedule starts at 9000; 16:00 is tick 10000.
		if (clock >= 10000 && clock < 10100) {
			villager.getBrain().getMemory(MemoryModuleType.MEETING_POINT).ifPresent(point -> {
				if (point.dimension() != level.dimension() || !point.pos().closerToCenterThan(villager.position(), 8)) return;
				BlockPos bell = point.pos();
				String key = "bell_" + bell.asLong();
				EcologyData data = EcologyData.get(level);
				long day = Math.floorDiv(level.getOverworldClockTime(), 24000);
				if (data.values.getLongOr(key, -1) == day || !level.getBlockState(bell).is(Blocks.BELL)) return;
				if (!((BellBlock) Blocks.BELL).attemptToRing(level, bell, Direction.NORTH)) return;
				data.values.putLong(key, day);
				data.setDirty();
				for (var player : level.players()) if (player.isAlive() && !player.isSpectator()
						&& player.distanceToSqr(bell.getX() + .5, bell.getY(), bell.getZ() + .5) <= 32 * 32) {
					if (player.addEffect(new MobEffectInstance(MobEffects.HASTE, (int) VanillaPlusConfig.settlementHasteTicks, 0)))
						KnowledgeManager.record(player, KnowledgeIds.EVENT_VILLAGE_BELL);
				}
			});
		}
		if (!strike && villager.getVillagerData().level() >= 5 && clock >= 2000 && clock < 9000) {
			villager.getBrain().getMemory(MemoryModuleType.JOB_SITE).ifPresent(job -> {
				if (job.dimension() != level.dimension() || !level.hasChunkAt(job.pos())
						|| !job.pos().closerToCenterThan(villager.position(), 16)
						|| !validJob(level, villager, job.pos())) return;
				for (Direction direction : Direction.values()) acceptOrder(level, job.pos().relative(direction), villager);
			});
		}
	}

	/** An anvil qualifies through a nearby employed smith/mason's actual claimed job site. */
	public static boolean artisanAt(Level level, BlockPos anvil) {
		if (!(level instanceof ServerLevel server)) return false;
		for (Villager villager : server.getEntitiesOfClass(Villager.class,
				new AABB(anvil).inflate(VanillaPlusConfig.artisanRadius), v -> !v.isBaby())) {
			var profession = villager.getVillagerData().profession();
			if (!(profession.is(VillagerProfession.ARMORER) || profession.is(VillagerProfession.WEAPONSMITH)
					|| profession.is(VillagerProfession.TOOLSMITH) || profession.is(VillagerProfession.MASON))) continue;
			var job = villager.getBrain().getMemory(MemoryModuleType.JOB_SITE);
			if (job.isPresent() && job.get().dimension() == level.dimension()
					&& job.get().pos().distSqr(anvil) <= VanillaPlusConfig.artisanRadius * VanillaPlusConfig.artisanRadius
					&& villager.distanceToSqr(anvil.getX() + .5, anvil.getY() + .5, anvil.getZ() + .5) <= VanillaPlusConfig.artisanRadius * VanillaPlusConfig.artisanRadius
					&& validJob(server, villager, job.get().pos())) return true;
		}
		return false;
	}

	static boolean validJob(ServerLevel level, Villager villager, BlockPos pos) {
		return level.hasChunkAt(pos) && !level.getBlockState(pos).isAir()
				&& level.getPoiManager().getType(pos).filter(villager.getVillagerData().profession().value().heldJobSite()).isPresent();
	}

	public static Item material(Villager v) {
		String profession = v.getVillagerData().profession().unwrapKey().orElseThrow().identifier().getPath();
		return switch (profession) {
			case "mason", "armorer", "weaponsmith", "toolsmith" -> v.getY() < 0 ? Items.COBBLED_DEEPSLATE : Items.STONE;
			case "farmer" -> Items.HAY_BLOCK;
			case "shepherd" -> Items.WOOL.white();
			case "cleric" -> Items.SOUL_SAND;
			case "librarian", "cartographer" -> Items.BOOKSHELF;
			case "fisherman" -> Items.PRISMARINE;
			case "leatherworker", "butcher" -> Items.TERRACOTTA;
			default -> v.level().getBiome(v.blockPosition()).is(net.minecraft.tags.BiomeTags.IS_TAIGA) ? Items.SPRUCE_LOG : Items.OAK_LOG;
		};
	}

	public static void acceptOrder(ServerLevel level, BlockPos pos, Villager v) {
		if (!(level.getBlockEntity(pos) instanceof BarrelBlockEntity barrel)) return;
		EcologyData data = EcologyData.get(level);
		String key = "order_" + pos.asLong();
		if (data.values.contains(key)) return;
		// v0.12 design 3.4/6.2: a commission may only be taken up by a player who
		// has actually traded with a master of this profession. Nothing is taken
		// from the barrel without such a customer, so a missing knowledge can
		// never swallow the payment - the escrow simply waits.
		String profession = v.getVillagerData().profession().unwrapKey()
				.map(professionKey -> professionKey.identifier().getPath()).orElse(null);
		if (profession == null) return;
		java.util.UUID customer = authorisedCustomer(level, pos, profession, v);
		if (customer == null) return;
		for (int i = 0; i < barrel.getContainerSize(); i++) {
			if (!barrel.getItem(i).is(Items.EMERALD_BLOCK)) continue;
			CompoundTag order = new CompoundTag();
			order.putLong("pos", pos.asLong());
			order.putLong("due", (Math.floorDiv(level.getOverworldClockTime(), 24000) + 1) * 24000 + 2000);
			order.putString("item", BuiltInRegistries.ITEM.getKey(material(v)).toString());
			order.putString("customer", customer.toString());
			data.values.put(key, order);
			data.values.remove("customer_" + pos.asLong());
			data.orders.add(key);
			data.setDirty();
			barrel.removeItem(i, 1);
			barrel.setChanged();
			return;
		}
	}

	/** The customer explicitly linked this master's job-site barrel through the commission menu. */
	private static java.util.UUID authorisedCustomer(ServerLevel level, BlockPos pos, String profession, Villager master) {
		var request = EcologyData.get(level).values.getCompoundOrEmpty("customer_" + pos.asLong());
		if (!request.getStringOr("master", "").equals(master.getUUID().toString())
				|| !request.getStringOr("profession", "").equals(profession)) return null;
		try {
			java.util.UUID customer = java.util.UUID.fromString(request.getStringOr("player", ""));
			var state = com.vanillaplus.knowledge.KnowledgeData.get(level.getServer()).state(customer);
			return state.events().contains(KnowledgeIds.eventMasterTrade(profession)) ? customer : null;
		} catch (IllegalArgumentException ignored) { return null; }
	}

	public static void deliverOrders(ServerLevel level) {
		EcologyData data = EcologyData.get(level);
		for (String key : List.copyOf(data.orders)) {
			var order = data.values.getCompoundOrEmpty(key);
			BlockPos pos = BlockPos.of(order.getLongOr("pos", 0));
			if (level.getOverworldClockTime() < order.getLongOr("due", Long.MAX_VALUE) || !level.hasChunkAt(pos)) continue;
			if (!(level.getBlockEntity(pos) instanceof BarrelBlockEntity barrel)) { cancelOrder(level, pos); continue; }
			ItemStack result = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(order.getStringOr("item", "minecraft:oak_log"))), 64);
			int space = 0;
			for (int i = 0; i < barrel.getContainerSize(); i++) {
				ItemStack slot = barrel.getItem(i);
				if (slot.isEmpty()) space += 64;
				else if (ItemStack.isSameItemSameComponents(slot, result)) space += Math.max(0, slot.getMaxStackSize() - slot.getCount());
			}
			if (space < 64) continue; // Keep paid escrow until capacity is available.
			for (int i = 0; i < barrel.getContainerSize() && !result.isEmpty(); i++) {
				ItemStack slot = barrel.getItem(i);
				if (slot.isEmpty()) barrel.setItem(i, result.split(Math.min(64, result.getCount())));
				else if (ItemStack.isSameItemSameComponents(slot, result)) {
					int count = Math.min(result.getCount(), Math.max(0, slot.getMaxStackSize() - slot.getCount()));
					slot.grow(count); result.shrink(count);
				}
			}
			barrel.setChanged(); data.values.remove(key); data.orders.remove(key); data.setDirty();
			try {
				KnowledgeManager.record(level.getServer(), java.util.UUID.fromString(order.getStringOr("customer", "")), KnowledgeIds.EVENT_MASTER_DELIVERY);
			} catch (IllegalArgumentException ignored) { /* Old orders lack an owner; do not invent one. */ }
		}
	}

	public static void cancelOrder(ServerLevel level, BlockPos pos) {
		EcologyData data = EcologyData.get(level);
		String key = "order_" + pos.asLong();
		if (data.values.contains("customer_" + pos.asLong())) { data.values.remove("customer_" + pos.asLong()); data.setDirty(); }
		if (data.values.contains(key)) {
			data.values.remove(key); data.orders.remove(key); data.setDirty();
			net.minecraft.world.Containers.dropItemStack(level, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, new ItemStack(Items.EMERALD_BLOCK));
		}
	}
}
