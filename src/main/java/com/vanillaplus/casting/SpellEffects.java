package com.vanillaplus.casting;

import com.vanillaplus.effect.ModEffectIds;
import com.vanillaplus.fx.CastingEffects;
import com.vanillaplus.effect.ModEffects;
import com.vanillaplus.mixin.AbstractArrowAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Predicate;

/**
 * Concrete spell effects for enchanted-book direct casting.
 *
 * <p>Where the blueprint left small numbers unspecified, the values approved
 * by the user or reasonable defaults are used and centralized in
 * {@link com.vanillaplus.config.VanillaPlusConfig}.
 */
public final class SpellEffects {
	private SpellEffects() {
	}

	public static void igniteArea(SpellContext ctx) {
		ServerPlayer player = ctx.player();
		Vec3 look = player.getLookAngle().normalize();
		BlockPos center = player.blockPosition().offset((int) (look.x * 3), (int) (look.y * 3), (int) (look.z * 3));
		// Looking up puts the 3x3x3 fire area within reach of the caster's own
		// hitbox; the ignite list below excludes the player, but fire blocks do
		// not, so cells the player stands in stay empty.
		AABB self = player.getBoundingBox();

		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
			if (new AABB(pos).intersects(self)) {
				continue;
			}
			BlockState state = ctx.level().getBlockState(pos);
			if (state.isAir()) {
				ctx.level().setBlockAndUpdate(pos, Blocks.FIRE.defaultBlockState());
			}
		}

