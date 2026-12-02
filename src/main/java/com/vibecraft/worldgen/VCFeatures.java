package com.vibecraft.worldgen;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

import com.mojang.serialization.MapCodec;
import com.vibecraft.VCBlocks;
import com.vibecraft.VCIds;

/**
 * The two custom worldgen features. Both are deliberately simple: the placed_feature
 * JSON only picks a count and a height range, and the feature itself works out which
 * dimension it is running in from the level's dimension key.
 */
public final class VCFeatures {
	private VCFeatures() {
	}

	public static final Feature ORE_CLUSTER = new OreClusterFeature();
	public static final Feature CRYSTAL_CLUSTER = new CrystalClusterFeature();

	public static final MapCodec<OreClusterFeature> ORE_CODEC = MapCodec.unit(new OreClusterFeature());
	public static final MapCodec<CrystalClusterFeature> CRYSTAL_CODEC = MapCodec.unit(new CrystalClusterFeature());

	@SuppressWarnings("unchecked")
	public static void register(Registry<MapCodec<? extends Feature>> registry) {
		Registry.register(registry, VCIds.id("ore_cluster"), ORE_CODEC);
		Registry.register(registry, VCIds.id("crystal_cluster"), CRYSTAL_CODEC);
	}

	/** Places a small blob of a dimension's ore block. */
	public static class OreClusterFeature implements Feature {
		@Override
		public MapCodec codec() {
			return ORE_CODEC;
		}

		@Override
		public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos pos) {
			String dim = dimensionOf(level);
			if (dim == null) {
				return false;
			}
			if (pos.getY() < level.getMinY() + 2 || pos.getY() > level.getMaxY() - 4) {
				return false;
			}
			BlockState ore;
			try {
				ore = VCBlocks.ore(dim).defaultBlockState();
			} catch (RuntimeException e) {
				return false;
			}
			int radius = random.nextInt(2) + 1;
			int size = 3 + random.nextInt(4);
			double x = pos.getX() + random.nextInt(4) - 2;
			double y = pos.getY() + random.nextInt(3) - 1;
			double z = pos.getZ() + random.nextInt(4) - 2;
			boolean placed = false;
			for (int i = 0; i < size; i++) {
				float r = radius * (1.0f - i / (float) size);
				for (int dx = -(int) r; dx <= (int) r; dx++) {
					for (int dy = -(int) r; dy <= (int) r; dy++) {
						for (int dz = -(int) r; dz <= (int) r; dz++) {
							double d = dx * dx + dy * dy + dz * dz;
							if (d > r * r || random.nextFloat() < 0.25f) {
								continue;
							}
							BlockPos p = BlockPos.containing(x + dx, y + dy, z + dz);
							if (!level.isInsideBuildHeight(p)) {
								continue;
							}
							BlockState existing = level.getBlockState(p);
							if (existing.is(Blocks.AIR) || existing.is(Blocks.CAVE_AIR)
									|| existing.is(Blocks.VOID_AIR)) {
								continue;
							}
							if (!existing.is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD)
									&& !existing.is(net.minecraft.tags.BlockTags.DIRT)
									&& !existing.is(net.minecraft.tags.BlockTags.SAND)) {
								continue;
							}
							level.setBlock(p, ore, 2);
							placed = true;
						}
					}
				}
			}
			return placed;
		}
	}

	/** Places a decorative crystal cluster sticking out of the ground. */
	public static class CrystalClusterFeature implements Feature {
		@Override
		public MapCodec codec() {
			return CRYSTAL_CODEC;
		}

		@Override
		public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos pos) {
			String dim = dimensionOf(level);
			if (dim == null || !level.getBlockState(pos).isAir()) {
				return false;
			}
			BlockPos ground = pos.below();
			if (!level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)) {
				return false;
			}
			Block cluster;
			try {
				cluster = VCBlocks.cluster(dim);
			} catch (RuntimeException e) {
				return false;
			}
			int height = 1 + random.nextInt(2);
			for (int i = 0; i < height; i++) {
				BlockPos p = pos.above(i);
				if (!level.getBlockState(p).isAir()) {
					break;
				}
				level.setBlock(p, cluster.defaultBlockState(), 2);
			}
			return true;
		}
	}

	/** Reads the dimension id from the level's registry key. */
	public static String dimensionOf(WorldGenLevel level) {
		Identifier id = level.getLevel().dimension().identifier();
		String path = id.getPath();
		for (com.vibecraft.VCDimensions.Dim dim : com.vibecraft.VCDimensions.ALL) {
			if (dim.id().equals(path)) {
				return dim.id();
			}
		}
		return null;
	}

	/** Small helper for the ore feature: picks the dimension's ore block. */
	public static Block oreBlock(String dim) {
		return VCBlocks.ore(dim);
	}

	/** Unused but handy when building custom features later. */
	public static List<Block> dimensionBlocks(String dim) {
		return List.of(VCBlocks.base(dim), VCBlocks.sub(dim), VCBlocks.ore(dim), VCBlocks.crystal(dim));
	}
}