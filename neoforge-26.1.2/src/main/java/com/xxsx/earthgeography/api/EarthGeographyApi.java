package com.xxsx.earthgeography.api;

import com.xxsx.earthonminecraft.api.v1.EarthOnMinecraftApi;
import com.xxsx.earthonminecraft.api.v1.GeologyQueryApi;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Public cross-mod API for Earth: Geography (v1.0).
 * Downstream modules (Life Sciences, Physical Sciences, Xuanxue, Magic, Theology, Create/Aeronautics compat)
 * query real-time natural geography snapshots and vertical strata profiles through this entry point.
 */
public final class EarthGeographyApi {
    public static final int API_VERSION = 2;

    private EarthGeographyApi() {
    }

    public enum LodeMorphology {
        LENS("lens"),
        VEIN("vein"),
        PIPE("pipe"),
        STRATIFORM("stratiform"),
        PLACER("placer");

        private final String slug;

        LodeMorphology(String slug) {
            this.slug = slug;
        }

        public String slug() {
            return slug;
        }

        public String translationKey() {
            return "geo.earth_geography.morphology." + slug;
        }

        public static LodeMorphology bySlug(String slug) {
            for (LodeMorphology m : values()) {
                if (m.slug.equalsIgnoreCase(slug)) {
                    return m;
                }
            }
            return LENS;
        }
    }

    public enum ClimateZone {
        TROPICAL("tropical"),
        ARID("arid"),
        TEMPERATE("temperate"),
        CONTINENTAL("continental"),
        POLAR("polar"),
        ALPINE("alpine");

        private final String slug;

        ClimateZone(String slug) {
            this.slug = slug;
        }

        public String slug() {
            return slug;
        }

        public String translationKey() {
            return "geo.earth_geography.climate." + slug;
        }

        public static ClimateZone bySlug(String slug) {
            for (ClimateZone z : values()) {
                if (z.slug.equalsIgnoreCase(slug)) {
                    return z;
                }
            }
            return TEMPERATE;
        }
    }

    public enum LithologyProvince {
        SEDIMENTARY("sedimentary"),
        IGNEOUS("igneous"),
        METAMORPHIC("metamorphic"),
        ALLUVIAL("alluvial"),
        VOLCANIC("volcanic");

        private final String slug;

        LithologyProvince(String slug) {
            this.slug = slug;
        }

        public String slug() {
            return slug;
        }

        public String translationKey() {
            return "geo.earth_geography.lithology." + slug;
        }

        public static LithologyProvince bySlug(String slug) {
            for (LithologyProvince p : values()) {
                if (p.slug.equalsIgnoreCase(slug)) {
                    return p;
                }
            }
            return SEDIMENTARY;
        }
    }

    public enum SoilClass {
        CHERNOZEM("chernozem"),
        LOAM("loam"),
        RED_CLAY("red_clay"),
        SANDY("sandy"),
        PEAT("peat"),
        PERMAFROST("permafrost"),
        SALINE("saline");

        private final String slug;

        SoilClass(String slug) {
            this.slug = slug;
        }

        public String slug() {
            return slug;
        }

        public String translationKey() {
            return "geo.earth_geography.soil." + slug;
        }

        public static SoilClass bySlug(String slug) {
            for (SoilClass s : values()) {
                if (s.slug.equalsIgnoreCase(slug)) {
                    return s;
                }
            }
            return LOAM;
        }
    }

    public record EnvironmentSnapshot(
            int altitudeMeters,
            double latitudeDegrees,
            double temperatureC,
            int humidityPercent,
            double dewPointC,
            double pressureKpa,
            double airDensityKgM3,
            double windSpeedMs,
            ClimateZone climateZone,
            LithologyProvince lithology,
            SoilClass soilClass,
            double soilFertility,
            int groundwaterDepthMeters,
            double tectonicResonance,
            boolean skyExposed
    ) {
        public String weatherTrendLabel() {
            if (pressureKpa < 98.5D) {
                return "低压槽/强降水";
            }
            if (pressureKpa < 100.2D) {
                return "气压偏低/阴雨倾向";
            }
            if (pressureKpa > 102.2D) {
                return "高压晴朗/气流稳定";
            }
            return "气压平稳";
        }
    }

    public record StrataProfile(
            BlockPos origin,
            int drilledDepth,
            LithologyProvince lithology,
            String dominantRockId,
            String detectedLodeId,
            int estimatedReserve,
            double tectonicResonance
    ) {
    }

