package com.vanillaplus.fletching;

import com.vanillaplus.fx.CastingEffects;
import com.vanillaplus.mixin.AbstractArrowAccessor;
import com.vanillaplus.util.EntityDataHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Special arrow hit behaviours (blueprint section 7.2).
 *
 * <p>The arrow type is stored twice with different jobs: the entity's synced
 * data mirrors it to clients (arrow entities are only spawned server-side and
 * custom data never crosses the network), while the persistent custom data
 * keeps it across a save and reload. Server logic reads the persistent copy,
 * client prediction reads the synced one; they agree for every arrow that was
 * not reloaded mid-flight.
 *
 * <p>World and entity mutations run on the server only; the slime bounce is
 * pure kinematics and therefore simulated on both sides so the shot does not
 * visibly stick before the server corrects it.
 */
public final class SpecialArrowHandler {
	private SpecialArrowHandler() {
	}

	/** Share of the speed kept after a slime bounce. */
	private static final double BOUNCE_RETAIN = 0.6;
	/**
	 * Below this post-bounce speed the arrow stops bouncing and lets vanilla
	 * stick it. Vanilla's despawn timer only ticks while the arrow is in the
	 * ground, so a bounce cycle that never terminates would keep re-hitting a
	 * few times per tick forever — with a hit sound each time — and the arrow
	 * would never despawn or become collectible.
	 */
	private static final double MIN_BOUNCE_SPEED = 0.15;

	/**
	 * The synced slot itself is defined inside {@code AbstractArrow}'s class
	 * init by {@code AbstractArrowMixin} (defining it here would allocate a
	 * second id whose order can differ between sides); this is the same
	 * accessor object, read through the mixin's static accessor.
	 */
	private static final EntityDataAccessor<Integer> ARROW_TYPE = AbstractArrowAccessor.vanillaplus$arrowType();

	public static int syncedType(String type) {
		return switch (type) {
			case "slime" -> 1;
			case "torch" -> 2;
			case "wind_burst" -> 3;
			case "amethyst" -> 4;
			default -> 0;
		};
	}

	public static void restoreType(AbstractArrow arrow) {
		arrow.getEntityData().set(ARROW_TYPE, syncedType(EntityDataHelper.getString(arrow, "vanillaplus_arrow_type", "")));
	}

	private static String typeFromSynced(int id) {
		return switch (id) {
			case 1 -> "slime";
			case 2 -> "torch";
			case 3 -> "wind_burst";
			case 4 -> "amethyst";
			default -> "";
		};
	}

	private static String typeOf(AbstractArrow arrow) {
		if (arrow.level().isClientSide()) {
			return typeFromSynced(arrow.getEntityData().get(ARROW_TYPE));
		}
		return EntityDataHelper.getString(arrow, "vanillaplus_arrow_type", "");
	}

	/**
	 * @return {@code true} when vanilla's {@code onHitBlock} must not run, so
	 * the arrow is not driven into the ground.
	 */
	public static boolean onHitBlock(AbstractArrow arrow, BlockHitResult hit) {
		String type = typeOf(arrow);
		if (type.isEmpty()) {
			return false;
		}

		// Bouncing is pure kinematics, so both sides run it and the shot never
		// visibly sticks before the server syncs it back. A spent arrow stops
		// bouncing: vanilla's onHitBlock then grounds it, which is what runs
		// the despawn timer and lets the player pick it up.
		boolean bounced = "slime".equals(type);
		if (bounced) {
			if (shouldBounce(arrow.getDeltaMovement())) {
				bounce(arrow, hit);
			} else {
				bounced = false;
			}
		}

		if (!(arrow.level() instanceof ServerLevel level)) {
			return bounced;
		}

		CastingEffects.playArrowHit(level, hit.getBlockPos(), type);

		switch (type) {
			case "amethyst" -> level.gameEvent(amethystVibration(),
					hit.getBlockPos(),
					GameEvent.Context.of(level.getBlockState(hit.getBlockPos())));
			case "torch" -> {
				BlockPos placePos = hit.getBlockPos().relative(hit.getDirection());
				BlockState torch = torchFor(hit.getDirection());
				if (level.isEmptyBlock(placePos) && torch.canSurvive(level, placePos)) {
					if (level.setBlockAndUpdate(placePos, torch)) {
						// The torch is the arrow's payload, so it cannot be picked up and fired again.
						arrow.discard();
						return true;
					}
				}
			}
			case "wind_burst" -> burstAway(level, hit.getBlockPos(), arrow.getOwner());
			default -> {
			}
		}
		return bounced;
	}

