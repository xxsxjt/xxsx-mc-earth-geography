package com.xxsx.earth.geography;

import com.xxsx.earth.core.api.v1.EarthCoreApi;
import com.xxsx.earth.core.energy.EnergyInteractionContext;
import com.xxsx.earth.core.energy.EnergyRegistry;
import com.xxsx.earth.core.energy.EnergyTransferResult;
import com.xxsx.earth.core.energy.SimpleEnergyStorage;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class GeoEnergyBridgeTest {

    @Test
    void registersGeothermalGradientAndCapturesHeatOnlyViaExchanger() {
        GeoEnergyBridge.register();
        assertTrue(EarthCoreApi.energies().findType(GeoEnergyBridge.GEOTHERMAL_GRADIENT_ID).isPresent());

        SimpleEnergyStorage borehole = new SimpleEnergyStorage(GeoEnergyBridge.GEOTHERMAL_GRADIENT_ID, 1000, 1000, 1000, 400);
        SimpleEnergyStorage thermalLoop = new SimpleEnergyStorage(EnergyRegistry.THERMAL_HEAT_ID, 1000, 1000, 1000, 0);
        SimpleEnergyStorage electricGrid = new SimpleEnergyStorage(EnergyRegistry.ELECTRICAL_CHARGE_ID, 1000, 1000, 1000, 0);

        // No direct geothermal -> electricity shortcut
        EnergyTransferResult invalidElec = EarthCoreApi.energyTransfer().interactContextually(
                borehole, electricGrid, 100, EnergyInteractionContext.simple("geothermal_exchanger", 0.8D), false);
        assertFalse(invalidElec.allowed());

        // Valid geothermal exchanger -> thermal loop
        EnergyInteractionContext deepExchanger = new EnergyInteractionContext(
                "geothermal_exchanger", 473.0D, 0.75D, Set.of("deep_strata"), Map.of());
        EnergyTransferResult captured = EarthCoreApi.energyTransfer().interactContextually(
                borehole, thermalLoop, 100, deepExchanger, false);
        assertTrue(captured.allowed());
        assertEquals(100, captured.sourceExtracted());
        assertEquals(75, captured.targetInserted());
    }
}
