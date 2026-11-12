package com.vanillaplus.world;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Original vein field + one independent field + a third field in half of large regions.
 * Candidate-field intensity is 2.5 times vanilla; each field retains vanilla height,
 * interpolation, solidness, richness and raw-ore probability. Existing veins win overlaps.
 * Coherent region selection avoids thinning individual ore blocks inside a vein.
 * Finite regions naturally vary and touching veins can merge.
 */
public final class ExtraOreVeins {
	private ExtraOreVeins() {}
	private static final int REGION_SIZE = 1024;
	private static final Map<PositionalRandomFactory, Fields[]> FIELDS = Collections.synchronizedMap(new WeakHashMap<>());

	public static NoiseChunk.BlockStateFiller wrap(NoiseChunk.BlockStateFiller original, PositionalRandomFactory factory) {
		Fields[] fields = FIELDS.computeIfAbsent(factory, key -> new Fields[] {
				new Fields(key, 184723), new Fields(key, 927451)
		});
		// Mutable sampling caches belong to one NoiseChunk, never to parallel generators.
		Sampler first = new Sampler(fields[0]);
		Sampler half = new Sampler(fields[1]);
		return context -> {
			BlockState vanilla = original.calculate(context);
			int y = context.blockY();
			if (vanilla != null || y < -60 || y > 50) return vanilla;
			BlockState extra = first.calculate(context, factory);
			if (extra != null) return extra;
			int regionX = Math.floorDiv(context.blockX(), REGION_SIZE);
			int regionZ = Math.floorDiv(context.blockZ(), REGION_SIZE);
			if (!half.regionEnabled(regionX, regionZ, factory)) return null;
			return half.calculate(context, factory);
		};
	}

	private static final class Fields {
		final int salt;
		final NormalNoise toggle, a, b, gap;
		Fields(PositionalRandomFactory factory, int salt) {
			this.salt = salt;
			toggle = NormalNoise.create(factory.at(salt, 0, 0), -8, 1.0);
			a = NormalNoise.create(factory.at(salt, 1, 0), -7, 1.0);
			b = NormalNoise.create(factory.at(salt, 2, 0), -7, 1.0);
			gap = NormalNoise.create(factory.at(salt, 3, 0), -5, 1.0);
		}
	}

	private static final class Sampler {
		final Fields fields;
		final Long2ObjectOpenHashMap<double[]> corners = new Long2ObjectOpenHashMap<>();
		int regionX = Integer.MIN_VALUE, regionZ = Integer.MIN_VALUE;
		boolean enabled;
		Sampler(Fields fields) { this.fields = fields; }

		boolean regionEnabled(int x, int z, PositionalRandomFactory factory) {
			if (x != regionX || z != regionZ) {
				regionX = x; regionZ = z;
				enabled = factory.at(x, 713927, z).nextBoolean();
			}
			return enabled;
		}

		BlockState calculate(DensityFunction.FunctionContext context, PositionalRandomFactory factory) {
			int x = context.blockX(), y = context.blockY(), z = context.blockZ();
			double toggle = interpolated(x, y, z, 0);
			boolean copper = toggle > 0;
			int minY = copper ? 0 : -60, maxY = copper ? 50 : -8;
			if (y < minY || y > maxY) return null;
			double magnitude = Math.abs(toggle);
			double edge = Mth.clampedMap(Math.min(maxY - y, y - minY), 0, 20, -0.2, 0);
			if (magnitude + edge < 0.4000000059604645) return null;
			var random = factory.at(x + fields.salt, y, z - fields.salt);
			if (random.nextFloat() > 0.7f) return null;
			if (Math.max(Math.abs(interpolated(x, y, z, 1)), Math.abs(interpolated(x, y, z, 2))) >= 0.07999999821186066) return null;
			double richness = Mth.clampedMap(magnitude, 0.4000000059604645, 0.6000000238418579,
					0.10000000149011612, 0.30000001192092896);
			if (random.nextFloat() < richness && fields.gap.getValue(x, y, z) > -0.30000001192092896) {
				if (random.nextFloat() < 0.02f) return (copper ? Blocks.RAW_COPPER_BLOCK : Blocks.RAW_IRON_BLOCK).defaultBlockState();
				return (copper ? Blocks.COPPER_ORE : Blocks.DEEPSLATE_IRON_ORE).defaultBlockState();
			}
			return (copper ? Blocks.GRANITE : Blocks.TUFF).defaultBlockState();
		}

		double[] corner(int x, int y, int z) {
			long key = BlockPos.asLong(x, y, z);
			double[] result = corners.get(key);
			if (result == null) {
				result = y < -60 || y >= 51 ? new double[3] : new double[] {
						fields.toggle.getValue(x * 1.5, y * 1.5, z * 1.5),
						fields.a.getValue(x * 4.0, y * 4.0, z * 4.0),
						fields.b.getValue(x * 4.0, y * 4.0, z * 4.0)
				};
				corners.put(key, result);
			}
			return result;
		}

		double interpolated(int x, int y, int z, int field) {
			// Vanilla overworld noise cells: four blocks horizontally, eight vertically.
			int bx = Math.floorDiv(x, 4) * 4, by = Math.floorDiv(y, 8) * 8, bz = Math.floorDiv(z, 4) * 4;
			double dx = (x - bx) / 4.0, dy = (y - by) / 8.0, dz = (z - bz) / 4.0;
			double lowZ = Mth.lerp(dx,
					Mth.lerp(dy, corner(bx, by, bz)[field], corner(bx, by + 8, bz)[field]),
					Mth.lerp(dy, corner(bx + 4, by, bz)[field], corner(bx + 4, by + 8, bz)[field]));
			double highZ = Mth.lerp(dx,
					Mth.lerp(dy, corner(bx, by, bz + 4)[field], corner(bx, by + 8, bz + 4)[field]),
					Mth.lerp(dy, corner(bx + 4, by, bz + 4)[field], corner(bx + 4, by + 8, bz + 4)[field]));
			return Mth.lerp(dz, lowZ, highZ);
		}
	}
}
