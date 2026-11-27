package com.xxsx.earth.geography.api;

import java.util.Locale;

/**
 * Pure deterministic physical geography equations (ISA barometric atmosphere, lapse rate,
 * simulated latitude, Köppen-style climate classification, lithology province, soil fertility,
 * and tectonic fracture resonance). Decoupled from Minecraft runtime classes for fast unit testing.
 */
public final class GeoMath {
    public static final int SEA_LEVEL_Y = 63;
    public static final double SEA_LEVEL_PRESSURE_KPA = 101.325D;
    public static final double LAPSE_RATE_C_PER_BLOCK = 0.045D; // noticeable gameplay lapse (~4.5°C per 100 blocks)
    public static final double DRY_AIR_GAS_CONSTANT = 287.05D;  // J/(kg·K)
    public static final double METERS_PER_DEGREE_LAT = 128.0D;  // 11,520 blocks pole-to-equator scale

    private GeoMath() {
    }

    /** Altitude in meters relative to Overworld sea level (Y = 63). */
    public static int altitudeMeters(int blockY) {
        return blockY - SEA_LEVEL_Y;
    }

    /**
     * International Standard Atmosphere (ISA) barometric pressure in kPa, scaled gently for MC height range,
     * with a weather pressure anomaly (-1.8 kPa in rain, -3.6 kPa in thunder).
     */
    public static double pressureKpa(int blockY, boolean raining, boolean thundering) {
        double effectiveAltM = altitudeMeters(blockY) * 14.0D; // maps Y=63..320 to 0..3,598m
        double factor = Math.max(0.25D, 1.0D - 2.25577e-5D * effectiveAltM);
        double base = SEA_LEVEL_PRESSURE_KPA * Math.pow(factor, 5.25588D);
        if (thundering) {
            base -= 3.6D;
        } else if (raining) {
            base -= 1.8D;
        }
        return clamp(round2(base), 35.0D, 118.0D);
    }

    /**
     * Ideal-gas moist air density in kg/m³ (ready for Create: Aeronautics / aviation lift & drag curves).
     */
    public static double airDensityKgM3(double pressureKpa, double temperatureC) {
        double tempK = Math.max(180.0D, temperatureC + 273.15D);
        double pressurePa = Math.max(10_000.0D, pressureKpa * 1000.0D);
        return round3(pressurePa / (DRY_AIR_GAS_CONSTANT * tempK));
    }

    /** Simulated latitude in degrees [-85.0, +85.0] derived from Z coordinate (North = negative Z). */
    public static double latitudeDegrees(int blockZ) {
        double raw = -blockZ / METERS_PER_DEGREE_LAT;
        return clamp(round1(raw), -85.0D, 85.0D);
    }

    /** Formats latitude as e.g. "23.5°N" or "12.0°S". */
    public static String formatLatitude(double latDeg) {
        char hemi = latDeg >= 0.0D ? 'N' : 'S';
        return String.format(Locale.ROOT, "%.1f°%c", Math.abs(latDeg), hemi);
    }

    /**
     * Ambient Celsius temperature combining biome base temperature [0..2], altitude lapse rate,
     * latitude gradient, and precipitation cooling.
     */
    public static double temperatureCelsius(float biomeBaseTemp, int blockY, int blockZ, boolean raining) {
        // Vanilla biome temps: 0.0 (snowy ~ -6°C), 0.5 (forest ~ 12°C), 0.8 (plains ~ 20°C), 2.0 (desert ~ 38°C)
        double baseC = -6.0D + biomeBaseTemp * 22.0D;
        int alt = altitudeMeters(blockY);
        double altAdj = alt > 0 ? -(alt * LAPSE_RATE_C_PER_BLOCK) : -(alt * 0.035D); // geothermal gradient underground
        double latAbs = Math.abs(latitudeDegrees(blockZ));
        double latAdj = -(Math.max(0.0D, latAbs - 25.0D) * 0.14D);
        double rainAdj = raining ? -2.4D : 0.0D;
        return clamp(round1(baseC + altAdj + latAdj + rainAdj), -45.0D, 55.0D);
    }

    /** Relative humidity [8..100%] derived from biome humidity [0..1], weather, and altitude. */
    public static int relativeHumidityPercent(float biomeDownfall, boolean raining, boolean thundering, int blockY) {
        double base = 18.0D + clamp(biomeDownfall, 0.0D, 1.2D) * 62.0D;
        if (thundering) {
            base += 22.0D;
        } else if (raining) {
            base += 16.0D;
        }
        int alt = altitudeMeters(blockY);
        if (alt > 60) {
            base -= (alt - 60) * 0.12D;
        }
        return (int) Math.round(clamp(base, 8.0D, 100.0D));
    }

