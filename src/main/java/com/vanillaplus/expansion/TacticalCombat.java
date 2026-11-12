package com.vanillaplus.expansion;

import com.vanillaplus.item.ModItems;
import com.vanillaplus.util.EntityDataHelper;
import com.vanillaplus.effect.ModEffects;
import com.vanillaplus.effect.ModEffectIds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class TacticalCombat {
	private TacticalCombat() {}
	private static final java.util.Map<Entity, java.util.Map<String, Long>> TIMERS =
			java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
	public static boolean bulwark(LivingEntity entity) {
		return entity.isUsingItem() && entity.getUseItem().is(ModItems.BULWARK_SHIELD)
				&& !entity.getUseItem().isBroken() && !com.vanillaplus.alchemy.UnkindAlchemyHandler.hasFrenzy(entity);
	}
	public static boolean stunned(Entity entity) { return until(entity, "vp_stagger") > entity.level().getGameTime(); }
	public static boolean exposed(Entity entity) { return until(entity, "vp_exposed") > entity.level().getGameTime(); }
	public static long until(Entity entity, String key) {
		return TIMERS.computeIfAbsent(entity, ignored -> new java.util.HashMap<>())
				.computeIfAbsent(key, ignored -> EntityDataHelper.getTag(entity).getLongOr(key, 0));
	}
	public static void mark(Entity entity, String key, long until) {
		var tag = EntityDataHelper.getTag(entity); tag.putLong(key, until); EntityDataHelper.setTag(entity, tag);
		TIMERS.computeIfAbsent(entity, ignored -> new java.util.HashMap<>()).put(key, until);
	}
	public static void stagger(LivingEntity entity, int ticks) {
		mark(entity, "vp_stagger", Math.max(until(entity, "vp_stagger"), entity.level().getGameTime() + ticks));
		entity.setDeltaMovement(0, entity.getDeltaMovement().y, 0);
		entity.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOWNESS, ticks, 10, false, false, false));
		if (entity instanceof Mob mob) {
			mob.getNavigation().stop();
			for (var goal : mob.getGoalSelector().getAvailableGoals()) if (goal.isRunning()) goal.stop();
			mob.stopUsingItem();
			if (mob instanceof Creeper creeper) creeper.setSwellDir(-1);
		}
	}
	public static boolean windingUp(Mob mob) {
		if (mob instanceof Guardian guardian && guardian.hasActiveAttackTarget()) return true;
		if (mob instanceof Creeper creeper && creeper.getSwellDir() > 0) return true;
		return mob.isUsingItem() || mob.swinging || (mob.isAggressive() && mob.getTarget() != null
				&& mob.distanceToSqr(mob.getTarget()) <= 9);
	}
	public static void snowball(LivingEntity target) {
		if (target instanceof Mob mob && windingUp(mob)) stagger(target, 6);
		var frost = ModEffects.holder(ModEffectIds.DEEP_FROST);
		if (target.getTicksFrozen() > 0 || target.hasEffect(frost)) {
			var effect = target.getEffect(frost);
			int duration = Math.max(0, effect == null ? 0 : effect.getDuration()) + 60;
			target.setTicksFrozen(Math.max(target.getTicksFrozen(), target.getTicksRequiredToFreeze()) + 60);
			target.addEffect(new MobEffectInstance(frost, duration, effect == null ? 0 : effect.getAmplifier()));
			mark(target, "vp_frozen_until", target.level().getGameTime() + duration);
		}
	}
	public static void expose(Shulker shulker) {
		mark(shulker, "vp_exposed", shulker.level().getGameTime() + 100);
		((com.vanillaplus.mixin.ShulkerAccessor) shulker).vanillaplus$peek(100);
	}
	/**
	 * 随身潮涌 (design 3.5 水中之眼): carrying a conduit grants the aura only to a
	 * player who personally brought one into its active state. Non-players keep
	 * their original behaviour, so guardian lore and mob interactions are
	 * untouched.
	 */
	public static boolean conduit(LivingEntity entity) {
		if (!entity.getOffhandItem().is(Items.CONDUIT)) {
			return false;
		}
		if (entity instanceof net.minecraft.world.entity.player.Player player) {
			return com.vanillaplus.knowledge.KnowledgeManager.hasPermission(player,
					com.vanillaplus.knowledge.KnowledgeIds.PERM_PERSONAL_CONDUIT);
		}
		return true;
	}
}