    /** Samples full natural geography conditions at any world position. */
    public static EnvironmentSnapshot sampleEnvironment(LevelReader level, BlockPos pos) {
        Holder<Biome> biomeHolder = level.getBiome(pos);
        Biome biome = biomeHolder.value();
        float baseTemp = biome.getBaseTemperature();
        float downfall = biome.hasPrecipitation() ? 0.65F : 0.12F;
        boolean raining = level instanceof Level l && l.isRaining();
        boolean thundering = level instanceof Level l && l.isThundering();
        boolean skyExposed = level.canSeeSky(pos.above());

        int alt = GeoMath.altitudeMeters(pos.getY());
        double lat = GeoMath.latitudeDegrees(pos.getZ());
        double tempC = GeoMath.temperatureCelsius(baseTemp, pos.getY(), pos.getZ(), raining);
        int humidity = GeoMath.relativeHumidityPercent(downfall, raining, thundering, pos.getY());
        double dewPoint = GeoMath.dewPointCelsius(tempC, humidity);
        double pressure = GeoMath.pressureKpa(pos.getY(), raining, thundering);
        double airDensity = GeoMath.airDensityKgM3(pressure, tempC);
        double wind = GeoMath.windSpeedMs(pos.getY(), skyExposed, raining, thundering);

        ClimateZone climate = GeoMath.classifyClimate(tempC, humidity, pos.getY());
        LithologyProvince lithology = GeoMath.classifyLithology(pos.getX(), pos.getY(), pos.getZ());

        BlockState surface = level.getBlockState(pos);
        if (surface.isAir()) {
            surface = level.getBlockState(pos.below());
        }
        String blockKey = BuiltInRegistries.BLOCK.getKey(surface.getBlock()).getPath();
        SoilClass soil = GeoMath.classifySoil(climate, blockKey);
        double fertility = GeoMath.soilFertility(soil, humidity);
        int gwDepth = GeoMath.groundwaterDepthMeters(pos.getY(), humidity);
        double tectonic = GeoMath.tectonicResonance(pos.getX(), pos.getY(), pos.getZ(), lithology);

        return new EnvironmentSnapshot(
                alt, lat, tempC, humidity, dewPoint, pressure, airDensity, wind,
                climate, lithology, soil, fertility, gwDepth, tectonic, skyExposed
        );
    }

    /** Drills a vertical column down to maxDepth blocks and queries Earth Core's real mineral deposit API. */
    public static StrataProfile sampleStrata(LevelReader level, BlockPos startPos, int maxDepth) {
        int depth = Math.max(4, Math.min(48, maxDepth));
        Map<String, Integer> rockCounts = new HashMap<>();
        String directOre = "";
        int actualDepth = 0;

        for (int dy = 0; dy < depth; dy++) {
            BlockPos cursor = startPos.below(dy);
            if (cursor.getY() < level.getMinY()) {
                break;
            }
            actualDepth = dy + 1;
            BlockState state = level.getBlockState(cursor);
            if (state.isAir()) {
                continue;
            }
            String blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
            rockCounts.merge(blockId, 1, Integer::sum);

            Optional<GeologyQueryApi.GeologySample> sample = EarthOnMinecraftApi.geology().inspect(level, cursor);
            if (sample.isPresent() && sample.get().earthNaturalSource() && directOre.isEmpty()) {
                directOre = sample.get().blockId().getPath();
            }
        }

        String dominantRock = rockCounts.entrySet().stream()
                .max(Comparator.comparingInt(Map.Entry::getValue))
                .map(Map.Entry::getKey)
                .orElse("minecraft:stone");

        List<GeologyQueryApi.RemoteDepositOutline> deposits =
                EarthOnMinecraftApi.geology().queryDeposits(level, startPos, 48);
        String lodeId = directOre;
        int reserve = 0;
        if (!deposits.isEmpty()) {
            GeologyQueryApi.RemoteDepositOutline best = deposits.get(0);
            lodeId = best.lodeId();
            reserve = best.estimatedReserve();
        } else if (!directOre.isEmpty()) {
            reserve = 24;
        }

        LithologyProvince lithology = GeoMath.classifyLithology(startPos.getX(), startPos.getY(), startPos.getZ());
        double tectonic = GeoMath.tectonicResonance(startPos.getX(), startPos.getY(), startPos.getZ(), lithology);
        return new StrataProfile(startPos, actualDepth, lithology, dominantRock, lodeId, reserve, tectonic);
    }

