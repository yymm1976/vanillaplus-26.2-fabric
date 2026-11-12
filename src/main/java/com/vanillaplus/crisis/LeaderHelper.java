package com.vanillaplus.crisis;

import com.vanillaplus.VanillaPlusMod;
import com.vanillaplus.util.EntityDataHelper;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.PatrollingMonster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import net.minecraft.world.item.equipment.trim.TrimMaterials;
import net.minecraft.world.item.equipment.trim.TrimPattern;
import net.minecraft.world.item.equipment.trim.TrimPatterns;
import net.minecraft.world.level.ServerLevelAccessor;

import java.util.Set;

/**
 * Turns a naturally-spawning hostile mob into a leader when the crisis level
 * is high enough.
 *
 * <p>Blueprint section 3.3: leader types are redstone (frenzy), gold (iron
 * wall) and emerald (elite). Leaders wear a trimmed armor piece.
 */
public final class LeaderHelper {
	private LeaderHelper() {
	}

	/**
	 * Reasons that mean the world spawned the mob on its own. Anything else,
	 * most notably mob spawners and trial spawners, would let a player farm
	 * trimmed leader gear and leader-kill crisis value on demand.
	 */
	private static final Set<EntitySpawnReason> NATURAL_SPAWN_REASONS = Set.of(
			EntitySpawnReason.NATURAL,
			EntitySpawnReason.CHUNK_GENERATION,
			EntitySpawnReason.PATROL);

	public static void tryMakeLeader(Mob mob, ServerLevelAccessor levelAccessor, EntitySpawnReason reason) {
		if (!NATURAL_SPAWN_REASONS.contains(reason) || levelAccessor.isClientSide() || !(mob instanceof Monster)) {
			return;
		}
		if (EntityDataHelper.has(mob, "vanillaplus_leader")) {
			return;
		}
		if (!CrisisManager.shouldSpawnLeader(levelAccessor.getRandom())) {
			return;
		}

		if (mob instanceof PatrollingMonster patrolling) {
			patrolling.setPatrolLeader(true);
		}
		forceMakeLeader(mob, levelAccessor, levelAccessor.getRandom().nextInt(3));
	}

	public static void forceMakeLeader(Mob mob, ServerLevelAccessor levelAccessor, int type) {
		// Marking lives here so a leader is a leader whichever path made it:
		// the death drop and the crisis credit both key off this flag.
		EntityDataHelper.putBoolean(mob, "vanillaplus_leader", true);
		EntityDataHelper.putInt(mob, "vanillaplus_leader_type", type);

		var registries = levelAccessor.getLevel().registryAccess();
		var materials = registries.lookupOrThrow(Registries.TRIM_MATERIAL);
		var patterns = registries.lookupOrThrow(Registries.TRIM_PATTERN);

		ItemStack helmet = new ItemStack(type == 2 ? Items.DIAMOND_HELMET : Items.LEATHER_HELMET);
		switch (type) {
			case 0 -> {
				mob.addEffect(new MobEffectInstance(MobEffects.SPEED, Integer.MAX_VALUE, 1, false, false));
				mob.addEffect(new MobEffectInstance(MobEffects.STRENGTH, Integer.MAX_VALUE, 0, false, false));
				applyTrim(helmet, materials.getOrThrow(TrimMaterials.REDSTONE), patterns.getOrThrow(TrimPatterns.RAISER));
			}
			case 1 -> {
				// Blueprint 3.3: the gold leader pairs its resistance aura with high
				// knockback resistance on its own body (full immunity at +1).
				mob.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, Integer.MAX_VALUE, 1, false, false));
				applyKnockbackImmunity(mob);
				applyTrim(helmet, materials.getOrThrow(TrimMaterials.GOLD), patterns.getOrThrow(TrimPatterns.HOST));
			}
			default -> {
				// The elite keeps the regen aura but also gets the high-health trait:
				// +40 max health puts a common hostile at 60, in leader-boss territory.
				mob.addEffect(new MobEffectInstance(MobEffects.REGENERATION, Integer.MAX_VALUE, 0, false, false));
				mob.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, Integer.MAX_VALUE, 0, false, false));
				applyEliteHealth(mob);
				applyTrim(helmet, materials.getOrThrow(TrimMaterials.EMERALD), patterns.getOrThrow(TrimPatterns.EYE));
			}
		}

		mob.setItemSlot(EquipmentSlot.HEAD, helmet);
	}

	private static void applyKnockbackImmunity(Mob mob) {
		AttributeInstance knockbackResistance = mob.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
		if (knockbackResistance != null) {
			knockbackResistance.addOrReplacePermanentModifier(new AttributeModifier(
					VanillaPlusMod.id("leader_gold_knockback_immunity"), 1.0, AttributeModifier.Operation.ADD_VALUE));
		}
	}

	private static void applyEliteHealth(Mob mob) {
		AttributeInstance maxHealth = mob.getAttribute(Attributes.MAX_HEALTH);
		if (maxHealth != null) {
			maxHealth.addOrReplacePermanentModifier(new AttributeModifier(
					VanillaPlusMod.id("leader_elite_health_bonus"), 40.0, AttributeModifier.Operation.ADD_VALUE));
			mob.setHealth(mob.getMaxHealth());
		}
	}

	private static void applyTrim(ItemStack stack, Holder<TrimMaterial> material, Holder<TrimPattern> pattern) {
		stack.set(DataComponents.TRIM, new ArmorTrim(material, pattern));
		com.vanillaplus.trim.FunctionalTrimHelper.stampFunctionalLore(stack);
	}
}