		List<LivingEntity> targets = ctx.level().getEntitiesOfClass(LivingEntity.class,
				new AABB(Vec3.atLowerCornerOf(center.offset(-1, -1, -1)), Vec3.atLowerCornerOf(center.offset(2, 2, 2))),
				e -> e != player && e.isAlive());
		for (LivingEntity target : targets) {
			target.igniteForSeconds(4.0f);
		}
	}

	public static void freezeWater(SpellContext ctx) {
		ServerLevel level = ctx.level();
		BlockPos center = ctx.player().blockPosition();

		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-5, -2, -5), center.offset(5, 2, 5))) {
			if (pos.distSqr(center) > 25) continue;
			BlockState state = level.getBlockState(pos);
			if (state.getBlock() == Blocks.WATER) {
				level.setBlockAndUpdate(pos, Blocks.FROSTED_ICE.defaultBlockState());
			}
		}

		List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class,
				new AABB(center).inflate(5.0),
				e -> e != ctx.player() && e.isAlive() && e.distanceToSqr(ctx.player()) <= 25
						&& e instanceof net.minecraft.world.entity.monster.Enemy);
		for (LivingEntity target : targets) {
			// User asked to use vanilla powder-snow freezing behaviour.
			target.setTicksFrozen(140);
			target.addEffect(new MobEffectInstance(ModEffects.holder(ModEffectIds.DEEP_FROST), 100, 0, false, true));
		}
	}

	public static void summonLightning(SpellContext ctx) {
		ServerLevel level = ctx.level();

		// pick with includeEntities=false only ever returns a block hit, so the
		// strike lands on the targeted position ahead; the cause is recorded so
		// kills and drops trace back to the caster.
		net.minecraft.world.phys.HitResult hit = ctx.player().pick(15.0, 1.0f, false);
		Vec3 targetPos;
		if (hit instanceof net.minecraft.world.phys.BlockHitResult blockHit) {
			targetPos = Vec3.atCenterOf(blockHit.getBlockPos());
		} else {
			targetPos = ctx.player().getEyePosition().add(ctx.player().getLookAngle().normalize().scale(15.0));
		}

		Vec3 eye = ctx.player().getEyePosition();
		Vec3 end = hit.getLocation();
		double nearest = eye.distanceToSqr(end);
		for (Entity entity : level.getEntities(ctx.player(), new AABB(eye, end).inflate(1),
				e -> e.isAlive() && e.isPickable())) {
			var intersection = entity.getBoundingBox().inflate(entity.getPickRadius()).clip(eye, end);
			if (intersection.isPresent() && eye.distanceToSqr(intersection.get()) < nearest) {
				nearest = eye.distanceToSqr(intersection.get());
				targetPos = intersection.get();
			}
		}
		LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
		if (bolt != null) {
			bolt.setPos(targetPos);
			bolt.setCause(ctx.player());
			level.addFreshEntity(bolt);
		}
	}

	public static void dash(SpellContext ctx) {
		Vec3 look = ctx.player().getLookAngle().normalize();
		ctx.player().push(look.x * 1.2, 0.1, look.z * 1.2);
		ctx.player().hurtMarked = true;
	}

	public static void launch(SpellContext ctx) {
		ctx.player().push(0.0, 1.2, 0.0);
		ctx.player().hurtMarked = true;
	}

	public static void knockback(SpellContext ctx) {
		ServerPlayer player = ctx.player();
		Vec3 look = player.getLookAngle().normalize();
		Vec3 origin = player.getEyePosition();
		// Blueprint 3.2: "推开正前方 1 格实体" — a one-block reach ahead, with a
		// half-block tolerance so a body standing right beside the ray still counts.
		AABB area = new AABB(origin, origin.add(look.scale(1.0))).inflate(0.5);
		for (LivingEntity target : ctx.level().getEntitiesOfClass(LivingEntity.class, area, e -> e != player && e.isAlive())) {
			target.push(look.x * 2.0, 0.3, look.z * 2.0);
			target.hurtMarked = true;
		}
	}

	/** Blueprint 3.2: sweeping only works from an empty hand or behind a shield. */
	public static boolean hasFreeHand(SpellContext ctx) {
		ServerPlayer player = ctx.player();
		ItemStack main = player.getMainHandItem();
		if (main.isEmpty() || main.is(Items.ENCHANTED_BOOK)) {
			return true;
		}
		return main.has(DataComponents.BLOCKS_ATTACKS) || player.getOffhandItem().has(DataComponents.BLOCKS_ATTACKS);
	}

	public static void sweep(SpellContext ctx) {
		ServerPlayer player = ctx.player();
		Vec3 look = player.getLookAngle().normalize();
		AABB area = new AABB(player.blockPosition()).inflate(3.0);
		for (LivingEntity target : ctx.level().getEntitiesOfClass(LivingEntity.class, area, e -> e != player && e.isAlive() && e.distanceToSqr(player) <= 25)) {
			Vec3 toTarget = target.position().subtract(player.position()).normalize();
			if (look.dot(toTarget) > 0.2) {
				target.hurt(player.damageSources().mobAttack(player), 1.0f);
				target.push(look.x * 1.5, 0.2, look.z * 1.5);
			}
		}
	}

	private static final List<EquipmentSlot> ARMOR_SLOTS =
			List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);

	/**
	 * Blueprint 3.2: every target in range loses its weapon, or one random piece
	 * of armour when it carries nothing in hand.
	 */
	public static void disarm(SpellContext ctx) {
		ServerPlayer player = ctx.player();
		AABB area = new AABB(player.blockPosition()).inflate(5.0);
		for (LivingEntity target : ctx.level().getEntitiesOfClass(LivingEntity.class, area, e -> e != player && e.isAlive() && e.distanceToSqr(player) <= 25)) {
			ItemStack stolen = target.getMainHandItem();
			EquipmentSlot slot = EquipmentSlot.MAINHAND;

			if (stolen.isEmpty() && !target.getOffhandItem().isEmpty()) {
				slot = EquipmentSlot.OFFHAND;
				stolen = target.getOffhandItem();
			}
			if (stolen.isEmpty()) {
				List<EquipmentSlot> worn = ARMOR_SLOTS.stream()
						.filter(armorSlot -> !target.getItemBySlot(armorSlot).isEmpty())
						.toList();
				if (worn.isEmpty()) {
					continue;
				}
				slot = worn.get(ctx.level().getRandom().nextInt(worn.size()));
				stolen = target.getItemBySlot(slot);
			}

			target.spawnAtLocation(ctx.level(), stolen);
			target.setItemSlot(slot, ItemStack.EMPTY);
		}
	}

	public static void fillAir(SpellContext ctx) {
		ctx.player().setAirSupply(ctx.player().getMaxAirSupply());
	}

	public static void smite(SpellContext ctx, boolean undead) {
		ServerPlayer player = ctx.player();
		AABB area = new AABB(player.blockPosition()).inflate(5.0);
		Predicate<LivingEntity> filter = undead
				? e -> e.getType().builtInRegistryHolder().is(EntityTypeTags.UNDEAD)
				: e -> e.getType().builtInRegistryHolder().is(EntityTypeTags.ARTHROPOD);
		for (LivingEntity target : ctx.level().getEntitiesOfClass(LivingEntity.class, area,
				filter.and(e -> e != player && e.isAlive() && e.distanceToSqr(player) <= 25))) {
			target.hurt(player.damageSources().indirectMagic(player, player), 8.0f);
		}
	}

	public static void thorns(SpellContext ctx) {
		ServerPlayer player = ctx.player();
		player.addEffect(new MobEffectInstance(ModEffects.holder(ModEffectIds.THORNS_AURA), com.vanillaplus.config.VanillaPlusConfig.thornsDurationTicks, 0, false, false));
	}

	public static void shootFireArrow(SpellContext ctx) {
		shootArrow(ctx, 0.0f, true, 0);
		CastingEffects.playArrowShot(ctx, "fire");
	}

	/** User ruling: the three multishot arrows span 30 degrees in total (±15). */
	private static final float MULTISHOT_HALF_SPREAD_DEGREES = 15.0f;

	public static void shootMultishot(SpellContext ctx) {
		shootArrow(ctx, -MULTISHOT_HALF_SPREAD_DEGREES, false, 0);
		shootArrow(ctx, 0.0f, false, 0);
		shootArrow(ctx, MULTISHOT_HALF_SPREAD_DEGREES, false, 0);
		CastingEffects.playArrowShot(ctx, "multishot");
	}

	public static void shootPiercingArrow(SpellContext ctx) {
		shootArrow(ctx, 0.0f, false, 3);
		CastingEffects.playArrowShot(ctx, "piercing");
	}

	private static void shootArrow(SpellContext ctx, float yawOffset, boolean fire, int pierceLevel) {
		ServerPlayer player = ctx.player();
		Arrow arrow = new Arrow(ctx.level(), player, new ItemStack(Items.ARROW), player.getUseItem());
		arrow.pickup = net.minecraft.world.entity.projectile.arrow.AbstractArrow.Pickup.DISALLOWED;
		if (fire) {
			arrow.igniteForSeconds(100);
		}
		if (pierceLevel > 0) {
			((AbstractArrowAccessor) arrow).invokeSetPierceLevel((byte) pierceLevel);
		}
		arrow.shootFromRotation(player, player.getXRot(), player.getYRot() + yawOffset, 0.0F, fire ? 4.0F : 3.0F, 1.0F);
		ctx.level().addFreshEntity(arrow);
	}
}
