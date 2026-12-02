package com.xxsx.earth.geography;

import com.xxsx.earth.core.api.v1.EarthCoreApi;
import com.xxsx.earth.core.energy.ContextualEnergyInteraction;
import com.xxsx.earth.core.energy.EnergyConservationPolicy;
import com.xxsx.earth.core.energy.EnergyDomain;
import com.xxsx.earth.core.energy.EnergyRegistry;
import com.xxsx.earth.core.energy.EnergyTypeSpec;

import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Registers natural geological energy fields with {@code earth_core}'s open heterogeneous Energy SPI.
 * Geothermal heat can only be captured as thermal heat inside an explicit geothermal heat exchanger.
 */
public final class GeoEnergyBridge {

    public static final String GEOTHERMAL_GRADIENT_ID = "earth_geography:geothermal_gradient";
    public static final String GEOTHERMAL_EXCHANGER_INTERACTION_ID = "earth_geography:geothermal_exchanger_capture";
    private static final AtomicBoolean REGISTERED = new AtomicBoolean(false);

    private GeoEnergyBridge() {}

    public static void register() {
        if (!REGISTERED.compareAndSet(false, true)) {
            return;
        }
        EarthCoreApi.energies().registerType(new EnergyTypeSpec(
                GEOTHERMAL_GRADIENT_ID,
                EnergyDomain.THERMAL,
                "J(geo)",
                EnergyConservationPolicy.AMBIENT_FIELD,
                0xE65100,
                "energy.earth_geography.geothermal_gradient",
                Set.of("physical", "geothermal", "subsurface")
        ));
        EarthCoreApi.energyInteractions().register(new ContextualEnergyInteraction(
                GEOTHERMAL_EXCHANGER_INTERACTION_ID,
                GEOTHERMAL_GRADIENT_ID,
                EnergyRegistry.THERMAL_HEAT_ID,
                "geothermal_exchanger",
                "energy_interaction.earth_geography.geothermal_exchanger",
                (consumed, ctx) -> {
                    double tempBoost = Math.max(0.5D, Math.min(2.0D, (ctx.ambientTemperatureK() - 273.0D) / 200.0D));
                    return Math.max(0L, Math.round(consumed * ctx.couplingEfficiency() * tempBoost));
                }
        ));
    }
}
