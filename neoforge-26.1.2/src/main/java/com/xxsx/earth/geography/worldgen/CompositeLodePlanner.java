package com.xxsx.earth.geography.worldgen;

import com.xxsx.earth.geography.api.EarthGeographyApi.LithologyProvince;
import com.xxsx.earth.geography.api.EarthGeographyApi.LodeMorphology;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Pure deterministic 3D geological structure planner for realistic composite ore deposits.
 * Generates unified multi-zone ore bodies (rich core + medium/poor ore + companion mineral +
 * alteration wallrock halo) driven by the regional {@link LithologyProvince}.
 */
public final class CompositeLodePlanner {
    private CompositeLodePlanner() {
    }

    public enum ZoneRole {
        CORE,
        MID_ORE,
        OUTER_ORE,
        COMPANION,
        HALO
    }

    /** Relative block placement inside a 3D composite ore deposit. */
    public record VoxelPlacement(int dx, int dy, int dz, String earthCoreBlockPath, ZoneRole role) {
    }

    /** Complete 3D blueprint of a composite geological deposit. */
    public record LodePlan(
            String depositName,
            LithologyProvince province,
            LodeMorphology morphology,
            int centerY,
            String primaryBlockPath,
            String haloBlockPath,
            List<VoxelPlacement> voxels
    ) {
        public long countRole(ZoneRole role) {
            return voxels.stream().filter(v -> v.role() == role).count();
        }
    }

    /**
     * Plans a province-appropriate realistic 3D composite deposit for a given worldgen chunk origin.
     */
    public static LodePlan planForProvince(LithologyProvince province, long seed) {
        Random rng = new Random(seed ^ (province.ordinal() * 0x9E3779B97F4A7C15L));
        return switch (province) {
            case VOLCANIC -> rng.nextInt(100) < 70
                    ? planZonedMagnetiteLens(province, rng)
                    : planHydrothermalVein(province, rng);
            case IGNEOUS -> rng.nextInt(100) < 75
                    ? planHydrothermalVein(province, rng)
                    : planZonedMagnetiteLens(province, rng);
            case METAMORPHIC -> rng.nextInt(100) < 42
                    ? planKimberlitePipe(province, rng)
                    : planZonedMagnetiteLens(province, rng);
            case SEDIMENTARY -> planStratiformSeam(province, rng);
            case ALLUVIAL -> planPlacerPocket(province, rng);
        };
    }

    /**
     * Explicit morphology planner (used by tests and deterministic verification).
     */
    public static LodePlan planByMorphology(LodeMorphology morphology, LithologyProvince province, long seed) {
        Random rng = new Random(seed ^ (morphology.ordinal() * 0x517CC1B727220A95L));
        return switch (morphology) {
            case LENS -> planZonedMagnetiteLens(province, rng);
            case VEIN -> planHydrothermalVein(province, rng);
            case PIPE -> planKimberlitePipe(province, rng);
            case STRATIFORM -> planStratiformSeam(province, rng);
            case PLACER -> planPlacerPocket(province, rng);
        };
    }

