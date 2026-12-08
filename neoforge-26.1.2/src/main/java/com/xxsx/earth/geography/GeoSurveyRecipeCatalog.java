package com.xxsx.earth.geography;

import java.util.List;

/**
 * Pure-Java recipe catalog mirroring the real Survey Table drafting and field sampling
 * loops implemented in {@link GeoBlockEntities} and {@link GeoItems}.
 */
public final class GeoSurveyRecipeCatalog {
    public record SurveyRecipe(
            String id,
            String inputA,
            String inputB,
            String stationId,
            String outputId,
            String note
    ) {
    }

    private static final List<SurveyRecipe> RECIPES = List.of(
            new SurveyRecipe("draft_geological_report",
                    "earth_geography:core_sample", "minecraft:paper",
                    "earth_geography:survey_table", "earth_geography:geological_report",
                    "Survey Table Drafting"),
            new SurveyRecipe("draft_climate_atlas",
                    "earth_geography:soil_sample", "earth_geography:field_barograph_paper",
                    "earth_geography:survey_table", "earth_geography:climate_atlas_scroll",
                    "Survey Table Drafting"),
            new SurveyRecipe("draft_mineral_prospect_map",
                    "earth_geography:seismic_profile_strip", "minecraft:paper",
                    "earth_geography:survey_table", "earth_geography:mineral_prospect_map",
                    "Survey Table Drafting"),
            new SurveyRecipe("field_core_sample",
                    "earth_geography:core_drill", "minecraft:stone",
                    "earth_geography:core_sample_rack", "earth_geography:core_sample",
                    "Field Core Drilling"),
            new SurveyRecipe("field_soil_sample",
                    "earth_geography:soil_auger", "minecraft:dirt",
                    "earth_geography:core_sample_rack", "earth_geography:soil_sample",
                    "Field Soil Sampling"),
            new SurveyRecipe("field_seismic_strip",
                    "earth_geography:seismic_thumper", "minecraft:paper",
                    "earth_geography:survey_beacon", "earth_geography:seismic_profile_strip",
                    "Seismic Reflection Survey")
    );

    private GeoSurveyRecipeCatalog() {
    }

    public static List<SurveyRecipe> all() {
        return RECIPES;
    }
}