    /** Convenience wrapper for nearest Earth Core deposit within radius blocks. */
    public static Optional<GeologyQueryApi.RemoteDepositOutline> nearestDeposit(LevelReader level, BlockPos pos, int radius) {
        List<GeologyQueryApi.RemoteDepositOutline> list = EarthOnMinecraftApi.geology().queryDeposits(level, pos, radius);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    public record SeismicSurveyReport(
            BlockPos origin,
            LithologyProvince lithology,
            boolean detected,
            LodeMorphology morphology,
            String primaryLodeId,
            String companionForecast,
            BlockPos targetPos,
            int horizontalDistance,
            int depthDelta,
            int estimatedReserve,
            int anomalyStrengthPct,
            boolean hasAlterationHalo
    ) {
    }

    /** Infers the realistic 3D spatial morphology of an Earth Core deposit ID. */
    public static LodeMorphology inferMorphology(String lodeId) {
        if (lodeId == null || lodeId.isEmpty()) {
            return LodeMorphology.LENS;
        }
        String lower = lodeId.toLowerCase(java.util.Locale.ROOT);
        if (lower.contains("kimberlite") || lower.contains("pipe") || lower.contains("carbonatite")) {
            return LodeMorphology.PIPE;
        }
        if (lower.contains("vein") || lower.contains("chalcopyrite") || lower.contains("auriferous")
                || lower.contains("cinnabar") || lower.contains("beryl")) {
            return LodeMorphology.VEIN;
        }
        if (lower.contains("coal") || lower.contains("seam") || lower.contains("salt")
                || lower.contains("phosphorite") || lower.contains("borate") || lower.contains("limestone")
                || lower.contains("sandstone")) {
            return LodeMorphology.STRATIFORM;
        }
        if (lower.contains("placer") || lower.contains("cassiterite") || lower.contains("bauxite")
                || lower.contains("laterite")) {
            return LodeMorphology.PLACER;
        }
        return LodeMorphology.LENS;
    }

    /** Returns the expected companion / halo mineral suite for a given deposit ID. */
    public static String companionForecastFor(String lodeId) {
        if (lodeId == null || lodeId.isEmpty()) {
            return "无显著伴生";
        }
        String lower = lodeId.toLowerCase(java.util.Locale.ROOT);
        if (lower.contains("magnetite")) {
            return "贫/普/富磁铁矿分带 + 凝灰岩蚀变晕";
        }
        if (lower.contains("chalcopyrite") || lower.contains("auriferous")) {
            return "黄铜矿 + 含金石英脉 + 花岗/方解石晕";
        }
        if (lower.contains("kimberlite")) {
            return "含钻金伯利岩核心 + 凝灰角砾岩筒晕";
        }
        if (lower.contains("coal")) {
            return "烟煤/无烟煤层 + 砂岩/深板岩顶底板";
        }
        if (lower.contains("salt") || lower.contains("phosphorite") || lower.contains("borate")) {
            return "蒸发岩盐 + 磷块岩 + 硼酸盐 + 石灰岩围岩";
        }
        if (lower.contains("cassiterite") || lower.contains("bauxite")) {
            return "锡石/铝土矿 + 冲积重砂与风化黏土";
        }
        if (lower.contains("galena") || lower.contains("sphalerite")) {
            return "方铅矿 + 闪锌矿多金属硫化物";
        }
        if (lower.contains("rare_earth") || lower.contains("uraninite")) {
            return "稀土碳酸岩 + 独居石与微量晶质铀矿";
        }
        return "围岩矿化晕与微量伴生矿物";
    }

    /** Runs a shallow elastic seismic survey across loaded chunks up to {@code radius} blocks. */
    public static SeismicSurveyReport runSeismicSurvey(LevelReader level, BlockPos origin, int radius) {
        int clampedRadius = Math.max(16, Math.min(80, radius));
        LithologyProvince lithology = GeoMath.classifyLithology(origin.getX(), origin.getY(), origin.getZ());
        double tectonic = GeoMath.tectonicResonance(origin.getX(), origin.getY(), origin.getZ(), lithology);
        List<GeologyQueryApi.RemoteDepositOutline> deposits =
                EarthOnMinecraftApi.geology().queryDeposits(level, origin, clampedRadius);

        boolean hasHalo = false;
        GeologyQueryApi.RemoteDepositOutline primary = null;
        for (GeologyQueryApi.RemoteDepositOutline d : deposits) {
            if (d.lodeId().endsWith("_halo")) {
                hasHalo = true;
            } else if (primary == null) {
                primary = d;
            }
        }
        if (primary == null && !deposits.isEmpty()) {
            primary = deposits.get(0);
        }

        if (primary == null) {
            int baseAnomaly = (int) Math.round(tectonic * 35.0D);
            return new SeismicSurveyReport(
                    origin, lithology, false, LodeMorphology.LENS, "", "无显著伴生",
                    origin, 0, 0, 0, baseAnomaly, hasHalo);
        }

        LodeMorphology morph = inferMorphology(primary.lodeId());
        String companions = companionForecastFor(primary.lodeId());
        BlockPos target = primary.nearestPos();
        int horizDist = (int) Math.round(primary.horizontalDistance());
        int depthDelta = target.getY() - origin.getY();
        int anomaly = (int) Math.min(99, Math.max(42, Math.round(52.0D + tectonic * 28.0D + Math.min(20.0D, primary.estimatedReserve() / 25.0D))));

        return new SeismicSurveyReport(
                origin, lithology, true, morph, primary.lodeId(), companions,
                target, horizDist, depthDelta, primary.estimatedReserve(), anomaly, hasHalo);
    }
}