    /** 1. Concentric zoned magnetite lens: rich core -> magnetite -> poor magnetite -> tuff alteration halo. */
    private static LodePlan planZonedMagnetiteLens(LithologyProvince province, Random rng) {
        int centerY = -28 + rng.nextInt(56); // -28 .. +27
        double rx = 6.5D + rng.nextDouble() * 3.0D;
        double ry = 3.2D + rng.nextDouble() * 1.6D;
        double rz = 5.5D + rng.nextDouble() * 2.8D;
        double angle = rng.nextDouble() * Math.PI;
        double cosA = Math.cos(angle);
        double sinA = Math.sin(angle);
        double dipSlope = (rng.nextDouble() - 0.5D) * 0.35D;

        List<VoxelPlacement> voxels = new ArrayList<>();
        int maxR = (int) Math.ceil(Math.max(rx, rz)) + 1;
        int maxY = (int) Math.ceil(ry) + 2;
        for (int dx = -maxR; dx <= maxR; dx++) {
            for (int dz = -maxR; dz <= maxR; dz++) {
                double lx = dx * cosA - dz * sinA;
                double lz = dx * sinA + dz * cosA;
                for (int dy = -maxY; dy <= maxY; dy++) {
                    double ly = dy - lx * dipSlope;
                    double distSq = (lx * lx) / (rx * rx) + (ly * ly) / (ry * ry) + (lz * lz) / (rz * rz);
                    double jitter = (rng.nextDouble() - 0.5D) * 0.14D;
                    double rNorm = Math.sqrt(Math.max(0.0D, distSq)) + jitter;
                    if (rNorm > 1.0D) {
                        continue;
                    }
                    if (rNorm <= 0.36D) {
                        voxels.add(new VoxelPlacement(dx, dy, dz, "rich_magnetite_ore", ZoneRole.CORE));
                    } else if (rNorm <= 0.64D) {
                        voxels.add(new VoxelPlacement(dx, dy, dz, "magnetite_ore", ZoneRole.MID_ORE));
                    } else if (rNorm <= 0.82D) {
                        String blk = rng.nextInt(100) < 12 ? "chromite_ore" : "poor_magnetite_ore";
                        ZoneRole role = blk.equals("chromite_ore") ? ZoneRole.COMPANION : ZoneRole.OUTER_ORE;
                        voxels.add(new VoxelPlacement(dx, dy, dz, blk, role));
                    } else {
                        voxels.add(new VoxelPlacement(dx, dy, dz, "magnetite_tuff_halo", ZoneRole.HALO));
                    }
                }
            }
        }
        return new LodePlan("zoned_magnetite_lens", province, LodeMorphology.LENS, centerY,
                "magnetite_ore", "magnetite_tuff_halo", List.copyOf(voxels));
    }

    /** 2. Steeply dipping hydrothermal fracture vein: chalcopyrite + companion auriferous quartz + granite/calcite halo. */
    private static LodePlan planHydrothermalVein(LithologyProvince province, Random rng) {
        int centerY = -12 + rng.nextInt(54); // -12 .. +41
        double halfLen = 7.0D + rng.nextDouble() * 3.5D;
        double halfHeight = 5.0D + rng.nextDouble() * 2.5D;
        double strike = rng.nextDouble() * Math.PI;
        double cosS = Math.cos(strike);
        double sinS = Math.sin(strike);
        double dipFactor = (rng.nextBoolean() ? 1.0D : -1.0D) * (0.28D + rng.nextDouble() * 0.25D);
        boolean goldRich = rng.nextInt(100) < 35;

        String coreBlock = goldRich ? "auriferous_quartz_vein" : "chalcopyrite_ore";
        String compBlock = goldRich ? "chalcopyrite_ore" : "auriferous_quartz_vein";
        String haloBlock = goldRich ? "auriferous_quartz_calcite_halo" : "chalcopyrite_granite_halo";

        List<VoxelPlacement> voxels = new ArrayList<>();
        int limXZ = (int) Math.ceil(halfLen) + 3;
        int limY = (int) Math.ceil(halfHeight) + 1;
        for (int dx = -limXZ; dx <= limXZ; dx++) {
            for (int dz = -limXZ; dz <= limXZ; dz++) {
                double along = dx * cosS - dz * sinS;
                if (Math.abs(along) > halfLen) {
                    continue;
                }
                double acrossBase = dx * sinS + dz * cosS;
                for (int dy = -limY; dy <= limY; dy++) {
                    double wave = Math.sin(along * 0.45D) * 0.85D;
                    double planeDist = Math.abs(acrossBase - dy * dipFactor - wave);
                    double taper = 1.0D - Math.max(Math.abs(along) / halfLen, Math.abs(dy) / halfHeight) * 0.35D;
                    double coreHalfWidth = 1.05D * taper;
                    double haloHalfWidth = 2.25D * taper;
                    if (planeDist <= coreHalfWidth) {
                        boolean isCompanion = rng.nextInt(100) < 24;
                        voxels.add(new VoxelPlacement(dx, dy, dz,
                                isCompanion ? compBlock : coreBlock,
                                isCompanion ? ZoneRole.COMPANION : ZoneRole.CORE));
                    } else if (planeDist <= haloHalfWidth) {
                        voxels.add(new VoxelPlacement(dx, dy, dz, haloBlock, ZoneRole.HALO));
                    }
                }
            }
        }
        return new LodePlan(goldRich ? "hydrothermal_gold_quartz_vein" : "hydrothermal_copper_gold_vein",
                province, LodeMorphology.VEIN, centerY, coreBlock, haloBlock, List.copyOf(voxels));
    }

