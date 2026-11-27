package com.xxsx.earth.geography;

import com.xxsx.earth.geography.api.EarthGeographyApi;
import com.xxsx.earth.geography.api.GeoMath;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EarthGeographyMathTest {

    @Test
    void barometricPressureAndAirDensityDecreaseWithAltitude() {
        double pSea = GeoMath.pressureKpa(GeoMath.SEA_LEVEL_Y, false, false);
        double pPeak = GeoMath.pressureKpa(200, false, false);
        double pStorm = GeoMath.pressureKpa(GeoMath.SEA_LEVEL_Y, true, true);
        assertEquals(101.33D, pSea, 0.05D);
        assertTrue(pPeak < pSea - 15.0D, "High mountain should have significantly lower barometric pressure");
        assertTrue(pStorm < pSea - 3.0D, "Thunderstorm should lower ambient pressure");

        double rhoSea = GeoMath.airDensityKgM3(pSea, 15.0D);
        double rhoPeak = GeoMath.airDensityKgM3(pPeak, 0.0D);
        assertEquals(1.225D, rhoSea, 0.01D);
        assertTrue(rhoPeak < rhoSea, "Air density must drop with altitude");
    }

    @Test
    void temperatureLapseLatitudeAndClimateClassificationWorkDeterministically() {
        double tSea = GeoMath.temperatureCelsius(0.8F, 63, 0, false);
        double tMountain = GeoMath.temperatureCelsius(0.8F, 220, 0, false);
        double tPolar = GeoMath.temperatureCelsius(0.0F, 63, -8000, false);
        assertTrue(tMountain < tSea - 5.0D);
        assertTrue(tPolar < -5.0D);

        assertEquals("0.0°N", GeoMath.formatLatitude(GeoMath.latitudeDegrees(0)));
        assertTrue(GeoMath.formatLatitude(GeoMath.latitudeDegrees(-2560)).endsWith("°N"));
        assertTrue(GeoMath.formatLatitude(GeoMath.latitudeDegrees(2560)).endsWith("°S"));

        assertEquals(EarthGeographyApi.ClimateZone.TROPICAL, GeoMath.classifyClimate(29.0D, 80, 64));
        assertEquals(EarthGeographyApi.ClimateZone.ARID, GeoMath.classifyClimate(34.0D, 15, 70));
        assertEquals(EarthGeographyApi.ClimateZone.ALPINE, GeoMath.classifyClimate(2.0D, 50, 175));
        assertEquals(EarthGeographyApi.ClimateZone.POLAR, GeoMath.classifyClimate(-12.0D, 45, 64));
    }

    @Test
    void soilFertilityBearingsAndTectonicResonanceAreBounded() {
        double chernozem = GeoMath.soilFertility(EarthGeographyApi.SoilClass.CHERNOZEM, 60);
        double permafrost = GeoMath.soilFertility(EarthGeographyApi.SoilClass.PERMAFROST, 40);
        assertTrue(chernozem > 0.85D && chernozem <= 1.0D);
        assertTrue(permafrost < 0.25D && permafrost >= 0.10D);

        assertEquals("N", GeoMath.cardinalBearing(0, -10));
        assertEquals("E", GeoMath.cardinalBearing(10, 0));
        assertEquals("SW", GeoMath.cardinalBearing(-10, 10));

        double res = GeoMath.tectonicResonance(512, -20, -300, EarthGeographyApi.LithologyProvince.VOLCANIC);
        assertTrue(res >= 0.05D && res <= 1.0D);
    }
}