	/**
	 * Entity-hit effects (round-14 field report): the wind burst must fire here
	 * too — vanilla's {@code onHitEntity} discards a non-piercing arrow right
	 * after the damage, so a clean body shot never reaches a block hit. The
	 * burst mirrors the block-hit behaviour: the same radial knockback around
	 * the victim, the same wind-charge sound and cloud particles.
	 */
	public static void onHitEntity(AbstractArrow arrow, EntityHitResult hit) {
		if (arrow.level().isClientSide()) {
			return;
		}
		String type = typeOf(arrow);
		if ("wind_burst".equals(type) && arrow.level() instanceof ServerLevel level) {
			burstAway(level, hit.getEntity().blockPosition(), arrow.getOwner());
			CastingEffects.playArrowHit(level, hit.getEntity().blockPosition(), type);
		}
	}

	/**
	 * Whether the next bounce keeps enough speed to be worth it. Every bounce
	 * scales the whole velocity by {@link #BOUNCE_RETAIN}, so the total speed
	 * decays geometrically and the threshold terminates the cycle for every
	 * impact geometry.
	 */
	public static boolean shouldBounce(Vec3 impactSpeed) {
		return impactSpeed.length() * BOUNCE_RETAIN >= MIN_BOUNCE_SPEED;
	}

	/**
	 * Reflects the arrow off the face it struck: hitting a wall sends it back,
	 * hitting a floor sends it up. The caller cancels vanilla's stick so the
	 * flipped velocity survives.
	 */
	private static void bounce(AbstractArrow arrow, BlockHitResult hit) {
		Vec3 delta = arrow.getDeltaMovement();
		Direction face = hit.getDirection();
		Direction.Axis axis = face == null ? Direction.Axis.Y : face.getAxis();
		Vec3 reflected = switch (axis) {
			case X -> new Vec3(-delta.x * BOUNCE_RETAIN, delta.y * BOUNCE_RETAIN, delta.z * BOUNCE_RETAIN);
			case Z -> new Vec3(delta.x * BOUNCE_RETAIN, delta.y * BOUNCE_RETAIN, -delta.z * BOUNCE_RETAIN);
			case Y -> new Vec3(delta.x * BOUNCE_RETAIN, -delta.y * BOUNCE_RETAIN, delta.z * BOUNCE_RETAIN);
		};

		// Vanilla nudges a struck arrow 1/20 block back along its travel before
		// it stops. AbstractArrow.tick() pins any arrow whose position still sits
		// inside the collision shape of its current block, so keep nudging until
		// the position is clear again (same AABB test vanilla uses).
		Vec3 unstick = new Vec3(
				Math.signum(delta.x) * 0.05,
				Math.signum(delta.y) * 0.05,
				Math.signum(delta.z) * 0.05);
		arrow.setPos(arrow.position().subtract(unstick));
		for (int i = 0; i < 8 && insideCollisionShape(arrow); i++) {
			arrow.setPos(arrow.position().subtract(unstick));
		}
		arrow.setDeltaMovement(reflected);
	}

	private static boolean insideCollisionShape(AbstractArrow arrow) {
		BlockPos pos = arrow.blockPosition();
		if (arrow.level().getBlockState(pos).isAir()) {
			return false;
		}
		Vec3 position = arrow.position();
		for (AABB box : arrow.level().getBlockState(pos).getCollisionShape(arrow.level(), pos).toAabbs()) {
			if (box.move(pos).contains(position)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * The block state for the face the arrow struck. {@code WallTorchBlock.FACING}
	 * is the direction pointing <em>away</em> from its supporting wall — vanilla
	 * checks the support at {@code pos.relative(FACING.getOpposite())} — and the
	 * hit face normal is exactly that away-from-wall direction, so the facing is
	 * the face itself, never its opposite.
	 */
	public static BlockState torchFor(Direction face) {
		if (face.getAxis().isVertical()) {
			return Blocks.TORCH.defaultBlockState();
		}
		// A wall hit needs the wall variant leaning off the surface; a floor
		// torch state there would pop off on the next shape update.
		return Blocks.WALL_TORCH.defaultBlockState()
				.setValue(WallTorchBlock.FACING, face);
	}

	/**
	 * Blueprint 7.2 wants a 15-level vibration. {@code BLOCK_ACTIVATE} is level
	 * 10 in the 26.2 frequency table (VibrationSystem static init); the 15-level
	 * events are {@code ENTITY_DIE} and {@code EXPLODE}, and {@code EXPLODE}
	 * carries no gameplay side effect of its own — it is a vibration source only.
	 */
	public static Holder<GameEvent> amethystVibration() {
		return GameEvent.EXPLODE;
	}

	private static void burstAway(ServerLevel level, BlockPos origin, Entity owner) {
		AABB area = new AABB(origin).inflate(3.0);
		List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, area,
				e -> e != owner && e.isAlive());
		Vec3 center = Vec3.atCenterOf(origin);
		for (LivingEntity target : targets) {
			Vec3 away = target.position().subtract(center).normalize().add(0, 0.6, 0);
			target.push(away);
		}
	}
}
