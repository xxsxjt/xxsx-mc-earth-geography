package com.xxsx.earth.geography;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class GeoSurveyFeedbackTest {

    @Test
    void guideRayPointsAimTowardTargetAndClampLength() {
        List<GeoSurveyFeedback.RayPoint> pts = GeoSurveyFeedback.computeGuideRayPoints(
                0.0, 64.0, 0.0,
                30.0, 64.0, 0.0,
                10.0, 10
        );
        assertEquals(10, pts.size());
        GeoSurveyFeedback.RayPoint first = pts.getFirst();
        GeoSurveyFeedback.RayPoint last = pts.getLast();
        assertTrue(first.x() > 0.8 && last.x() > first.x(), "Ray should advance along +X");
        assertEquals(10.0, last.x(), 0.05, "Ray length should clamp to maxLen");
        assertEquals(64.0, last.y(), 0.05);
        assertEquals(0.0, last.z(), 0.05);
    }

    @Test
    void guideRayDirectlyUnderfootFormsDownwardSpiral() {
        List<GeoSurveyFeedback.RayPoint> pts = GeoSurveyFeedback.computeGuideRayPoints(
                10.0, 64.0, 10.0,
                10.2, 50.0, 10.1,
                10.0, 8
        );
        assertEquals(8, pts.size());
        assertTrue(pts.getFirst().y() < 64.0, "Underfoot spiral must descend");
        assertTrue(pts.getLast().y() < pts.getFirst().y(), "Spiral must progress downward");
    }

    @Test
    void miningBonusYieldRequiresProspectingAndRealOres() {
        // Unprospected mining yields nothing
        assertFalse(GeoSurveyFeedback.computeMiningBonusYield("iron_ore", false, false, 90).hasBonus());
        // Non-ore blocks never trigger bonus even when prospected
        assertFalse(GeoSurveyFeedback.computeMiningBonusYield("stone", true, true, 100).hasBonus());
        assertFalse(GeoSurveyFeedback.computeMiningBonusYield("oak_log", true, true, 100).hasBonus());

        // Vanilla basic ores grant real extra drops with active lock
        GeoSurveyFeedback.MiningYieldBonus coal = GeoSurveyFeedback.computeMiningBonusYield("coal_ore", true, false, 60);
        assertEquals("minecraft:coal", coal.bonusItemId());
        assertEquals(1, coal.count());
        assertEquals("geo.earth_geography.tier.wood", coal.tierKey());

        GeoSurveyFeedback.MiningYieldBonus copper = GeoSurveyFeedback.computeMiningBonusYield("deepslate_copper_ore", true, false, 60);
        assertEquals("minecraft:raw_copper", copper.bonusItemId());
        assertEquals(1, copper.count());
        assertEquals("geo.earth_geography.tier.stone", copper.tierKey());

        // High precision (both lock + charted zone, or >= 75% grade) scales basic ore bonus to +2
        GeoSurveyFeedback.MiningYieldBonus ironHigh = GeoSurveyFeedback.computeMiningBonusYield("iron_ore", true, true, 80);
        assertEquals("minecraft:raw_iron", ironHigh.bonusItemId());
        assertEquals(2, ironHigh.count());

        // Earth Core composite deposits map by mineral family
        GeoSurveyFeedback.MiningYieldBonus hematite = GeoSurveyFeedback.computeMiningBonusYield("deposit_hematite_iron", false, true, 85);
        assertEquals("minecraft:raw_iron", hematite.bonusItemId());
        assertEquals(2, hematite.count());

        // Deep precious ores keep balanced +1 bonus and iron-tier hint
        GeoSurveyFeedback.MiningYieldBonus diamond = GeoSurveyFeedback.computeMiningBonusYield("deepslate_diamond_ore", true, true, 95);
        assertEquals("minecraft:diamond", diamond.bonusItemId());
        assertEquals(1, diamond.count());
        assertEquals("geo.earth_geography.tier.iron", diamond.tierKey());
    }

    @Test
    void agronomyTargetsScaleMonotonicallyWithFertilityAndAtlas() {
        int lowSample = GeoSurveyFeedback.computeAgronomyTargets(15, false);
        int midSample = GeoSurveyFeedback.computeAgronomyTargets(45, false);
        int richSample = GeoSurveyFeedback.computeAgronomyTargets(70, false);
        int primeSample = GeoSurveyFeedback.computeAgronomyTargets(90, false);
        int primeAtlas = GeoSurveyFeedback.computeAgronomyTargets(90, true);

        assertTrue(lowSample >= 1);
        assertTrue(midSample > lowSample);
        assertTrue(richSample > midSample);
        assertTrue(primeSample > richSample);
        assertTrue(primeAtlas > primeSample);
        assertTrue(primeAtlas <= 6);
    }

    @Test
    void chartedRadiusCheckRespectsBoundary() {
        assertTrue(GeoSurveyFeedback.isWithinChartedRadius(100, 200, 100, 296, 96));
        assertFalse(GeoSurveyFeedback.isWithinChartedRadius(100, 200, 100, 297, 96));
        assertFalse(GeoSurveyFeedback.isWithinChartedRadius(0, 0, 0, 0, 0));
    }

    @Test
    void zeroSendSystemMessageChatSpamAcrossMainSources() throws IOException {
        Path mainJava = Path.of("src/main/java");
        try (Stream<Path> s = Files.walk(mainJava)) {
            for (Path p : s.filter(f -> f.toString().endsWith(".java")).toList()) {
                String txt = Files.readString(p, StandardCharsets.UTF_8);
                assertFalse(txt.contains("sendSystemMessage("),
                        "Chat spam regression: sendSystemMessage found in " + mainJava.relativize(p));
            }
        }
    }

    @Test
    void surveyTableHasHopperFilteringAndVisualGuide() throws IOException {
        String be = Files.readString(
                Path.of("src/main/java/com/xxsx/earth/geography/GeoBlockEntities.java"),
                StandardCharsets.UTF_8);
        assertTrue(be.contains("implements WorldlyContainer"), "SurveyTableBlockEntity must implement WorldlyContainer");
        assertTrue(be.contains("canPlaceItem(int slot, ItemStack stack)"), "SurveyTableBlockEntity must filter slot placement");
        assertTrue(be.contains("canPlaceItemThroughFace("), "SurveyTableBlockEntity must filter hopper insertion");
        assertTrue(be.contains("canTakeItemThroughFace("), "SurveyTableBlockEntity must filter hopper extraction");

        String cli = Files.readString(
                Path.of("src/main/java/com/xxsx/earth/geography/client/EarthGeographyClient.java"),
                StandardCharsets.UTF_8);
        assertTrue(cli.contains("GeoSurveyRecipeCatalog.all()"), "SurveyTableScreen must render catalog recipes");
        assertTrue(cli.contains("Component.literal(\"?\")"), "SurveyTableScreen must expose [?] toggle guide");
        assertTrue(cli.contains("tooltip.earth_geography.slot_sample"), "SurveyTableScreen must show empty-slot tooltips");
    }

    @Test
    void ciWorkflowFetchesUnifiedBetaJarsWithSha256Check() throws IOException {
        String wf = Files.readString(Path.of("../.github/workflows/build.yml"), StandardCharsets.UTF_8);
        assertTrue(wf.contains("v0.7.4-neoforge26.1.2"), "CI must pin Earth Core v0.7.4");
        assertTrue(wf.contains("earth-core-neoforge-26.1.2-beta.jar"), "CI must fetch unified Earth Core beta jar");
        assertTrue(wf.contains("v0.3.5-neoforge26.1.2"), "CI must pin Earth Lore v0.3.5");
        assertTrue(wf.contains("earth-lore-neoforge-26.1.2-beta.jar"), "CI must fetch unified Earth Lore beta jar");
        assertTrue(wf.contains("sha256sum -c"), "CI must verify dependency SHA-256");
        assertTrue(wf.contains("gradle check build"), "CI must run gradle check build");
        assertFalse(wf.contains("0.2.0"), "CI must not hardcode obsolete 0.2.0 filename");
        assertFalse(wf.contains("0.3.0"), "CI must not hardcode obsolete 0.3.0 filename");
    }
}
