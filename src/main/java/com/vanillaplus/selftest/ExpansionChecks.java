package com.vanillaplus.selftest;

import com.mojang.authlib.GameProfile;
import com.vanillaplus.VanillaPlusMod;
import com.vanillaplus.expansion.*;
import com.vanillaplus.item.ModItems;
import com.vanillaplus.util.EntityDataHelper;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.npc.villager.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.item.enchantment.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;

/** Real server hooks, scratch blocks and fake players; never runs during normal play. */
final class ExpansionChecks {
	private static void require(boolean value, String message) { if (!value) throw new AssertionError(message); }
	private static ServerPlayer player(MinecraftServer server) {
		var p = new ServerPlayer(server, server.overworld(), new GameProfile(java.util.UUID.randomUUID(), "VPExpansion"), ClientInformation.createDefault());
		p.connection = new net.minecraft.server.network.ServerGamePacketListenerImpl(server,
				new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND), p,
				net.minecraft.server.network.CommonListenerCookie.createInitial(p.getGameProfile(), false)) {
			@Override public void send(net.minecraft.network.protocol.Packet<?> packet) {}
		};
		p.setPos(6.5, 130, 6.5);
		return p;
	}
	static String recipes(MinecraftServer server) {
		var level = server.overworld();
		var input = new SmithingRecipeInput(ItemStack.EMPTY, new ItemStack(Items.SHIELD), new ItemStack(Items.HEAVY_CORE));
		var recipe = server.getRecipeManager().getRecipeFor(RecipeType.SMITHING, input, level).orElseThrow();
		var shield = recipe.value().assemble(input);
		require(shield.is(ModItems.BULWARK_SHIELD) && shield.getMaxDamage() == 672, "template-free bulwark recipe and durability");
		require(shield.has(DataComponents.BLOCKS_ATTACKS), "shield blocking component");
		var craft = CraftingInput.of(2, 1, java.util.List.of(new ItemStack(Items.HONEYCOMB), new ItemStack(Items.TORCH)));
		require(server.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, craft, level).orElseThrow().value().assemble(craft).is(ModItems.WATERPROOF_TORCH), "waterproof recipe");
		require(new ItemStack(Items.SNOWBALL).getMaxStackSize() == 64, "snowball stack limit");
		return "native smithing without template, waterproof crafting, functional shield, snowballs x64";
	}
	static String orders(MinecraftServer server) {
		var level = server.overworld(); var pos = new BlockPos(6, 129, 6);
		var old = level.getBlockState(pos); require(old.isAir(), "scratch air");
		var v = EntityTypes.VILLAGER.create(level, EntitySpawnReason.TRIGGERED);
		v.setPos(6.5, 130, 6.5);
		try {
			level.setBlock(pos, Blocks.BARREL.defaultBlockState(), 3);
			var barrel = (net.minecraft.world.level.block.entity.BarrelBlockEntity) level.getBlockEntity(pos);
			barrel.setItem(0, new ItemStack(Items.EMERALD_BLOCK, 2));
			SettlementEcology.acceptOrder(level, pos, v); SettlementEcology.acceptOrder(level, pos, v);
			require(barrel.getItem(0).getCount() == 1, "one pending order consumes exactly one block");
			var data = EcologyData.get(level); String key = "order_" + pos.asLong();
			var encoded = EcologyData.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, data).getOrThrow();
			require(EcologyData.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, encoded).getOrThrow().values.contains(key), "pending survives codec reload");
			SettlementEcology.deliverOrders(level); require(data.values.contains(key), "not delivered on purchase day");
			var order = data.values.getCompoundOrEmpty(key); order.putLong("due", level.getOverworldClockTime()); data.values.put(key, order);
			for (int i = 0; i < barrel.getContainerSize(); i++) barrel.setItem(i, new ItemStack(Items.COBBLESTONE, 64));
			SettlementEcology.deliverOrders(level); require(data.values.contains(key), "full barrel preserves escrow");
			barrel.setItem(0, ItemStack.EMPTY); SettlementEcology.deliverOrders(level);
			require(!data.values.contains(key) && barrel.getItem(0).getCount() == 64 && barrel.getItem(0).is(SettlementEcology.material(v)), "atomic stack delivery");
			SettlementEcology.deliverOrders(level); require(barrel.getItem(0).getCount() == 64, "no duplicate delivery");
			barrel.clearContent(); return "single payment, persistence, next-day gate, full-barrel escrow, exactly 64 once";
		} finally { level.setBlock(pos, old, 3); v.discard(); }
	}
	static String souls(MinecraftServer server) {
		var level = server.overworld(); var pos = new BlockPos(6, 129, 6); var old = level.getBlockState(pos);
		require(old.isAir(), "scratch air"); var p = player(server);
		try {
			level.setBlock(pos, Blocks.CAULDRON.defaultBlockState(), 3);
			require(SoulFission.absorb(level, pos.below(), 21), "absorb soul XP");
			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE, 4));
			var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
			net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.invoker().interact(p, level, InteractionHand.MAIN_HAND, hit);
			require(p.getMainHandItem().getCount() == 1 && p.getInventory().countItem(Items.EXPERIENCE_BOTTLE) == 3, "batch consumes three bottles for 21 XP");
			require(SoulFission.stored(level, pos) == 0 && level.getBlockState(pos).is(Blocks.CAULDRON), "drained cauldron");
			SoulFission.absorb(level, pos.below(), 7); level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
			require(SoulFission.stored(level, pos) == 0, "destroyed cauldron forgets XP");
			level.setBlock(pos, Blocks.WATER_CAULDRON.defaultBlockState(), 3);
			require(!SoulFission.absorb(level, pos.below(), 7), "ordinary water is not liquid XP");
			return "real use callback batches bottles, conserves XP, clears destruction, rejects ordinary water";
		} finally { level.setBlock(pos, old, 3); }
	}
	static String curses(MinecraftServer server) {
		var level = server.overworld(); var p = player(server); var pos = new BlockPos(6, 129, 6);
		var old = level.getBlockState(pos); var below = level.getBlockState(pos.below());
		var registry = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		var gear = new ItemStack(Items.DIAMOND_CHESTPLATE);
		gear.enchant(registry.getOrThrow(Enchantments.BINDING_CURSE), 1); gear.enchant(registry.getOrThrow(Enchantments.VANISHING_CURSE), 1); gear.enchant(registry.getOrThrow(Enchantments.PROTECTION), 4);
		p.experienceLevel = 20;
		try {
			level.setBlock(pos.below(), Blocks.SOUL_CAMPFIRE.defaultBlockState(), 3);
			level.setBlock(pos, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3), 3);
			var interaction = ((net.minecraft.core.cauldron.CauldronInteraction.Dispatcher) net.minecraft.core.cauldron.CauldronInteractions.WATER).get(gear);
			interaction.interact(level.getBlockState(pos), level, pos, p, InteractionHand.MAIN_HAND, gear);
			require(gear.getEnchantments().size() == 3 && p.experienceLevel == 20, "archaeology gate");
			var advancement = server.getAdvancements().get(VanillaPlusMod.id("unlock/cauldron_archeology"));
			for (String c : advancement.value().criteria().keySet()) p.getAdvancements().award(advancement, c);
			p.experienceLevel = 14; interaction.interact(level.getBlockState(pos), level, pos, p, InteractionHand.MAIN_HAND, gear);
			require(gear.getEnchantments().size() == 3 && p.experienceLevel == 14, "insufficient XP atomic refusal");
			p.experienceLevel = 20; interaction.interact(level.getBlockState(pos), level, pos, p, InteractionHand.MAIN_HAND, gear);
			require(gear.getEnchantments().size() == 1 && EnchantmentHelper.getItemEnchantmentLevel(registry.getOrThrow(Enchantments.PROTECTION), gear) == 4 && p.experienceLevel == 5, "only curses removed, exactly 15 levels");
			require(CurseEcology.probability(80, 3) > CurseEcology.probability(0, 0) && CurseEcology.probability(10000, 10000) <= .8, "bounded increasing curse probability");
			return "archaeology gate, 14-level refusal, both curses removed, Protection IV preserved, cost 15";
		} finally { level.setBlock(pos, old, 3); level.setBlock(pos.below(), below, 3); }
	}
	static String tactical(MinecraftServer server) throws Exception {
		var level = server.overworld(); var creeper = EntityTypes.CREEPER.create(level, EntitySpawnReason.TRIGGERED);
		creeper.setPos(6.5, 130, 6.5); creeper.setSwellDir(1); creeper.setTicksFrozen(140);
		var ball = new net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball(level, creeper, new ItemStack(Items.SNOWBALL));
		var hit = ball.getClass().getDeclaredMethod("onHitEntity", EntityHitResult.class); hit.setAccessible(true); hit.invoke(ball, new EntityHitResult(creeper));
		require(TacticalCombat.stunned(creeper) && creeper.getSwellDir() < 0, "snowball interrupts fuse");
		require(TacticalCombat.until(creeper, "vp_stagger") - level.getGameTime() == 6 && TacticalCombat.until(creeper, "vp_frozen_until") - level.getGameTime() == 60, "6 tick stun and 60 tick freeze");
		var shulker = EntityTypes.SHULKER.create(level, EntitySpawnReason.TRIGGERED); shulker.setPos(6, 130, 6);
		TacticalCombat.expose(shulker); ((com.vanillaplus.mixin.ShulkerAccessor) shulker).vanillaplus$peek(0);
		var peek = Shulker.class.getDeclaredMethod("getRawPeekAmount"); peek.setAccessible(true);
		require((int) peek.invoke(shulker) == 100, "exposure prevents closing shell");
		float before = shulker.getHealth(); shulker.hurtServer(level, OceanRelic.electric(level, creeper), 3);
		require(Math.abs(before - shulker.getHealth() - 6) < .01, "exposed target takes double damage");
		creeper.discard(); ball.discard(); shulker.discard();
		return "real projectile hit interrupts creeper, 6t stagger/60t freeze, forced shell opening and x2 damage";
	}
	static String waterproof(MinecraftServer server) {
		var level = server.overworld(); var pos = new BlockPos(6, 129, 6); var old = level.getBlockState(pos); var support = level.getBlockState(pos.west());
		try {
			level.setBlock(pos.west(), Blocks.STONE.defaultBlockState(), 3);
			var state = ExpansionItems.WATERPROOF_TORCH.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING, Direction.EAST).setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED, true);
			level.setBlock(pos, state, 3);
			require(state.canSurvive(level, pos) && state.getLightEmission() == 15 && state.getFluidState().is(net.minecraft.tags.FluidTags.WATER), "underwater wall attachment and full light");
			require(!state.canBeReplaced(net.minecraft.world.level.material.Fluids.FLOWING_WATER), "flow cannot replace torch");
			return "waterlogged wall placement, light 15 and flow replacement immunity";
		} finally { level.setBlock(pos, old, 3); level.setBlock(pos.west(), support, 3); }
	}
	static String settlement(MinecraftServer server) throws Exception {
		var level = server.overworld(); var pos = new BlockPos(6, 129, 6); var smith = pos.east();
		var old = level.getBlockState(pos); var oldSmith = level.getBlockState(smith);
		var worker = EntityTypes.VILLAGER.create(level, EntitySpawnReason.TRIGGERED);
		worker.setPos(8.5, 130, 6.5); worker.setVillagerData(worker.getVillagerData().withProfession(level.registryAccess(), VillagerProfession.MASON));
		worker.getBrain().setMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.JOB_SITE, GlobalPos.of(level.dimension(), smith));
		level.addFreshEntity(worker);
		var p = player(server); p.experienceLevel = 1000;
		try {
			level.setBlock(smith, Blocks.STONECUTTER.defaultBlockState(), 3); level.setBlock(pos, Blocks.DAMAGED_ANVIL.defaultBlockState(), 3);
			require(SettlementEcology.artisanAt(level, pos), "claimed mason jobsite enables anvil benefit");
			var menu = new net.minecraft.world.inventory.AnvilMenu(1, p.getInventory(), net.minecraft.world.inventory.ContainerLevelAccess.create(level, pos));
			var inputs = ((com.vanillaplus.mixin.ItemCombinerMenuAccessor) menu).getInputSlots();
			var outputs = ((com.vanillaplus.mixin.ItemCombinerMenuAccessor) menu).getResultSlots();
			var take = menu.getClass().getDeclaredMethod("onTake", net.minecraft.world.entity.player.Player.class, ItemStack.class); take.setAccessible(true);
			for (int i = 0; i < 32; i++) {
				var sword = new ItemStack(Items.DIAMOND_SWORD); sword.setDamageValue(1300);
				inputs.setItem(0, sword); inputs.setItem(1, new ItemStack(Items.DIAMOND, 4)); menu.createResult();
				require(menu.getCost() == 2 && !outputs.getItem(0).isEmpty(), "4-level repair discounted to 2");
				take.invoke(menu, p, outputs.getItem(0).copy());
				require(level.getBlockState(pos).is(Blocks.DAMAGED_ANVIL), "taking repair cannot destroy damaged anvil");
			}
			var enclosed = worker.blockPosition(); var blocks = new java.util.HashMap<BlockPos, net.minecraft.world.level.block.state.BlockState>();
			try {
				for (Direction d : Direction.Plane.HORIZONTAL) for (int y = 0; y < 2; y++) {
					var wall = enclosed.relative(d).above(y); blocks.put(wall, level.getBlockState(wall)); level.setBlock(wall, Blocks.STONE.defaultBlockState(), 3);
				}
				require(SettlementEcology.penalized(worker), "1x1 enclosure triggers strike");
				var restock = Villager.class.getDeclaredMethod("canRestock"); restock.setAccessible(true);
				require(!(boolean) restock.invoke(worker), "vanilla restock actually disabled");
			} finally { blocks.forEach((b, s) -> level.setBlock(b, s, 3)); }
			return "claimed mason, 32 discounted real anvil takes without decay, confinement cancels restock";
		} finally { worker.discard(); level.setBlock(pos, old, 3); level.setBlock(smith, oldSmith, 3); }
	}
	static String ocean(MinecraftServer server) throws Exception {
		var level = server.overworld(); var p = player(server);
		var near = EntityTypes.COW.create(level, EntitySpawnReason.TRIGGERED); var edge = EntityTypes.COW.create(level, EntitySpawnReason.TRIGGERED); var dry = EntityTypes.COW.create(level, EntitySpawnReason.TRIGGERED);
		near.setPos(10, 130, 6.5); edge.setPos(14.9, 130, 6.5); dry.setPos(30, 130, 6.5);
		level.addFreshEntity(near); level.addFreshEntity(edge); level.addFreshEntity(dry);
		try {
			p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.CONDUIT)); OceanRelic.applyAura(level, p);
			require(OceanRelic.wet(near) && !OceanRelic.wet(edge), "mobile aura has radius 8");
			TacticalCombat.mark(edge, "vp_wet", level.getGameTime() + 20);
			OceanRelic.chain(level, near, p);
			require(TacticalCombat.stunned(near) && TacticalCombat.stunned(edge) && !TacticalCombat.stunned(dry), "chain states near=" + TacticalCombat.stunned(near) + " edge=" + TacticalCombat.stunned(edge) + " dry=" + TacticalCombat.stunned(dry));
			var trident = new ItemStack(Items.TRIDENT); trident.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.IMPALING), 5);
			p.setItemInHand(InteractionHand.MAIN_HAND, trident);
			var absorb = LivingEntity.class.getDeclaredMethod("getDamageAfterArmorAbsorb", net.minecraft.world.damagesource.DamageSource.class, float.class); absorb.setAccessible(true);
			float wet = (float) absorb.invoke(near, p.damageSources().playerAttack(p), 4f), normal = (float) absorb.invoke(dry, p.damageSources().playerAttack(p), 4f);
			require(Math.abs(wet - normal - 12.5) < .01, "Impaling V adds 12.5 after armor only for wet target");
			return "8-block aura, wet-chain traversal and stun, dry exclusion, post-armor Impaling V bonus";
		} finally { near.discard(); edge.discard(); dry.discard(); }
	}
	static String bulwark(MinecraftServer server) throws Exception {
		var level = server.overworld(); var p = player(server); var shield = new ItemStack(ModItems.BULWARK_SHIELD);
		p.setItemInHand(InteractionHand.OFF_HAND, shield); p.startUsingItem(InteractionHand.OFF_HAND);
		var remaining = LivingEntity.class.getDeclaredField("useItemRemaining"); remaining.setAccessible(true); remaining.setInt(p, shield.getUseDuration(p) - 6);
		require(TacticalCombat.bulwark(p), "raised heavy shield recognized after vanilla delay");
		shield.get(DataComponents.BLOCKS_ATTACKS).disable(level, p, 5, shield);
		require(p.isUsingItem() && !p.getCooldowns().isOnCooldown(shield), "axe disable cannot stop blocking");
		p.setDeltaMovement(1, 0, 1); var before = p.position(); p.travel(new Vec3(1, 0, 1));
		require(p.position().x == before.x && p.position().z == before.z, "raised shield roots horizontal movement");
		var ravager = EntityTypes.RAVAGER.create(level, EntitySpawnReason.TRIGGERED); ravager.setPos(p.getX(), p.getY(), p.getZ() + 2);
		var block = LivingEntity.class.getDeclaredMethod("blockUsingItem", ServerLevel.class, LivingEntity.class, net.minecraft.world.damagesource.DamageSource.class, float.class); block.setAccessible(true);
		block.invoke(p, level, ravager, ravager.damageSources().mobAttack(ravager), 12f);
		require(TacticalCombat.until(ravager, "vp_stagger") - level.getGameTime() == 40, "ravager stagger lasts exactly 2 seconds");
		ravager.discard(); p.stopUsingItem();
		return "actual disable hook, rooted travel, ravager block callback and 40t stagger";
	}
	static String reflections(MinecraftServer server) throws Exception {
		var level = server.overworld(); var p = player(server); var sword = new ItemStack(Items.DIAMOND_SWORD); p.setItemInHand(InteractionHand.MAIN_HAND, sword); p.setYRot(0);
		var shooter = EntityTypes.SHULKER.create(level, EntitySpawnReason.TRIGGERED); shooter.setPos(p.getX(), p.getY(), p.getZ() + 4);
		var bullet = new net.minecraft.world.entity.projectile.ShulkerBullet(level, shooter, p, Direction.Axis.Y); bullet.setPos(p.getX(), p.getY() + 1, p.getZ() + 1);
		var hit = bullet.getClass().getDeclaredMethod("onHitEntity", EntityHitResult.class); hit.setAccessible(true);
		try {
			com.vanillaplus.combat.CombatManager.onUseSword(p, sword); float hp = p.getHealth(); hit.invoke(bullet, new EntityHitResult(p));
			require(p.getHealth() == hp && !p.hasEffect(net.minecraft.world.effect.MobEffects.LEVITATION), "parried bullet causes no damage or levitation");
			var rounds = level.getEntitiesOfClass(net.minecraft.world.entity.projectile.ShulkerBullet.class, p.getBoundingBox().inflate(8), b -> EntityDataHelper.getBoolean(b, "vp_reflected", false));
			require(rounds.size() == 1, "one reflected projectile spawned"); hit.invoke(rounds.getFirst(), new EntityHitResult(shooter));
			require(TacticalCombat.exposed(shooter) && !shooter.hasEffect(net.minecraft.world.effect.MobEffects.LEVITATION), "return hit exposes source without levitation"); rounds.forEach(Entity::discard);
			var guardian = EntityTypes.ELDER_GUARDIAN.create(level, EntitySpawnReason.TRIGGERED); guardian.setPos(p.getX(), p.getY(), p.getZ() + 5); guardian.setTarget(p); EntityDataHelper.putBoolean(guardian, "vp_ocean_relic", true);
			var type = Class.forName("net.minecraft.world.entity.monster.Guardian$GuardianAttackGoal"); var constructor = type.getDeclaredConstructor(Guardian.class); constructor.setAccessible(true); var goal = constructor.newInstance(guardian);
			var time = type.getDeclaredField("attackTime"); time.setAccessible(true); time.setInt(goal, guardian.getAttackDuration() - 1);
			com.vanillaplus.combat.CombatManager.clear(p.getUUID()); com.vanillaplus.combat.CombatManager.onUseSword(p, sword);
			float guardianHp = guardian.getHealth(); var tick = type.getDeclaredMethod("tick"); tick.setAccessible(true); tick.invoke(goal);
			require(guardian.getHealth() < guardianHp && p.getHealth() == hp, "last-tick boiling laser reflected into guardian");
			var dropsBefore = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, guardian.getBoundingBox().inflate(4)).stream().map(Entity::getId).collect(java.util.stream.Collectors.toSet());
			var drop = LivingEntity.class.getDeclaredMethod("dropCustomDeathLoot", ServerLevel.class, net.minecraft.world.damagesource.DamageSource.class, boolean.class); drop.setAccessible(true); drop.invoke(guardian, level, p.damageSources().playerAttack(p), true);
			var drops = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, guardian.getBoundingBox().inflate(4), e -> !dropsBefore.contains(e.getId()));
			require(drops.stream().filter(e -> e.getItem().is(Items.HEART_OF_THE_SEA)).mapToInt(e -> e.getItem().getCount()).sum() == 1
					&& drops.stream().filter(e -> e.getItem().is(Items.SPONGE)).mapToInt(e -> e.getItem().getCount()).sum() == 64, "guardian guaranteed heart and 64 sponge");
			drops.forEach(Entity::discard); guardian.discard();
			var window = new com.vanillaplus.combat.ParryState(p, sword); require(window.isWithin(p, 4), "window starts active"); p.tickCount += 4;
			require(!window.isWithin(p, 4), "special reflection expires at tick four");
			return "real bullet-hit and guardian-goal hooks: reflection, no levitation, shell exposure and laser return";
		} finally { com.vanillaplus.combat.CombatManager.clear(p.getUUID()); shooter.discard(); bullet.discard(); }
	}
	static String catalyst(MinecraftServer server) {
		var level = server.overworld(); var pos = new BlockPos(6, 129, 6); var old = level.getBlockState(pos); var above = level.getBlockState(pos.above());
		var mob = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.TRIGGERED); mob.setPos(7, 130, 6);
		try {
			level.setBlock(pos, Blocks.SCULK_CATALYST.defaultBlockState(), 3); level.setBlock(pos.above(), Blocks.CAULDRON.defaultBlockState(), 3);
			var catalyst = (net.minecraft.world.level.block.entity.SculkCatalystBlockEntity) level.getBlockEntity(pos);
			catalyst.getListener().handleGameEvent(level, net.minecraft.world.level.gameevent.GameEvent.ENTITY_DIE, net.minecraft.world.level.gameevent.GameEvent.Context.of(mob), mob.position());
			require(SoulFission.stored(level, pos.above()) > 0, "death listener routes actual mob XP into cauldron");
			require(catalyst.getListener().getSculkSpreader().getCursors().isEmpty() && mob.wasExperienceConsumed(), "no sculk cursors or duplicate experience");
			return "real catalyst death event diverts XP, suppresses sculk growth and marks XP consumed";
		} finally { level.setBlock(pos.above(), above, 3); level.setBlock(pos, old, 3); mob.discard(); }
	}
	static String municipality(MinecraftServer server) throws Exception {
		var level = server.overworld(); var pos = new BlockPos(6, 129, 6); var old = level.getBlockState(pos); var p = player(server);
		var workers = new java.util.ArrayList<Villager>();
		var clock = level.registryAccess().getOrThrow(net.minecraft.world.clock.WorldClocks.OVERWORLD);
		var clocks = (net.minecraft.world.clock.ServerClockManager) level.clockManager(); long previous = clocks.getTotalTicks(clock);
		try {
			for (int i = 0; i < 5; i++) {
				var worker = EntityTypes.VILLAGER.create(level, EntitySpawnReason.TRIGGERED); worker.setPos(7 + i, 130, 6);
				worker.setVillagerData(worker.getVillagerData().withProfession(level.registryAccess(), i == 4 ? VillagerProfession.MASON : VillagerProfession.FARMER));
				workers.add(worker); level.addFreshEntity(worker);
			}
			require(SettlementEcology.penalized(workers.getLast()), "80% monopoly affects minority profession too");
			var v = workers.getFirst(); var offer = v.getOffers().getFirst(); int original = offer.getCostA().getCount();
			var prices = Villager.class.getDeclaredMethod("updateSpecialPrices", net.minecraft.world.entity.player.Player.class); prices.setAccessible(true); prices.invoke(v, p);
			require(offer.getCostA().getCount() == Math.min(offer.getCostA().getMaxStackSize(), original * 2), "strike doubles actual merchant price");
			level.setBlock(pos, Blocks.BELL.defaultBlockState(), 3); v.getBrain().setMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.MEETING_POINT, GlobalPos.of(level.dimension(), pos));
			clocks.setTotalTicks(clock, Math.floorDiv(previous, 24000) * 24000 + 10000); level.players().add(p);
			SettlementEcology.tick(v, level);
			require(p.hasEffect(net.minecraft.world.effect.MobEffects.HASTE) && p.getEffect(net.minecraft.world.effect.MobEffects.HASTE).getAmplifier() == 0, "16:00 bell grants Haste I");
			return "80% profession monopoly, actual x2 offers, 16:00 meeting bell gives Haste I";
		} finally {
			level.players().remove(p); clocks.setTotalTicks(clock, previous); workers.forEach(Entity::discard); level.setBlock(pos, old, 3);
			var data = EcologyData.get(level); data.values.remove("bell_" + pos.asLong()); data.setDirty();
		}
	}
}
