package com.vanillaplus.trim;

import com.vanillaplus.VanillaPlusMod;
import com.vanillaplus.config.VanillaPlusConfig;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Applies functional trim attribute bonuses to server players.
 *
 * <p>Implementation follows the user-approved approach: recompute on server
 * player ticks and add/remove attribute modifiers incrementally.
 */
public final class TrimAttributeManager {
	private TrimAttributeManager() {
	}

	private static final Identifier REACH_BLOCK = VanillaPlusMod.id("trim_reach_block");
	private static final Identifier REACH_ENTITY = VanillaPlusMod.id("trim_reach_entity");
	private static final Identifier ATTACK_SPEED = VanillaPlusMod.id("trim_attack_speed");
	private static final Identifier KNOCKBACK_RESISTANCE = VanillaPlusMod.id("trim_knockback_resistance");
	private static final Identifier LUCK = VanillaPlusMod.id("trim_luck");

	private static final Map<UUID, TrimCounts> LAST_COUNTS = new ConcurrentHashMap<>();

	public static void init() {
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			// The player entity is null when a connection is dropped before the
			// player is set up (login-phase kick, handshake failure).
			if (handler.player != null) {
				clear(handler.player.getUUID());
			}
		});
		// Respawn creates a fresh entity without the runtime modifiers; drop the
		// cache so update() re-applies them instead of seeing "no change".
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) ->
				clear(oldPlayer.getUUID()));
	}

	public static void clear(UUID player) {
		LAST_COUNTS.remove(player);
	}

	public static void update(ServerPlayer player) {
		TrimCounts counts = FunctionalTrimHelper.from(player);
		TrimCounts last = LAST_COUNTS.put(player.getUUID(), counts);
		if (counts.equals(last)) {
			// Unchanged since last tick: the modifiers already sit on the
			// attribute instances and nothing else writes these ids, so the
			// per-tick work stops at the rebuild comparison (P2-3).
			return;
		}
		if (last != null) {
			// State change: tear the previous contributions down first so a
			// direction change (e.g. 2 copper -> 0) cannot leave a stale bonus.
			// The initial tick (last == null) arrives on a fresh join where the
			// modifiers cannot pre-exist.
			removeAll(player);
		}

		applyModifier(player, Attributes.BLOCK_INTERACTION_RANGE, REACH_BLOCK,
				counts.copper() * VanillaPlusConfig.trimReachPerPiece, AttributeModifier.Operation.ADD_VALUE);
		applyModifier(player, Attributes.ENTITY_INTERACTION_RANGE, REACH_ENTITY,
				counts.copper() * VanillaPlusConfig.trimReachPerPiece, AttributeModifier.Operation.ADD_VALUE);
		applyModifier(player, Attributes.ATTACK_SPEED, ATTACK_SPEED,
				counts.redstone() * VanillaPlusConfig.trimAttackSpeedPerPiece, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		applyModifier(player, Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK_RESISTANCE,
				counts.ironNetherite() * VanillaPlusConfig.trimKnockbackResistancePerPiece, AttributeModifier.Operation.ADD_VALUE);
		applyModifier(player, Attributes.LUCK, LUCK,
				counts.emerald() * VanillaPlusConfig.trimLuckPerPiece, AttributeModifier.Operation.ADD_VALUE);
	}

	private static void removeAll(ServerPlayer player) {
		remove(player, Attributes.BLOCK_INTERACTION_RANGE, REACH_BLOCK);
		remove(player, Attributes.ENTITY_INTERACTION_RANGE, REACH_ENTITY);
		remove(player, Attributes.ATTACK_SPEED, ATTACK_SPEED);
		remove(player, Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK_RESISTANCE);
		remove(player, Attributes.LUCK, LUCK);
	}

	private static void remove(ServerPlayer player,
			Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, Identifier id) {
		AttributeInstance instance = player.getAttribute(attribute);
		if (instance != null) {
			instance.removeModifier(id);
		}
	}

	private static void applyModifier(
			ServerPlayer player,
			Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
			Identifier id,
			double amount,
			AttributeModifier.Operation operation) {
		AttributeInstance instance = player.getAttribute(attribute);
		if (instance == null) {
			return;
		}

		if (amount != 0.0) {
			instance.addOrReplacePermanentModifier(new AttributeModifier(id, amount, operation));
		}
	}
}
