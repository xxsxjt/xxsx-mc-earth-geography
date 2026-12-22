package com.xxsx.earth.geography;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Pure-Java survey guidance, precision mining bonus yield, and hydro-agronomy calculation logic.
 * Zero client-class or Minecraft-registry dependencies so JUnit 5 tests can validate every branch directly.
 */
public final class GeoSurveyFeedback {
    private GeoSurveyFeedback() {
    }

    public record RayPoint(double x, double y, double z) {
    }

    public record MiningYieldBonus(String bonusItemId, int count, String tierKey) {
        public static final MiningYieldBonus NONE = new MiningYieldBonus("", 0, "geo.earth_geography.tier.wood");

        public boolean hasBonus() {
            return count > 0 && bonusItemId != null && !bonusItemId.isEmpty();
        }
    }

    /**
     * Computes 3D world-space particle coordinates pointing from origin toward an ore/lode target.
     * If the target is almost directly underfoot/overhead (horizontal distance < 1.2m), generates
     * a vertical helix indicator so the player immediately knows to dig down/up.
     */
    public static List<RayPoint> computeGuideRayPoints(
            double ox, double oy, double oz,
            double tx, double ty, double tz,
            double maxLen,
            int steps
    ) {
        int clampedSteps = Math.max(3, Math.min(24, steps));
        double clampedLen = Math.max(1.5D, Math.min(20.0D, maxLen));
        double dx = tx - ox;
        double dy = ty - oy;
        double dz = tz - oz;
        double horiz = Math.hypot(dx, dz);
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);

        List<RayPoint> points = new ArrayList<>(clampedSteps);
        if (dist < 0.25D || horiz < 1.2D) {
            double dirY = dy <= 0.0D ? -1.0D : 1.0D;
            for (int i = 1; i <= clampedSteps; i++) {
                double t = (double) i / (double) clampedSteps;
                double angle = t * Math.PI * 2.0D;
                double radius = 0.45D * (1.0D - 0.35D * t);
                points.add(new RayPoint(
                        ox + Math.cos(angle) * radius,
                        oy + dirY * (0.3D + t * Math.min(3.5D, Math.max(1.5D, Math.abs(dy)))),
                        oz + Math.sin(angle) * radius
                ));
            }
            return points;
        }

        double len = Math.min(clampedLen, dist);
        double ux = dx / dist;
        double uy = dy / dist;
        double uz = dz / dist;
        for (int i = 1; i <= clampedSteps; i++) {
            double d = 0.85D + ((len - 0.85D) * i) / clampedSteps;
            points.add(new RayPoint(ox + ux * d, oy + uy * d, oz + uz * d));
        }
        return points;
    }

    /**
     * Computes real bonus mineral drops awarded when breaking an actual ore or Earth Core deposit block
     * after prospecting (active survey lock or carrying a drafted Geological Report / Prospect Map in range).
     * Exploit-proof: returns NONE for non-ore blocks or unprospected mining.
     */
    public static MiningYieldBonus computeMiningBonusYield(
            String blockPath,
            boolean hasProspectLock,
            boolean inChartedZone,
            int surveyGradePct
    ) {
        if ((!hasProspectLock && !inChartedZone) || blockPath == null || blockPath.isBlank()) {
            return MiningYieldBonus.NONE;
        }
        String p = blockPath.toLowerCase(Locale.ROOT);
        int grade = Math.max(0, Math.min(100, surveyGradePct));
        boolean highPrecision = (hasProspectLock && inChartedZone) || grade >= 75;
        String tierKey = toolTierHintForOre(p);

        if (p.contains("coal_ore") || p.contains("coal_seam") || p.contains("anthracite") || p.contains("lignite")) {
            return new MiningYieldBonus("minecraft:coal", highPrecision ? 2 : 1, tierKey);
        }
        if (p.contains("copper_ore") || p.contains("malachite") || p.contains("chalcopyrite") || p.contains("bornite")) {
            return new MiningYieldBonus("minecraft:raw_copper", highPrecision ? 2 : 1, tierKey);
        }
        if (p.contains("iron_ore") || p.contains("hematite") || p.contains("magnetite") || p.contains("limonite") || p.contains("siderite")) {
            return new MiningYieldBonus("minecraft:raw_iron", highPrecision ? 2 : 1, tierKey);
        }
        if (p.contains("gold_ore") || p.contains("native_gold") || p.contains("auric") || p.contains("electrum")) {
            return new MiningYieldBonus("minecraft:raw_gold", highPrecision ? 2 : 1, tierKey);
        }
        if (p.contains("lapis_ore") || p.contains("lazurite") || p.contains("cobalt")) {
            return new MiningYieldBonus("minecraft:lapis_lazuli", highPrecision ? 3 : 2, tierKey);
        }
        if (p.contains("redstone_ore") || p.contains("cinnabar")) {
            return new MiningYieldBonus("minecraft:redstone", highPrecision ? 3 : 2, tierKey);
        }
        if (p.contains("emerald_ore") || p.contains("beryl") || p.contains("jade")) {
            return new MiningYieldBonus("minecraft:emerald", 1, tierKey);
        }
        if (p.contains("diamond_ore") || p.contains("kimberlite")) {
            return new MiningYieldBonus("minecraft:diamond", 1, tierKey);
        }
        if (p.contains("deposit") || p.contains("lode") || p.endsWith("_ore")) {
            return new MiningYieldBonus("minecraft:iron_nugget", highPrecision ? 3 : 2, tierKey);
        }
        return MiningYieldBonus.NONE;
    }

    /**
     * Computes how many real crops are boosted during Hydro-Agronomy conditioning using a sampled
     * Soil Sample or drafted Climate Atlas Scroll, scaled monotonically by real sampled soil fertility.
     */
    public static int computeAgronomyTargets(int fertilityPct, boolean isDraftedAtlas) {
        int clamped = Math.max(0, Math.min(100, fertilityPct));
        int base;
        if (clamped >= 80) {
            base = 4;
        } else if (clamped >= 55) {
            base = 3;
        } else if (clamped >= 25) {
            base = 2;
        } else {
            base = 1;
        }
        int boosted = isDraftedAtlas ? base + (clamped >= 80 ? 2 : 1) : base;
        return Math.max(1, Math.min(6, boosted));
    }

    public static boolean isWithinChartedRadius(int px, int pz, int rx, int rz, int radiusBlocks) {
        if (radiusBlocks <= 0) {
            return false;
        }
        long dx = (long) px - (long) rx;
        long dz = (long) pz - (long) rz;
        return (dx * dx + dz * dz) <= (long) radiusBlocks * (long) radiusBlocks;
    }

    public static String toolTierHintForOre(String blockPath) {
        if (blockPath == null || blockPath.isBlank()) {
            return "geo.earth_geography.tier.stone";
        }
        String p = blockPath.toLowerCase(Locale.ROOT);
        if (p.contains("diamond") || p.contains("emerald") || p.contains("redstone")
                || p.contains("gold") || p.contains("kimberlite") || p.contains("chromite")
                || p.contains("tungsten") || p.contains("uranium") || p.contains("titanium")) {
            return "geo.earth_geography.tier.iron";
        }
        if (p.contains("iron") || p.contains("copper") || p.contains("lapis")
                || p.contains("hematite") || p.contains("magnetite") || p.contains("malachite")
                || p.contains("chalcopyrite") || p.contains("galena") || p.contains("cassiterite")) {
            return "geo.earth_geography.tier.stone";
        }
        return "geo.earth_geography.tier.wood";
    }

    public static String formatSignedDelta(int delta) {
        return delta > 0 ? "+" + delta : Integer.toString(delta);
    }
}
