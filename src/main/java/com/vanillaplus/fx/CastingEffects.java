package com.vanillaplus.fx;

import com.vanillaplus.casting.SpellContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * Minimal vanilla sound/particle effects for enchanted-book casting and
 * special arrows. Particles are only used when they add useful feedback.
 */
public final class CastingEffects {
	private CastingEffects() {
	}

	public static void playCast(SpellContext ctx) {
		ServerLevel level = ctx.level();
		Vec3 pos = ctx.player().position().add(0, 1, 0);
		level.playSeededSound(null, pos.x, pos.y, pos.z,
				SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.8f, 1.0f, level.getRandom().nextLong());
		level.sendParticles(ParticleTypes.PORTAL, pos.x, pos.y, pos.z, 16, 0.4, 0.4, 0.4, 0.1);
	}

	public static void playArrowShot(SpellContext ctx, String type) {
		ServerLevel level = ctx.level();
		Vec3 pos = ctx.player().position().add(0, 1, 0);
		switch (type) {
			case "fire" -> {
				level.playSeededSound(null, pos.x, pos.y, pos.z,
						SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.8f, 1.0f, level.getRandom().nextLong());
				level.sendParticles(ParticleTypes.FLAME, pos.x, pos.y, pos.z, 8, 0.2, 0.2, 0.2, 0.02);
			}
			case "multishot" -> {
				level.playSeededSound(null, pos.x, pos.y, pos.z,
						SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 0.9f, 1.0f, level.getRandom().nextLong());
				level.sendParticles(ParticleTypes.CRIT, pos.x, pos.y, pos.z, 12, 0.3, 0.3, 0.3, 0.1);
			}
			case "piercing" -> {
				level.playSeededSound(null, pos.x, pos.y, pos.z,
						SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 0.8f, 1.2f, level.getRandom().nextLong());
				level.sendParticles(ParticleTypes.CRIT, pos.x, pos.y, pos.z, 8, 0.2, 0.2, 0.2, 0.05);
			}
			default -> {
				level.playSeededSound(null, pos.x, pos.y, pos.z,
						SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 0.8f, 1.0f, level.getRandom().nextLong());
			}
		}
	}

	public static void playArrowHit(ServerLevel level, BlockPos pos, String type) {
		double x = pos.getX() + 0.5;
		double y = pos.getY() + 0.5;
		double z = pos.getZ() + 0.5;
		switch (type) {
			case "amethyst" -> {
				level.playSeededSound(null, x, y, z,
						SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0f, 1.0f, level.getRandom().nextLong());
				level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 8, 0.3, 0.3, 0.3, 0.1);
			}
			case "slime" -> {
				level.playSeededSound(null, x, y, z,
						SoundEvents.SLIME_BLOCK_HIT, SoundSource.BLOCKS, 1.0f, 1.0f, level.getRandom().nextLong());
				level.sendParticles(ParticleTypes.ITEM_SLIME, x, y, z, 8, 0.2, 0.2, 0.2, 0.1);
			}
			case "torch" -> {
				level.playSeededSound(null, x, y, z,
						SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1.0f, 1.0f, level.getRandom().nextLong());
				level.sendParticles(ParticleTypes.SMOKE, x, y, z, 4, 0.2, 0.2, 0.2, 0.02);
			}
			case "wind_burst" -> {
				level.playSeededSound(null, x, y, z,
						SoundEvents.WIND_CHARGE_BURST, SoundSource.BLOCKS, 1.0f, 1.0f, level.getRandom().nextLong());
				level.sendParticles(ParticleTypes.CLOUD, x, y, z, 12, 1.0, 0.5, 1.0, 0.1);
			}
			default -> {
			}
		}
	}
}