    /** 3. Deep vertical kimberlite diatreme pipe: diamondiferous core chimney + kimberlite body + tuff breccia halo. */
    private static LodePlan planKimberlitePipe(LithologyProvince province, Random rng) {
        int centerY = -36 + rng.nextInt(20); // deep mantle root -36 .. -17
        int halfHeight = 9 + rng.nextInt(5); // 19..27 blocks tall
        double baseRadius = 3.6D + rng.nextDouble() * 1.4D;

        List<VoxelPlacement> voxels = new ArrayList<>();
        for (int dy = -halfHeight; dy <= halfHeight; dy++) {
            // Volcanic diatreme flares slightly wider toward top
            double heightFrac = (dy + halfHeight) / (double) (2 * halfHeight);
            double radiusAtY = baseRadius * (0.78D + 0.48D * heightFrac);
            double driftX = Math.sin(dy * 0.25D) * 0.7D;
            double driftZ = Math.cos(dy * 0.22D) * 0.7D;
            int lim = (int) Math.ceil(radiusAtY) + 1;
            for (int dx = -lim; dx <= lim; dx++) {
                for (int dz = -lim; dz <= lim; dz++) {
                    double r = Math.hypot(dx - driftX, dz - driftZ) / radiusAtY;
                    if (r > 1.0D) {
                        continue;
                    }
                    if (r <= 0.42D) {
                        boolean rareEarth = rng.nextInt(100) < 10;
                        voxels.add(new VoxelPlacement(dx, dy, dz,
                                rareEarth ? "rare_earth_carbonatite" : "diamondiferous_kimberlite",
                                rareEarth ? ZoneRole.COMPANION : ZoneRole.CORE));
                    } else if (r <= 0.76D) {
                        voxels.add(new VoxelPlacement(dx, dy, dz, "kimberlite", ZoneRole.MID_ORE));
                    } else {
                        voxels.add(new VoxelPlacement(dx, dy, dz, "kimberlite_tuff_halo", ZoneRole.HALO));
                    }
                }
            }
        }
        return new LodePlan("kimberlite_breccia_pipe", province, LodeMorphology.PIPE, centerY,
                "diamondiferous_kimberlite", "kimberlite_tuff_halo", List.copyOf(voxels));
    }