    /** Magnus-formula dew point in °C. */
    public static double dewPointCelsius(double tempC, int humidityPercent) {
        double rh = clamp(humidityPercent, 5.0D, 100.0D) / 100.0D;
        double a = 17.27D;
        double b = 237.7D;
        double alpha = ((a * tempC) / (b + tempC)) + Math.log(rh);
        return round1((b * alpha) / (a - alpha));
    }

    /** Wind speed estimate in m/s based on altitude, sky exposure, and storms. */
    public static double windSpeedMs(int blockY, boolean skyExposed, boolean raining, boolean thundering) {
        if (!skyExposed) {
            return 0.4D;
        }
        double base = 2.2D + Math.max(0, altitudeMeters(blockY)) * 0.06D;
        if (thundering) {
            base += 14.5D;
        } else if (raining) {
            base += 5.5D;
        }
        return round1(clamp(base, 0.4D, 34.0D));
    }

    /** Classifies the local climate zone. */
    public static EarthGeographyApi.ClimateZone classifyClimate(double tempC, int humidityPct, int blockY) {
        if (altitudeMeters(blockY) >= 85 && tempC <= 8.0D) {
            return EarthGeographyApi.ClimateZone.ALPINE;
        }
        if (tempC <= -2.0D) {
            return EarthGeographyApi.ClimateZone.POLAR;
        }
        if (humidityPct <= 28 && tempC >= 16.0D) {
            return EarthGeographyApi.ClimateZone.ARID;
        }
        if (tempC >= 24.0D && humidityPct >= 58) {
            return EarthGeographyApi.ClimateZone.TROPICAL;
        }
        if (tempC >= 8.0D && humidityPct >= 45) {
            return EarthGeographyApi.ClimateZone.TEMPERATE;
        }
        return EarthGeographyApi.ClimateZone.CONTINENTAL;
    }

    /** Deterministic regional lithology province from chunk-scale macro coordinates. */
    public static EarthGeographyApi.LithologyProvince classifyLithology(int blockX, int blockY, int blockZ) {
        if (blockY < -8) {
            return EarthGeographyApi.LithologyProvince.METAMORPHIC;
        }
        int regionX = Math.floorDiv(blockX, 96);
        int regionZ = Math.floorDiv(blockZ, 96);
        long hash = mix(regionX * 341873128712L ^ regionZ * 132897987541L);
        int bucket = (int) Math.floorMod(hash, 100);
        if (bucket < 32) {
            return EarthGeographyApi.LithologyProvince.SEDIMENTARY;
        }
        if (bucket < 56) {
            return EarthGeographyApi.LithologyProvince.IGNEOUS;
        }
        if (bucket < 74) {
            return EarthGeographyApi.LithologyProvince.ALLUVIAL;
        }
        if (bucket < 90) {
            return EarthGeographyApi.LithologyProvince.METAMORPHIC;
        }
        return EarthGeographyApi.LithologyProvince.VOLCANIC;
    }

    /** Soil class derived from climate zone + surface block hint. */
    public static EarthGeographyApi.SoilClass classifySoil(EarthGeographyApi.ClimateZone climate, String surfaceHint) {
        String h = surfaceHint == null ? "" : surfaceHint.toLowerCase(Locale.ROOT);
        if (climate == EarthGeographyApi.ClimateZone.POLAR || h.contains("snow") || h.contains("ice")) {
            return EarthGeographyApi.SoilClass.PERMAFROST;
        }
        if (h.contains("mud") || h.contains("moss") || h.contains("podzol")) {
            return EarthGeographyApi.SoilClass.PEAT;
        }
        if (h.contains("red_sand") || h.contains("terracotta") || h.contains("clay")) {
            return EarthGeographyApi.SoilClass.RED_CLAY;
        }
        if (h.contains("sand") || climate == EarthGeographyApi.ClimateZone.ARID) {
            return climate == EarthGeographyApi.ClimateZone.ARID
                    ? EarthGeographyApi.SoilClass.SALINE
                    : EarthGeographyApi.SoilClass.SANDY;
        }
        if (climate == EarthGeographyApi.ClimateZone.TEMPERATE && (h.contains("grass") || h.contains("farmland") || h.contains("dirt"))) {
            return EarthGeographyApi.SoilClass.CHERNOZEM;
        }
        if (climate == EarthGeographyApi.ClimateZone.TROPICAL) {
            return EarthGeographyApi.SoilClass.RED_CLAY;
        }
        return EarthGeographyApi.SoilClass.LOAM;
    }

