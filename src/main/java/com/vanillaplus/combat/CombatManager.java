package com.vanillaplus.combat;

import com.vanillaplus.config.VanillaPlusConfig;
import com.vanillaplus.effect.ModEffectIds;
import com.vanillaplus.effect.ModEffects;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sword parry and shield changes (blueprint section 3.1).
 *
 * <p>User-approved values:
 * <ul>
 *   <li>Parry front arc: ±60° (dot >= 0.5).</li>
 *   <li>Shield passive durability: 1 point per 10 ticks.</li>
 *   <li>Shield movement slow: -50%.</li>
 * </ul>
 */
public final class CombatManager {
	private CombatManager() {
	}

	private static final Map<UUID, ParryState> PARRY_STATES = new ConcurrentHashMap<>();
	private static final Map<UUID, Integer> SHIELD_DURABILITY_COUNTERS = new ConcurrentHashMap<>();
	private static final Identifier SHIELD_SLOW = Identifier.fromNamespaceAndPath("vanillaplus", "shield_slow");
	/** Vanilla takes this many ticks of not swinging to reach full melee charge. */
	private static final int MELEE_CHARGE_TICKS = 20;

	public static void init() {
		UseItemCallback.EVENT.register((player, world, hand) -> {
			// Either hand: a sword raised in the offhand is a stance, not a
			// decoration (round-14 field report — the main-hand-only check made
			// offhand parries impossible).
			ItemStack raised = player.getItemInHand(hand);
			if (!world.isClientSide() && player instanceof ServerPlayer serverPlayer
					&& raised.is(ItemTags.SWORDS) && !raised.isBroken()) {
				onUseSword(serverPlayer, raised);
			}
			return InteractionResult.PASS;
		});

		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			if (handler.player != null) {
				clear(handler.player.getUUID());
			}
		});
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) ->
				clear(oldPlayer.getUUID()));
	}

	public static void clear(UUID player) {
		PARRY_STATES.remove(player);
		SHIELD_DURABILITY_COUNTERS.remove(player);
	}

	public static void onUseSword(ServerPlayer player, ItemStack sword) {
		if (!sword.is(ItemTags.SWORDS) || sword.isBroken() || hasFrenzy(player)) {
			return;
		}
		ParryState previous = PARRY_STATES.get(player.getUUID());
		if (previous != null && !previous.canReopen(player)) {
			return;
		}
		ParryState state = new ParryState(player, sword);
		PARRY_STATES.put(player.getUUID(), state);
		// Sync the stance to every client (round-15: the parry must ANIMATE)
		// through the vanilla synced-data slot ParryStance defines.
		ParryStance.mark(player, player.level().getGameTime(), state.hand());
		// Perceptible feedback (round-14 field report principle 1): a stance
		// the player cannot hear is a stance the player cannot trust. A short
		// parry-ready hiss plays at the player, server-side so every nearby
		// client hears it.
		if (player.level() instanceof net.minecraft.server.level.ServerLevel level) {
			level.playSound(null, player.blockPosition(),
					net.minecraft.sounds.SoundEvents.TRIDENT_RIPTIDE_1.value(),
					net.minecraft.sounds.SoundSource.PLAYERS, 0.4f, 1.6f);
		}
	}

	public static void tick(ServerPlayer player) {
		ParryState state = PARRY_STATES.get(player.getUUID());
		if (state != null && (state.isDone(player) || !state.holdsRaisedSword(player) || hasFrenzy(player))) {
			PARRY_STATES.remove(player.getUUID());
		}

		handleShield(player);
	}

	public static float handleDamage(ServerPlayer player, DamageSource source, float originalAmount) {
		ParryState state = PARRY_STATES.get(player.getUUID());
		if (state == null || hasFrenzy(player) || !isParriedAttack(source) || !isHoldingParriedSword(player, state)) {
			return originalAmount;
		}
		if (!isFront(player, source)) return originalAmount;

		boolean success = state.isActive(player) && isFront(player, source);

		if (success) {
			onParrySuccess(player, source);
			playParrySound(player, true);
			return originalAmount * (1.0f - VanillaPlusConfig.swordParrySuccessReduction);
		}

		if (state.isBlocking(player)) {
			onParryFail(player, state);
			playParrySound(player, false);
			return originalAmount * (1.0f - VanillaPlusConfig.swordParryFailReduction);
		}

		return originalAmount;
	}

	/** Specialized reflection consumes the same sword stance and requires its first four ticks. */
	public static boolean trySpecialParry(ServerPlayer player, DamageSource source) {
		ParryState state = PARRY_STATES.get(player.getUUID());
		if (state == null || hasFrenzy(player) || !state.isWithin(player, 4)
				|| !isHoldingParriedSword(player, state) || !isFront(player, source)) return false;
		onParrySuccess(player, source); playParrySound(player, true); return true;
	}

	/**
	 * Perceptible feedback (round-14 field report principle 1): the parry
	 * result must be audible at the moment it lands, or the 4-tick window is
	 * invisible to the player. Success rings like a deflected blow; the fail
	 * window thuds.
	 */
	private static void playParrySound(ServerPlayer player, boolean success) {
		if (player.level() instanceof net.minecraft.server.level.ServerLevel level) {
			net.minecraft.sounds.SoundEvent sound = success
					? net.minecraft.sounds.SoundEvents.SHIELD_BLOCK.value()
					: net.minecraft.sounds.SoundEvents.SHIELD_BREAK.value();
			level.playSound(null, player.blockPosition(), sound,
					net.minecraft.sounds.SoundSource.PLAYERS, 0.8f,
					success ? 1.3f : 0.8f);
		}
	}

	/**
	 * Blueprint 3.1 parries attacks — melee, ranged, projectiles and explosions
	 * alike. Environmental damage has no attacker to face: without this filter the
	 * fail window discounts fire ticks, magma floors, drowning and falls for free
	 * and wears the sword down while the player just stands there.
	 */
	private static boolean isParriedAttack(DamageSource source) {
		return source.getEntity() != null || source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION)
				&& source.getSourcePosition() != null;
	}

	/**
	 * The stance is held with the hand that raised it: vanilla hands both feed
	 * {@code getUsedItemHand}, but a snapshot raised in the offhand must not
	 * silently invalidate when the player also holds a different sword in the
	 * main hand, and vice versa (round-14: the old main-hand-only check broke
	 * offhand parries).
	 */
	private static boolean isHoldingParriedSword(ServerPlayer player, ParryState state) {
		return state.holdsRaisedSword(player);
	}

	private static boolean isSameUnbrokenSword(ItemStack snapshot, ItemStack current) {
		return ItemStack.isSameItem(snapshot, current)
				&& current.is(ItemTags.SWORDS)
				&& !current.isBroken();
	}



	private static boolean hasFrenzy(ServerPlayer player) {
		return player.hasEffect(ModEffects.holder(ModEffectIds.FRENZY));
	}

	private static boolean isFront(ServerPlayer player, DamageSource source) {
		Vec3 toSource;
		Entity direct = source.getDirectEntity();
		if (direct != null) {
			toSource = direct.position().subtract(player.getEyePosition()).normalize();
		} else if (source.getSourcePosition() != null) {
			toSource = source.getSourcePosition().subtract(player.getEyePosition()).normalize();
		} else {
			return false;
		}

		Vec3 facing = player.getLookAngle();
		return new Vec3(facing.x, 0, facing.z).normalize()
				.dot(new Vec3(toSource.x, 0, toSource.z).normalize()) >= 0.5;
	}

	private static void onParrySuccess(ServerPlayer player, DamageSource source) {
		PARRY_STATES.remove(player.getUUID());

		Entity attacker = source.getEntity();
		if (attacker == null) {
			return;
		}

		boolean melee = source.getDirectEntity() == attacker && attacker instanceof LivingEntity
				&& com.vanillaplus.alchemy.UnkindAlchemyHandler.isMeleeDamage(source);
		if (melee) {
			com.vanillaplus.expansion.TacticalCombat.stagger((LivingEntity) attacker,
					VanillaPlusConfig.swordParryAttackCooldownTicks);
			if (attacker instanceof ServerPlayer otherPlayer) {
				// Blueprint 3.1: the parried attacker gets attack recovery stagger.
				// Vanilla needs MELEE_CHARGE_TICKS for a full charge, so putting the
				// ticker short of that by the configured amount is the stagger.
				((com.vanillaplus.mixin.LivingEntityAccessor) otherPlayer)
						.setAttackStrengthTicker(
								Math.max(0, MELEE_CHARGE_TICKS - VanillaPlusConfig.swordParryAttackCooldownTicks));
			} else if (attacker instanceof LivingEntity living) {
				// Non-player living attackers get their melee cooldown reset via the
				// protected attackStrengthTicker field; handled by LivingEntityAccessor.
				((com.vanillaplus.mixin.LivingEntityAccessor) living).setAttackStrengthTicker(0);
			}
		} else {
			// Non-melee attackers receive a guaranteed knockback.
			Vec3 away = player.getLookAngle().scale(1.2).add(0, 0.4, 0);
			attacker.push(away);
		}
	}

	private static void onParryFail(ServerPlayer player, ParryState state) {
		player.getItemInHand(state.hand()).hurtAndBreak(2, player,
				state.hand() == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
	}

	private static void handleShield(ServerPlayer player) {
		AttributeInstance movementSpeed = player.getAttribute(Attributes.MOVEMENT_SPEED);
		if (movementSpeed == null) {
			return;
		}

		boolean blockingWithShield = !hasFrenzy(player) && player.isUsingItem()
				&& !player.getUseItem().isBroken() && player.getUseItem().has(DataComponents.BLOCKS_ATTACKS);

		if (blockingWithShield) {
			if (movementSpeed.getModifier(SHIELD_SLOW) == null) {
				movementSpeed.addOrReplacePermanentModifier(
						new AttributeModifier(SHIELD_SLOW, VanillaPlusConfig.shieldSlowAmount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
				);
			}

			int counter = SHIELD_DURABILITY_COUNTERS.merge(player.getUUID(), 1, Integer::sum);
			if (counter >= VanillaPlusConfig.shieldDurabilityIntervalTicks) {
				SHIELD_DURABILITY_COUNTERS.put(player.getUUID(), 0);
				ItemStack shield = player.getUseItem();
				EquipmentSlot slot = player.getUsedItemHand() == InteractionHand.MAIN_HAND
						? EquipmentSlot.MAINHAND
						: EquipmentSlot.OFFHAND;
				shield.hurtAndBreak(1, player, slot);
			}
		} else {
			movementSpeed.removeModifier(SHIELD_SLOW);
			SHIELD_DURABILITY_COUNTERS.remove(player.getUUID());
		}
	}
}