    /** 4. Stratiform sedimentary basin seam: either coal seam or evaporite-phosphate-borate basin with roof/floor halo. */
    private static LodePlan planStratiformSeam(LithologyProvince province, Random rng) {
        boolean evaporiteBasin = rng.nextInt(100) < 42;
        int centerY = evaporiteBasin ? (16 + rng.nextInt(32)) : (4 + rng.nextInt(44));
        int rx = 7 + rng.nextInt(3);
        int rz = 6 + rng.nextInt(3);
        String primary = evaporiteBasin ? "evaporite_salt_bed" : "bituminous_coal_seam";
        String companion = evaporiteBasin ? "phosphorite_bed" : "anthracite_coal_seam";
        String halo = evaporiteBasin ? "limestone_calcite_bed" : "bituminous_sandstone_halo";

        List<VoxelPlacement> voxels = new ArrayList<>();
        for (int dx = -rx; dx <= rx; dx++) {
            for (int dz = -rz; dz <= rz; dz++) {
                double norm = (dx * dx) / (double) (rx * rx) + (dz * dz) / (double) (rz * rz);
                if (norm > 1.0D) {
                    continue;
                }
                int undulation = (int) Math.round(Math.sin(dx * 0.35D) * 0.9D + Math.cos(dz * 0.30D) * 0.8D);
                // Roof & floor sedimentary halo
                voxels.add(new VoxelPlacement(dx, undulation + 2, dz, halo, ZoneRole.HALO));
                voxels.add(new VoxelPlacement(dx, undulation - 1, dz, halo, ZoneRole.HALO));
                // Inner 2-block seam
                for (int layer = 0; layer <= 1; layer++) {
                    if (norm > 0.78D) {
                        voxels.add(new VoxelPlacement(dx, undulation + layer, dz, halo, ZoneRole.HALO));
                    } else if (evaporiteBasin && rng.nextInt(100) < 34) {
                        String compBlk = rng.nextInt(100) < 25 ? "borate_deposit" : companion;
                        voxels.add(new VoxelPlacement(dx, undulation + layer, dz, compBlk, ZoneRole.COMPANION));
                    } else if (!evaporiteBasin && layer == 0 && rng.nextInt(100) < 18) {
                        voxels.add(new VoxelPlacement(dx, undulation + layer, dz, companion, ZoneRole.COMPANION));
                    } else {
                        voxels.add(new VoxelPlacement(dx, undulation + layer, dz, primary, ZoneRole.CORE));
                    }
                }
            }
        }
        return new LodePlan(evaporiteBasin ? "evaporite_phosphorite_basin" : "stratiform_coal_seam",
                province, LodeMorphology.STRATIFORM, centerY, primary, halo, List.copyOf(voxels));
    }

    /** 5. Shallow alluvial placer / weathering laterite pocket: cassiterite tin placer or bauxite laterite. */
    private static LodePlan planPlacerPocket(LithologyProvince province, Random rng) {
        boolean bauxite = rng.nextBoolean();
        int centerY = 52 + rng.nextInt(26); // shallow 52..77
        int halfLen = 6 + rng.nextInt(3);
        double angle = rng.nextDouble() * Math.PI;
        double cosA = Math.cos(angle);
        double sinA = Math.sin(angle);
        String primary = bauxite ? "bauxite_laterite_deposit" : "cassiterite_placer_deposit";
        String companion = bauxite ? "poor_magnetite_ore" : "auriferous_quartz_vein";
        String halo = "sedimentary_sandstone_bed";

        List<VoxelPlacement> voxels = new ArrayList<>();
        for (int dx = -halfLen - 2; dx <= halfLen + 2; dx++) {
            for (int dz = -halfLen - 2; dz <= halfLen + 2; dz++) {
                double along = dx * cosA - dz * sinA;
                double across = dx * sinA + dz * cosA;
                double meander = Math.sin(along * 0.4D) * 1.4D;
                double dChannel = Math.abs(across - meander);
                if (Math.abs(along) > halfLen || dChannel > 3.2D) {
                    continue;
                }
                for (int dy = -1; dy <= 1; dy++) {
                    if (dChannel <= 1.8D && Math.abs(dy) <= 1) {
                        boolean isComp = rng.nextInt(100) < 15;
                        voxels.add(new VoxelPlacement(dx, dy, dz,
                                isComp ? companion : primary,
                                isComp ? ZoneRole.COMPANION : ZoneRole.CORE));
                    } else if (dy == 0) {
                        voxels.add(new VoxelPlacement(dx, dy, dz, halo, ZoneRole.HALO));
                    }
                }
            }
        }
        return new LodePlan(bauxite ? "bauxite_laterite_blanket" : "cassiterite_alluvial_placer",
                province, LodeMorphology.PLACER, centerY, primary, halo, List.copyOf(voxels));
    }
}
