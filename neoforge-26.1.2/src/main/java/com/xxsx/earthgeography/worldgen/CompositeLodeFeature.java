package com.xxsx.earthgeography.worldgen;

import com.mojang.serialization.Codec;
import com.xxsx.earthgeography.api.EarthGeographyApi.LithologyProvince;
import com.xxsx.earthgeography.api.GeoMath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Overworld worldgen feature that places unified 3D composite ore deposits
 * (rich core + medium/poor ore + companion mineral + alteration wallrock halo)
 * aligned with the local {@link LithologyProvince}, using Earth Core's finite-reserve deposit blocks.
 */
public final class CompositeLodeFeature extends Feature<NoneFeatureConfiguration> {
    public CompositeLodeFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        int surfaceY = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, origin.getX(), origin.getZ());
        LithologyProvince province = GeoMath.classifyLithology(origin.getX(), Math.min(surfaceY - 8, 24), origin.getZ());
        long seed = level.getSeed() ^ (origin.getX() * 341873128712L) ^ (origin.getZ() * 132897987541L);

        CompositeLodePlanner.LodePlan plan = CompositeLodePlanner.planForProvince(province, seed);
        int clampedY = Math.max(level.getMinY() + 10, Math.min(surfaceY - 6, plan.centerY()));
        BlockPos center = new BlockPos(origin.getX(), clampedY, origin.getZ());
        return placePlan(level, center, plan, false) > 0;
    }

    /**
     * Places a planned 3D composite ore body into any {@link WorldGenLevel}.
     * When {@code forceReplaceNaturalOnly} is false, replaces only stone/deepslate/sediment host rock so
     * caves, water, villages, and player structures are never overwritten.
     */
    public static int placePlan(WorldGenLevel level, BlockPos center, CompositeLodePlanner.LodePlan plan, boolean allowAirForTest) {
        int placed = 0;
        for (CompositeLodePlanner.VoxelPlacement v : plan.voxels()) {
            BlockPos target = center.offset(v.dx(), v.dy(), v.dz());
            if (target.getY() <= level.getMinY() + 2 || target.getY() >= level.getMaxY() - 2) {
                continue;
            }
            BlockState existing = level.getBlockState(target);
            if (!allowAirForTest && !isReplaceableHostRock(existing)) {
                continue;
            }
            Block oreBlock = resolveEarthCoreBlock(v.earthCoreBlockPath());
            if (oreBlock == Blocks.AIR) {
                continue;
            }
            if (level.setBlock(target, oreBlock.defaultBlockState(), Block.UPDATE_CLIENTS)) {
                placed++;
            }
        }
        return placed;
    }

    public static Block resolveEarthCoreBlock(String path) {
        Identifier id = Identifier.fromNamespaceAndPath("earth_on_minecraft", path);
        return BuiltInRegistries.BLOCK.getValue(id);
    }

    public static boolean isReplaceableHostRock(BlockState state) {
        return state.is(BlockTags.STONE_ORE_REPLACEABLES)
                || state.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES)
                || state.is(Blocks.SANDSTONE)
                || state.is(Blocks.RED_SANDSTONE)
                || state.is(Blocks.CALCITE)
                || state.is(Blocks.BASALT)
                || state.is(Blocks.GRAVEL)
                || state.is(Blocks.CLAY)
                || state.is(Blocks.TERRACOTTA);
    }
}
