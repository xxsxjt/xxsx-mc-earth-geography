package com.xxsx.earth.geography;

import com.xxsx.earth.geography.api.EarthGeographyApi;
import com.xxsx.earth.geography.api.EarthGeographyApi.LithologyProvince;
import com.xxsx.earth.geography.api.EarthGeographyApi.LodeMorphology;
import com.xxsx.earth.geography.worldgen.CompositeLodePlanner;
import com.xxsx.earth.geography.worldgen.CompositeLodePlanner.ZoneRole;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CompositeLodePlannerTest {

    @Test
    void allFiveMorphologiesProduceUnifiedCoreCompanionAndHaloZones() {
        for (LodeMorphology morph : LodeMorphology.values()) {
            CompositeLodePlanner.LodePlan plan = CompositeLodePlanner.planByMorphology(morph, LithologyProvince.VOLCANIC, 20260719L);
            assertEquals(morph, plan.morphology());
            assertTrue(plan.voxels().size() >= 60, "Composite deposit too small for " + morph + ": " + plan.voxels().size());
            assertTrue(plan.countRole(ZoneRole.CORE) > 0, "Missing CORE zone for " + morph);
            assertTrue(plan.countRole(ZoneRole.HALO) > 0, "Missing HALO zone for " + morph);
            assertTrue(plan.countRole(ZoneRole.COMPANION) > 0, "Missing COMPANION zone for " + morph);
        }
    }

    @Test
    void zonedMagnetiteLensHasRichMidPoorAndTuffHaloConcentricZones() {
        CompositeLodePlanner.LodePlan plan = CompositeLodePlanner.planByMorphology(LodeMorphology.LENS, LithologyProvince.VOLCANIC, 777L);
        Set<String> blocks = plan.voxels().stream()
                .map(CompositeLodePlanner.VoxelPlacement::earthCoreBlockPath)
                .collect(Collectors.toSet());
        assertTrue(blocks.contains("rich_magnetite_ore"), "Lens core must contain rich_magnetite_ore");
        assertTrue(blocks.contains("magnetite_ore"), "Lens mid zone must contain magnetite_ore");
        assertTrue(blocks.contains("poor_magnetite_ore"), "Lens outer shell must contain poor_magnetite_ore");
        assertTrue(blocks.contains("magnetite_tuff_halo"), "Lens perimeter must contain magnetite_tuff_halo");
    }

    @Test
    void metallogenicProvincePlannerMatchesGeologicalAffinity() {
        CompositeLodePlanner.LodePlan sed = CompositeLodePlanner.planForProvince(LithologyProvince.SEDIMENTARY, 12345L);
        assertEquals(LodeMorphology.STRATIFORM, sed.morphology());

        CompositeLodePlanner.LodePlan alluv = CompositeLodePlanner.planForProvince(LithologyProvince.ALLUVIAL, 12345L);
        assertEquals(LodeMorphology.PLACER, alluv.morphology());

        assertEquals(LodeMorphology.PIPE, EarthGeographyApi.inferMorphology("diamondiferous_kimberlite_pipe"));
        assertEquals(LodeMorphology.VEIN, EarthGeographyApi.inferMorphology("chalcopyrite_vein"));
        assertEquals(LodeMorphology.STRATIFORM, EarthGeographyApi.inferMorphology("bituminous_coal_seam"));
        assertEquals(LodeMorphology.PLACER, EarthGeographyApi.inferMorphology("cassiterite_placer_deposit"));
        assertEquals(LodeMorphology.LENS, EarthGeographyApi.inferMorphology("rich_magnetite_lens"));
    }
}
