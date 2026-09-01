package com.vanillaplus.crisis;

import com.vanillaplus.util.EntityDataHelper;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registers crisis changes from deaths and dimension changes.
 *
 * <p>Blueprint section 6.1: only hostile kills raise the shared value, a player
 * death takes a third of it away. Leader kills have their own increment
 * (section 6.3), below a boss kill but above a common hostile.
 */
public final class CrisisEvents {
	private CrisisEvents() {
	}

	private static final Map<UUID, ResourceKey<Level>> LAST_DIMENSION = new ConcurrentHashMap<>();

	public static void init() {
		ServerEntityEvents.ENTITY_LOAD.register((Entity entity, ServerLevel level) -> {
			if (!(entity instanceof ServerPlayer player)) {
				return;
			}
			ResourceKey<Level> current = player.level().dimension();
			ResourceKey<Level> previous = LAST_DIMENSION.put(player.getUUID(), current);
			if (previous == null) {
				return;
			}
			if (current == Level.NETHER && previous != Level.NETHER) {
				CrisisManager.onEvent(CrisisEvent.NETHER_ENTRY);
			} else if (current == Level.END && previous != Level.END) {
				CrisisManager.onEvent(CrisisEvent.END_ENTRY);
			}
		});

		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			// The player entity is null when a connection is dropped before the
			// player is set up (login-phase kick, handshake failure).
			if (handler.player != null) {
				LAST_DIMENSION.remove(handler.player.getUUID());
			}
		});

		ServerLivingEntityEvents.AFTER_DEATH.register((LivingEntity entity, DamageSource source) -> {
			if (entity.level().isClientSide()) {
				return;
			}

			if (entity instanceof ServerPlayer) {
				CrisisManager.onPlayerDeath();
				return;
			}

			// Blueprint 3.3: a leader always loses its trimmed equipment, whoever
			// killed it. Crisis credit stays with player kills only.
			boolean leader = entity instanceof Monster mob
					&& EntityDataHelper.getBoolean(mob, "vanillaplus_leader", false);
			if (leader) {
				dropLeaderEquipment((Mob) entity);
			}

			if (!(source.getEntity() instanceof ServerPlayer)) {
				return;
			}

			if (entity instanceof EnderDragon || entity instanceof WitherBoss) {
				CrisisManager.onEvent(CrisisEvent.BOSS_KILL);
			} else if (entity instanceof Monster) {
				CrisisManager.onEvent(leader ? CrisisEvent.LEADER_KILL : CrisisEvent.ZOMBIE_KILL);
			}
		});
	}

	/**
	 * Vanilla rolls a difficulty-based drop chance for worn equipment, so the
	 * leader helmet has to be forced out. The slot is cleared first: vanilla
	 * already cleared it whenever its own roll succeeded, and dropping again
	 * would duplicate the item.
	 */
	private static void dropLeaderEquipment(Mob mob) {
		if (!(mob.level() instanceof ServerLevel level)) {
			return;
		}
		ItemStack helm = mob.getItemBySlot(EquipmentSlot.HEAD);
		if (helm.isEmpty()) {
			return;
		}
		mob.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
		mob.spawnAtLocation(level, helm);
	}
}
