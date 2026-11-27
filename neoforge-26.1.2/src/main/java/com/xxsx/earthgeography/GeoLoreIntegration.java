package com.xxsx.earthgeography;

import com.xxsx.earthlore.api.LoreApi;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/**
 * Earth Lore knowledge node identifiers and helpers for Earth: Geography.
 */
public final class GeoLoreIntegration {
    public static final Identifier DISCIPLINE_GEO = Identifier.fromNamespaceAndPath("earth_lore", "geo");

    public static final Identifier NODE_FIELD_ORIENTATION = EarthGeography.id("geo/field_orientation");
    public static final Identifier NODE_BAROMETRY = EarthGeography.id("geo/barometry_and_altitude");
    public static final Identifier NODE_CLIMATOLOGY = EarthGeography.id("geo/climatology_and_humidity");
    public static final Identifier NODE_SOIL_PEDOLOGY = EarthGeography.id("geo/soil_pedology");
    public static final Identifier NODE_GEOMAGNETIC = EarthGeography.id("geo/geomagnetic_prospecting");
    public static final Identifier NODE_ALTERATION_HALOS = EarthGeography.id("geo/alteration_halos");
    public static final Identifier NODE_ORE_MORPHOLOGY = EarthGeography.id("geo/ore_morphology");
    public static final Identifier NODE_SEISMIC_PROSPECTING = EarthGeography.id("geo/seismic_prospecting");
    public static final Identifier NODE_CORE_DRILLING = EarthGeography.id("geo/core_drilling");
    public static final Identifier NODE_REGIONAL_CARTOGRAPHY = EarthGeography.id("geo/regional_cartography");
    public static final Identifier NODE_METALLOGENIC_PROVINCES = EarthGeography.id("geo/metallogenic_provinces");
    public static final Identifier NODE_PHYSICAL_SYNTHESIS = EarthGeography.id("geo/physical_geography_synthesis");

    private GeoLoreIntegration() {
    }

    public static boolean knows(ServerPlayer player, Identifier node) {
        return player != null && LoreApi.knows(player, node);
    }

    public static void grantIfMissing(ServerPlayer player, Identifier node) {
        if (player != null && !LoreApi.knows(player, node)) {
            LoreApi.grant(player, node);
        }
    }
}
