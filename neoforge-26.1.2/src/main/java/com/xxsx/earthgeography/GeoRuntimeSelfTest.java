package com.xxsx.earthgeography;

import com.xxsx.earthgeography.api.EarthGeographyApi;
import com.xxsx.earthlore.api.LoreApi;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/**
 * Live in-world runtime verification suite executed inside a real NeoForge 26.1.2 dedicated server
 * when launched with -Dearth_geography.selftest=true. Inactive during normal gameplay.
 */
public final class GeoRuntimeSelfTest {
    private GeoRuntimeSelfTest() {
    }

    public static void registerIfEnabled() {
        if (!Boolean.getBoolean("earth_geography.selftest")) {
            return;
        }
        NeoForge.EVENT_BUS.addListener(ServerStartedEvent.class, GeoRuntimeSelfTest::onServerStarted);
    }

    private static void onServerStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        ServerLevel overworld = server.overworld();
        int passed = 0;
        int total = 9;
        try {
            // Test 1: Live Overworld EarthGeographyApi.sampleEnvironment
            int surfaceY = overworld.getHeight(Heightmap.Types.WORLD_SURFACE, 8, 8);
            BlockPos site = new BlockPos(8, Math.max(64, surfaceY), 8);
            EarthGeographyApi.EnvironmentSnapshot env = EarthGeographyApi.sampleEnvironment(overworld, site);
            check(env.pressureKpa() >= 35.0D && env.pressureKpa() <= 118.0D, "Invalid pressure: " + env.pressureKpa());
            check(env.airDensityKgM3() > 0.3D && env.airDensityKgM3() < 2.0D, "Invalid air density: " + env.airDensityKgM3());
            check(env.humidityPercent() >= 8 && env.humidityPercent() <= 100, "Invalid humidity: " + env.humidityPercent());
            check(env.soilFertility() >= 0.10D && env.soilFertility() <= 1.00D, "Invalid soil fertility");
            EarthGeography.LOGGER.info("[earth_geography/SELFTEST] 1/9 PASS sampleEnvironment @ {} -> {}C, {}%, {} kPa, {} kg/m3, {}, {}",
                    site, env.temperatureC(), env.humidityPercent(), env.pressureKpa(), env.airDensityKgM3(),
                    env.climateZone().slug(), env.soilClass().slug());
            passed++;

            // Test 2: Live 32-block vertical strata drill + Earth Core GeologyQueryApi bridge
            BlockPos ground = site.below();
            EarthGeographyApi.StrataProfile strata = EarthGeographyApi.sampleStrata(overworld, ground, 32);
            check(strata.drilledDepth() >= 16, "Unexpected shallow drill depth: " + strata.drilledDepth());
            check(strata.dominantRockId() != null && !strata.dominantRockId().isEmpty(), "Missing dominantRockId");
            EarthGeography.LOGGER.info("[earth_geography/SELFTEST] 2/9 PASS sampleStrata depth={} lithology={} rock={} lode={}",
                    strata.drilledDepth(), strata.lithology().slug(), strata.dominantRockId(),
                    strata.detectedLodeId().isEmpty() ? "none" : strata.detectedLodeId());
            passed++;

            // Test 3: Live 3D Composite Ore Deposit placement for ALL 5 morphologies + Earth Core GeologyQueryApi interop
            int totalPlacedVoxels = 0;
            int idx = 0;
            for (EarthGeographyApi.LodeMorphology morph : EarthGeographyApi.LodeMorphology.values()) {
                var plan = com.xxsx.earthgeography.worldgen.CompositeLodePlanner.planByMorphology(
                        morph, EarthGeographyApi.LithologyProvince.VOLCANIC, 4242L + idx * 97L);
                BlockPos center = new BlockPos(96 + idx * 40, 12, 96);
                int placed = com.xxsx.earthgeography.worldgen.CompositeLodeFeature.placePlan(overworld, center, plan, true);
                check(placed >= 25, "Expected >=25 blocks placed for morphology " + morph + ", got " + placed);
                totalPlacedVoxels += placed;
                idx++;
            }
            // Verify Earth Core recognizes the zoned magnetite lens at (96, 12, 96) with real finite reserves!
            BlockPos lensCenter = new BlockPos(96, 12, 96);
            var lensDeposits = com.xxsx.earthonminecraft.api.v1.EarthOnMinecraftApi.geology().queryDeposits(overworld, lensCenter.above(14), 32);
            check(!lensDeposits.isEmpty(), "Earth Core GeologyQueryApi failed to detect placed 3D composite lens!");
            EarthGeography.LOGGER.info("[earth_geography/SELFTEST] 3/9 PASS CompositeLodeFeature placed all 5 morphologies ({} voxels) & Earth Core detected {} (reserve={})",
                    totalPlacedVoxels, lensDeposits.get(0).lodeId(), lensDeposits.get(0).estimatedReserve());
            passed++;

            // Test 4: Live Shallow Seismic Survey over placed composite lens
            EarthGeographyApi.SeismicSurveyReport seismic = EarthGeographyApi.runSeismicSurvey(overworld, lensCenter.above(14), 48);
            check(seismic.detected(), "Seismic survey should detect composite ore lens");
            check(seismic.anomalyStrengthPct() >= 42, "Unexpected low seismic anomaly: " + seismic.anomalyStrengthPct());
            check(seismic.companionForecast() != null && !seismic.companionForecast().isEmpty(), "Missing companion forecast");
            EarthGeography.LOGGER.info("[earth_geography/SELFTEST] 4/9 PASS runSeismicSurvey -> lode={} morph={} anomaly={}% reserve={}",
                    seismic.primaryLodeId(), seismic.morphology().slug(), seismic.anomalyStrengthPct(), seismic.estimatedReserve());
            passed++;

            // Test 5: Live SurveyTableBlockEntity drafting (core_sample, soil_sample, AND seismic_profile_strip -> mineral_prospect_map)
            BlockPos tablePos = site.above(2);
            overworld.setBlockAndUpdate(tablePos, EarthGeography.SURVEY_TABLE.get().defaultBlockState());
            BlockEntity tableBe = overworld.getBlockEntity(tablePos);
            check(tableBe instanceof GeoBlockEntities.SurveyTableBlockEntity, "SurveyTableBlockEntity missing");
            GeoBlockEntities.SurveyTableBlockEntity table = (GeoBlockEntities.SurveyTableBlockEntity) tableBe;

            ItemStack coreSample = new ItemStack(EarthGeography.CORE_SAMPLE.get());
            coreSample.set(EarthGeography.CORE_SAMPLE_DATA.get(), new GeoComponents.CoreSampleData(
                    true, ground.getX(), ground.getY(), ground.getZ(), strata.drilledDepth(),
                    strata.lithology().slug(), strata.dominantRockId(), "magnetite_ore", 120, 68));
            table.setItem(0, coreSample);
            table.setItem(1, new ItemStack(EarthGeography.FIELD_BAROGRAPH_PAPER.get(), 2));
            ItemStack report = table.getItem(2);
            check(report.is(EarthGeography.GEOLOGICAL_REPORT.get()), "Expected geological_report output, got: " + report);
            check(report.getOrDefault(EarthGeography.REPORT_DATA.get(), GeoComponents.SurveyReportData.EMPTY).filled(), "Report data must be filled");
            check(table.getItem(1).getCount() == 1, "Expected 1 barograph paper consumed");

            table.setItem(2, ItemStack.EMPTY);
            ItemStack soilSample = new ItemStack(EarthGeography.SOIL_SAMPLE.get());
            soilSample.set(EarthGeography.SOIL_SAMPLE_DATA.get(), new GeoComponents.SoilSampleData(
                    true, ground.getX(), ground.getY(), ground.getZ(),
                    env.climateZone().slug(), env.soilClass().slug(), 84, env.humidityPercent(), env.groundwaterDepthMeters()));
            table.setItem(0, soilSample);
            table.setItem(1, new ItemStack(Items.PAPER, 1));
            ItemStack atlas = table.getItem(2);
            check(atlas.is(EarthGeography.CLIMATE_ATLAS_SCROLL.get()), "Expected climate_atlas_scroll output, got: " + atlas);
            check(atlas.getOrDefault(EarthGeography.REPORT_DATA.get(), GeoComponents.SurveyReportData.EMPTY).filled(), "Atlas data must be filled");

            table.setItem(2, ItemStack.EMPTY);
            ItemStack seismicStrip = new ItemStack(EarthGeography.SEISMIC_PROFILE_STRIP.get());
            seismicStrip.set(EarthGeography.SEISMIC_PROFILE_DATA.get(), new GeoComponents.SeismicProfileData(
                    true, lensCenter.getX(), lensCenter.getY() + 14, lensCenter.getZ(),
                    seismic.targetPos().getX(), seismic.targetPos().getY(), seismic.targetPos().getZ(),
                    seismic.morphology().slug(), seismic.primaryLodeId(), seismic.companionForecast(),
                    seismic.estimatedReserve(), seismic.anomalyStrengthPct()));
            table.setItem(0, seismicStrip);
            table.setItem(1, new ItemStack(Items.PAPER, 1));
            ItemStack prospectMap = table.getItem(2);
            check(prospectMap.is(EarthGeography.MINERAL_PROSPECT_MAP.get()), "Expected mineral_prospect_map output, got: " + prospectMap);
            check(prospectMap.getOrDefault(EarthGeography.SEISMIC_PROFILE_DATA.get(), GeoComponents.SeismicProfileData.EMPTY).recorded(), "Prospect map data must be recorded");
            EarthGeography.LOGGER.info("[earth_geography/SELFTEST] 5/9 PASS SurveyTable drafting (geological_report + climate_atlas_scroll + mineral_prospect_map)");
            passed++;

            // Test 6: Live WeatherStationBlockEntity sampling
            BlockPos stationPos = tablePos.east(2);
            overworld.setBlockAndUpdate(stationPos, EarthGeography.WEATHER_STATION.get().defaultBlockState());
            BlockEntity stationBe = overworld.getBlockEntity(stationPos);
            check(stationBe instanceof GeoBlockEntities.WeatherStationBlockEntity, "WeatherStationBlockEntity missing");
            GeoBlockEntities.WeatherStationBlockEntity station = (GeoBlockEntities.WeatherStationBlockEntity) stationBe;
            station.refresh(overworld, stationPos);
            check(station.pressureKpa() > 35.0D && station.airDensityKgM3() > 0.3D, "Weather station refresh failed");
            EarthGeography.LOGGER.info("[earth_geography/SELFTEST] 6/9 PASS WeatherStation live refresh ({}C, {} kPa)",
                    station.temperatureC(), station.pressureKpa());
            passed++;

            // Test 7: Live SurveyBeacon & CoreSampleRack BlockEntities
            BlockPos beaconPos = tablePos.west(2);
            BlockPos rackPos = tablePos.south(2);
            overworld.setBlockAndUpdate(beaconPos, EarthGeography.SURVEY_BEACON.get().defaultBlockState());
            overworld.setBlockAndUpdate(rackPos, EarthGeography.CORE_SAMPLE_RACK.get().defaultBlockState());
            check(overworld.getBlockEntity(beaconPos) instanceof GeoBlockEntities.SurveyBeaconBlockEntity, "SurveyBeaconBlockEntity missing");
            check(overworld.getBlockEntity(rackPos) instanceof GeoBlockEntities.CoreSampleRackBlockEntity, "CoreSampleRackBlockEntity missing");
            EarthGeography.LOGGER.info("[earth_geography/SELFTEST] 7/9 PASS SurveyBeacon & CoreSampleRack BlockEntity instantiation");
            passed++;

            // Test 8: Live OutcropMarkerCairn scanning over placed composite lens
            BlockPos cairnPos = lensCenter.above(15);
            overworld.setBlockAndUpdate(cairnPos, EarthGeography.OUTCROP_MARKER_CAIRN.get().defaultBlockState());
            BlockEntity cairnBe = overworld.getBlockEntity(cairnPos);
            check(cairnBe instanceof GeoBlockEntities.OutcropMarkerCairnBlockEntity, "OutcropMarkerCairnBlockEntity missing");
            GeoBlockEntities.OutcropMarkerCairnBlockEntity cairn = (GeoBlockEntities.OutcropMarkerCairnBlockEntity) cairnBe;
            cairn.rescan(overworld, cairnPos);
            check(!cairn.depositId().isEmpty(), "OutcropMarkerCairn failed to record nearby composite ore deposit");
            EarthGeography.LOGGER.info("[earth_geography/SELFTEST] 8/9 PASS OutcropMarkerCairn live scan -> deposit={} morph={}",
                    cairn.depositId(), cairn.morphologySlug());
            passed++;

            // Test 9: Registries, Worldgen Feature, Recipes & Earth Lore runtime node bindings
            long geoItems = BuiltInRegistries.ITEM.keySet().stream().filter(id -> EarthGeography.MODID.equals(id.getNamespace())).count();
            long geoBlocks = BuiltInRegistries.BLOCK.keySet().stream().filter(id -> EarthGeography.MODID.equals(id.getNamespace())).count();
            long geoFeatures = BuiltInRegistries.FEATURE.keySet().stream().filter(id -> EarthGeography.MODID.equals(id.getNamespace())).count();
            long geoRecipes = server.getRecipeManager().getRecipes().stream()
                    .filter(r -> EarthGeography.MODID.equals(r.id().identifier().getNamespace())).count();
            check(geoItems == 20, "Expected 20 registered items (15 items + 5 blockitems), got " + geoItems);
            check(geoBlocks == 5, "Expected 5 registered blocks, got " + geoBlocks);
            check(geoFeatures == 1, "Expected 1 registered worldgen Feature (composite_lode), got " + geoFeatures);
            check(geoRecipes == 14, "Expected 14 loaded crafting recipes, got " + geoRecipes);
            check(!LoreApi.nodesFor(EarthGeography.SURVEY_TABLE.get()).isEmpty(), "earth_lore binding missing for survey_table");
            check(!LoreApi.nodesFor(EarthGeography.SEISMIC_THUMPER.get()).isEmpty(), "earth_lore binding missing for seismic_thumper");
            check(!LoreApi.nodesFor(EarthGeography.OUTCROP_MARKER_CAIRN.get()).isEmpty(), "earth_lore binding missing for outcrop_marker_cairn");
            EarthGeography.LOGGER.info("[earth_geography/SELFTEST] 9/9 PASS Registries (items={}, blocks={}, features={}, recipes={}) & earth_lore live bindings",
                    geoItems, geoBlocks, geoFeatures, geoRecipes);
            passed++;

            EarthGeography.LOGGER.info("[earth_geography/SELFTEST] ALL {}/{} IN-WORLD RUNTIME TESTS PASSED!", passed, total);
        } catch (Throwable t) {
            EarthGeography.LOGGER.error("[earth_geography/SELFTEST] FAILED after {}/{} tests", passed, total, t);
        } finally {
            server.halt(false);
        }
    }

    private static void check(boolean cond, String msg) {
        if (!cond) {
            throw new IllegalStateException("SelfTest assertion failed: " + msg);
        }
    }
}