    /** Agricultural soil fertility [0.10 .. 1.00] usable by Earth: Life Sciences. */
    public static double soilFertility(EarthGeographyApi.SoilClass soil, int humidityPct) {
        double base = switch (soil) {
            case CHERNOZEM -> 0.92D;
            case LOAM -> 0.78D;
            case PEAT -> 0.72D;
            case RED_CLAY -> 0.56D;
            case SANDY -> 0.36D;
            case SALINE -> 0.22D;
            case PERMAFROST -> 0.16D;
        };
        double moistureAdj = (humidityPct - 50) * 0.002D;
        return round2(clamp(base + moistureAdj, 0.10D, 1.00D));
    }

    /** Estimated groundwater table depth in meters below surface. */
    public static int groundwaterDepthMeters(int blockY, int humidityPct) {
        int altAboveSea = Math.max(0, altitudeMeters(blockY));
        double depth = 4.0D + altAboveSea * 0.55D - (humidityPct - 40) * 0.08D;
        return (int) Math.round(clamp(depth, 2.0D, 64.0D));
    }

    /**
     * Tectonic / geomagnetic fracture resonance [0.05 .. 1.00].
     * Peaks along volcanic rifts, deep strata, and high peaks — directly usable as leyline weight
     * by Xuanxue / Magic / Theology addons.
     */
    public static double tectonicResonance(int blockX, int blockY, int blockZ, EarthGeographyApi.LithologyProvince lithology) {
        double wave = 0.5D + 0.5D * Math.sin((blockX * 0.017D) + Math.cos(blockZ * 0.013D) * 2.1D);
        double lithoBonus = switch (lithology) {
            case VOLCANIC -> 0.28D;
            case METAMORPHIC -> 0.18D;
            case IGNEOUS -> 0.12D;
            case SEDIMENTARY -> 0.04D;
            case ALLUVIAL -> 0.0D;
        };
        double reliefBonus = Math.abs(altitudeMeters(blockY)) > 45 ? 0.12D : 0.0D;
        return round2(clamp(0.15D + wave * 0.55D + lithoBonus + reliefBonus, 0.05D, 1.00D));
    }

    /** Cardinal/intercardinal bearing label from (dx, dz) in Minecraft coordinates (North = -Z, East = +X). */
    public static String cardinalBearing(double dx, double dz) {
        if (Math.hypot(dx, dz) < 0.5D) {
            return "正下方";
        }
        double deg = Math.toDegrees(Math.atan2(dx, -dz));
        if (deg < 0) {
            deg += 360.0D;
        }
        String[] dirs = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
        int idx = (int) Math.round(deg / 45.0D) % 8;
        return dirs[idx];
    }

    /** Recommended crops summary string based on climate + fertility (bridge to Earth: Life Sciences). */
    public static String recommendedCrops(EarthGeographyApi.ClimateZone climate, double fertility) {
        if (fertility < 0.25D) {
            return "耐旱/改良绿肥（需先培肥或灌溉）";
        }
        return switch (climate) {
            case TROPICAL -> "稻谷、甘蔗、可可、竹类与热带药草";
            case ARID -> "仙人掌、耐旱谷物与绿洲灌溉作物";
            case TEMPERATE -> "小麦、马铃薯、胡萝卜、甜菜与果木";
            case CONTINENTAL -> "冬小麦、黑麦、根茎作物与耐寒牧草";
            case ALPINE -> "青稞、耐寒薯类与高山药材";
            case POLAR -> "温室作物或极地苔藓（露天生长期不足）";
        };
    }

    public static double solarElevationDegrees(long dayTime, double latitudeDeg) {
        long t = Math.floorMod(dayTime, 24000L);
        // 0 = sunrise (6:00), 6000 = noon (12:00), 12000 = sunset (18:00)
        double hourAngleRad = ((t - 6000L) / 24000.0D) * 2.0D * Math.PI;
        double latRad = Math.toRadians(latitudeDeg);
        double sinElev = Math.cos(latRad) * Math.cos(hourAngleRad);
        return round1(Math.toDegrees(Math.asin(clamp(sinElev, -1.0D, 1.0D))));
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xbf58476d1ce4e5b9L;
        z = (z ^ (z >>> 27)) * 0x94d049bb133111ebL;
        return z ^ (z >>> 31);
    }

    public static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    public static double round1(double v) {
        return Math.round(v * 10.0D) / 10.0D;
    }

    public static double round2(double v) {
        return Math.round(v * 100.0D) / 100.0D;
    }

    public static double round3(double v) {
        return Math.round(v * 1000.0D) / 1000.0D;
    }
}
