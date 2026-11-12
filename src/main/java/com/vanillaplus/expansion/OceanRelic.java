package com.vanillaplus.expansion;

import com.vanillaplus.VanillaPlusMod;
import com.vanillaplus.config.VanillaPlusConfig;
import com.vanillaplus.item.ModItems;
import com.vanillaplus.util.EntityDataHelper;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;

import java.util.ArrayDeque;
import java.util.HashSet;

public final class OceanRelic {
	private OceanRelic() {}
	public static final ResourceKey<DamageType> ELECTRIC = ResourceKey.create(Registries.DAMAGE_TYPE, VanillaPlusMod.id("electric"));
	private static boolean conducting;
	public static DamageSource electric(ServerLevel level, Entity attacker) {
		return new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(ELECTRIC), attacker);
	}
	public static boolean wet(Entity entity) {
		return entity.isInWater() || entity.level().isRainingAt(entity.blockPosition())
				|| TacticalCombat.until(entity, "vp_wet") > entity.level().getGameTime();
	}
	public static boolean awakened(Entity entity) { return EntityDataHelper.getBoolean(entity, "vp_ocean_relic", false); }
	public static void tick(ServerLevel level) {
		for (var player : level.players()) applyAura(level, player);
	}
	public static void applyAura(ServerLevel level, LivingEntity player) {
		if (TacticalCombat.conduit(player)) {
			TacticalCombat.mark(player, "vp_wet", level.getGameTime() + 11);
			for (Entity entity : level.getEntities(player, player.getBoundingBox().inflate(8), e -> e.distanceToSqr(player) <= 64))
				TacticalCombat.mark(entity, "vp_wet", level.getGameTime() + 11);
		}
	}
	/** Flood fill the connected wet component, visiting each entity at most once. */
	public static void chain(ServerLevel level, Entity seed, Entity attacker) {
		if (conducting || !wet(seed) || TacticalCombat.until(seed, "vp_shock_cooldown") > level.getGameTime()) return;
		conducting = true;
		try {
			var queue = new ArrayDeque<Entity>(); var seen = new HashSet<Integer>();
			queue.add(seed); seen.add(seed.getId());
			while (!queue.isEmpty()) {
				Entity current = queue.removeFirst();
				boolean cooling = TacticalCombat.until(current, "vp_shock_cooldown") > level.getGameTime();
				double radius = VanillaPlusConfig.chainLightningRange;
				for (Entity other : level.getEntities(current, current.getBoundingBox().inflate(radius),
						e -> e.isAlive() && wet(e) && e.distanceToSqr(current) <= radius * radius)) {
					if (seen.add(other.getId())) queue.add(other);
				}
				if (cooling) continue;
				TacticalCombat.mark(current, "vp_shock_cooldown", level.getGameTime() + 20);
				if (current instanceof LivingEntity living) {
					TacticalCombat.stagger(living, (int) VanillaPlusConfig.chainLightningStaggerTicks);
					chainShock(level, living, attacker);
				}
				level.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK,
						current.getX(), current.getY() + .5, current.getZ(), 12, .4, .4, .4, .05);
			}
		} finally { conducting = false; }
	}
	/**
	 * Applies one chain shock. Only this chain application is made independent of
	 * the vanilla invulnerability window; other electric sources (the strengthened
	 * guardian's laser and grid) keep the ordinary rule. A victim still inside a
	 * window ({@code invulnerableTime > 10}) would otherwise settle only
	 * {@code amount - lastHurt}, or nothing at all, so its window and lastHurt are
	 * saved, the window is cleared to let hurtServer settle the full shock, and
	 * both values are restored in a finally block. The shock lands without
	 * spending the victim's existing window; a victim with no active window takes
	 * the ordinary hurt path, so the hit still opens vanilla's damage interval.
	 * The chain's own 20-tick anti-repeat stays on {@code vp_shock_cooldown}.
	 */
	private static void chainShock(ServerLevel level, LivingEntity victim, Entity attacker) {
		float amount = (float) VanillaPlusConfig.chainLightningDamage;
		if (victim.invulnerableTime > 10) {
			int savedInvulnerable = victim.invulnerableTime;
			float savedLastHurt = ((com.vanillaplus.mixin.LivingEntityAccessor) victim).getLastHurt();
			victim.invulnerableTime = 0;
			try {
				victim.hurtServer(level, electric(level, attacker), amount);
			} finally {
				victim.invulnerableTime = savedInvulnerable;
				((com.vanillaplus.mixin.LivingEntityAccessor) victim).setLastHurt(savedLastHurt);
			}
		} else {
			victim.hurtServer(level, electric(level, attacker), amount);
		}
	}
	/**
	 * 神殿唤醒的现有环境规则（design 5）：海绵房、潮涌核心、尖叫角，每座神殿
	 * 一次。v0.12 把它从"普通使用羊角"移进仪式选择界面，所以这里只提供查询与
	 * 执行两个入口，交互本身由 {@code GoatHornHandler} 负责。
	 */
	public static void init() {
		// 羊角交互改由仪式选择界面驱动；本类保留光环、连锁与唤醒的执行部分。
	}

	public record TempleTarget(BlockPos conduit, String key) {
	}
	public static TempleTarget templeTarget(ServerLevel level, ServerPlayer player) {
		return findTempleTarget(level, player);
	}

	/** Whether a temple wake is possible for this player right now. */
	public static boolean templeAwakeable(ServerLevel level, ServerPlayer player) {
		return findTempleTarget(level, player) != null;
	}

	private static TempleTarget findTempleTarget(ServerLevel level, ServerPlayer player) {
		if (player.isSpectator()
				|| !level.structureManager().getStructureWithPieceAt(player.blockPosition(),
						h -> h.is(BuiltinStructures.OCEAN_MONUMENT)).isValid()) {
			return null;
		}
		for (BlockPos pos : BlockPos.betweenClosed(player.blockPosition().offset(-8, -4, -8),
				player.blockPosition().offset(8, 4, 8))) {
			if (!level.getBlockState(pos).is(Blocks.CONDUIT)) continue;
			int sponges = 0;
			for (BlockPos nearby : BlockPos.betweenClosed(pos.offset(-3, -3, -3), pos.offset(3, 3, 3))) {
				var block = level.getBlockState(nearby);
				if (block.is(Blocks.SPONGE) || block.is(Blocks.WET_SPONGE)) sponges++;
			}
			if (sponges < 4) continue;
			var structure = level.structureManager().getStructureWithPieceAt(pos,
					h -> h.is(BuiltinStructures.OCEAN_MONUMENT));
			if (!structure.isValid()) continue;
			String key = "relic_" + structure.getChunkPos().pack();
			if (EcologyData.get(level).values.getBooleanOr(key, false)) continue;
			return new TempleTarget(pos.immutable(), key);
		}
		return null;
	}

	/**
	 * Spawns the strengthened elder guardian once per monument. Neither the core
	 * nor the horn is consumed, and the wake record stays independent of the
	 * structure-reset record (design 5).
	 */
	public static boolean wakeTemple(ServerPlayer player) {
		var horn = player.getMainHandItem();
		if (!horn.is(ModItems.RARE_GOAT_HORN) && !horn.is(Items.GOAT_HORN)) {
			horn = player.getOffhandItem();
		}
		return wakeTemple(player, horn);
	}

	public static boolean wakeTemple(ServerPlayer player, net.minecraft.world.item.ItemStack horn) {
		if (!(player.level() instanceof ServerLevel level)) return false;
		boolean screaming = horn.is(ModItems.RARE_GOAT_HORN) || (horn.is(Items.GOAT_HORN)
				&& horn.get(net.minecraft.core.component.DataComponents.INSTRUMENT) != null
				&& horn.get(net.minecraft.core.component.DataComponents.INSTRUMENT).instrument().unwrapKey()
						.map(k -> java.util.Set.of("admire_goat_horn", "call_goat_horn", "yearn_goat_horn",
								"dream_goat_horn").contains(k.identifier().getPath()))
						.orElse(false));
		if (!screaming) {
			return false;
		}
		TempleTarget target = findTempleTarget(level, player);
		if (target == null) {
			return false;
		}
		BlockPos pos = target.conduit();

		ElderGuardian boss = EntityTypes.ELDER_GUARDIAN.create(level, EntitySpawnReason.TRIGGERED);
		if (boss == null) {
			return false;
		}
		boolean space = false;
		for (BlockPos spawn : BlockPos.betweenClosed(pos.offset(-3, -2, -3), pos.offset(3, 2, 3))) {
			boss.setPos(spawn.getX() + .5, spawn.getY(), spawn.getZ() + .5);
			if (level.noCollision(boss)) {
				space = true;
				break;
			}
		}
		if (!space) {
			return false;
		}
		EntityDataHelper.putBoolean(boss, "vp_ocean_relic", true);
		boss.getAttribute(Attributes.MAX_HEALTH).setBaseValue(VanillaPlusConfig.relicGuardianHealth);
		boss.setHealth(boss.getMaxHealth());
		boss.setPersistenceRequired();
		boss.setTarget(player);
		boss.setCustomName(net.minecraft.network.chat.Component.translatable("entity.vanillaplus.relic_guardian"));
		boss.setCustomNameVisible(true);
		if (!level.addFreshEntity(boss)) {
			return false;
		}
		EcologyData data = EcologyData.get(level);
		data.values.putBoolean(target.key(), true);
		data.setDirty();
		level.playSound(null, pos, net.minecraft.sounds.SoundEvents.ELDER_GUARDIAN_CURSE,
				net.minecraft.sounds.SoundSource.HOSTILE, 2, .6f);
		return true;
	}
}
