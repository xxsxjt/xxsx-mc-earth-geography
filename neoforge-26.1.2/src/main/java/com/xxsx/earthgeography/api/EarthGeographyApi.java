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
    public static final int API_VERSION = 1;

    private EarthGeographyApi() {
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
}
