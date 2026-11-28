package com.xxsx.earth.geography;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.xxsx.earth.lore.core.Gate;
import com.xxsx.earth.lore.core.GraphValidator;
import com.xxsx.earth.lore.core.NodeDef;
import com.xxsx.earth.lore.core.Prereq;
import com.xxsx.earth.lore.core.Reachability;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EarthGeographyLoreAndAssetsTest {
    private static final Set<String> DISCIPLINES = Set.of(
            "earth_lore:geo", "earth_lore:che", "earth_lore:mat",
            "earth_lore:eng", "earth_lore:agr", "earth_lore:med",
            "earth_lore:bio", "earth_lore:phy", "earth_lore:cmp"
    );

    private static final GraphValidator.DependencyRule DEPS = (owner, other) ->
            owner.equals(other) || "earth_lore".equals(other)
                    || ("earth_geography".equals(owner) && "earth_core".equals(other));

    @Test
    void allTwelveGeographyLoreNodesValidateAndAreReachable() throws IOException {
        Path root = Path.of("src/main/resources/data/earth_geography/earth_lore/knowledge_node");
        List<NodeDef> geoNodes = loadNodes(root, "earth_geography");
        assertEquals(12, geoNodes.size(), "Expected 12 earth_geography lore nodes");

        // Include anchor root node from earth_core so GraphValidator verifies full reachability
        List<NodeDef> combined = new ArrayList<>();
        combined.add(new NodeDef(
                "earth_core:geo/geology_basics",
                "earth_lore:geo", 0, Gate.ROOT, List.of(), List.of("item:earth_core:geology_hammer"), false));
        combined.addAll(geoNodes);

        GraphValidator.Result validated = GraphValidator.validate(combined, DISCIPLINES, DEPS);
        assertTrue(validated.rejected().isEmpty(), () -> "Rejected nodes: " + validated.rejected());
        assertEquals(combined.size(), validated.accepted().size());

        Reachability.Report reach = Reachability.compute(validated.accepted());
        assertTrue(reach.unreachable().isEmpty(), () -> "Unreachable nodes: " + reach.unreachable());
        assertEquals(combined.size(), reach.learnable().size());
    }

    @Test
    void allItemsBlocksWorldgenTexturesLangAndLootTablesExist() throws IOException {
        Path assets = Path.of("src/main/resources/assets/earth_geography");
        Path data = Path.of("src/main/resources/data/earth_geography");

        JsonObject zh = JsonParser.parseString(Files.readString(assets.resolve("lang/zh_cn.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        JsonObject en = JsonParser.parseString(Files.readString(assets.resolve("lang/en_us.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        assertEquals(zh.keySet(), en.keySet(), "zh_cn.json and en_us.json must have identical keys");

        List<String> items = List.of(
                "barometer_altimeter", "hygrometer_thermometer", "surveyor_sextant", "geological_compass",
                "core_drill", "soil_auger", "core_sample", "soil_sample",
                "geological_report", "climate_atlas_scroll", "field_barograph_paper", "mineral_specimen_case",
                "seismic_thumper", "seismic_profile_strip", "mineral_prospect_map", "geology_hammer", "deposit_scanner", "field_handbook"
        );
        for (String item : items) {
            assertTrue(Files.exists(assets.resolve("items/" + item + ".json")), "Missing item def: " + item);
            assertTrue(Files.exists(assets.resolve("models/item/" + item + ".json")), "Missing item model: " + item);
            assertTrue(Files.exists(assets.resolve("textures/item/" + item + ".png")), "Missing item texture: " + item);
            assertTrue(zh.has("item.earth_geography." + item), "Missing zh_cn for item: " + item);
        }

        List<String> blocks = List.of("survey_table", "weather_station", "survey_beacon", "core_sample_rack", "outcrop_marker_cairn");
        for (String block : blocks) {
            assertTrue(Files.exists(assets.resolve("blockstates/" + block + ".json")), "Missing blockstate: " + block);
            assertTrue(Files.exists(assets.resolve("models/block/" + block + ".json")), "Missing block model: " + block);
            assertTrue(Files.exists(assets.resolve("items/" + block + ".json")), "Missing block item def: " + block);
            assertTrue(Files.exists(data.resolve("loot_table/blocks/" + block + ".json")), "Missing loot table: " + block);
            assertTrue(Files.exists(data.resolve("recipe/" + block + ".json")), "Missing recipe: " + block);
            assertTrue(zh.has("block.earth_geography." + block), "Missing zh_cn for block: " + block);
        }

        // Verify composite 3D worldgen data files
        assertTrue(Files.exists(data.resolve("worldgen/configured_feature/composite_lode.json")));
        assertTrue(Files.exists(data.resolve("worldgen/placed_feature/composite_lode.json")));
        assertTrue(Files.exists(data.resolve("neoforge/biome_modifier/add_composite_lodes.json")));
        assertTrue(Files.exists(data.resolve("neoforge/biome_modifier/remove_vanilla_scattered_ores.json")));
        assertTrue(Files.exists(data.resolve("recipe/geology_hammer.json")));
        assertTrue(Files.exists(data.resolve("recipe/deposit_scanner.json")));
        assertTrue(Files.exists(data.resolve("recipe/field_handbook.json")));

        // Verify Earth Series AGPL-3.0-only license consistency
        String modsToml = Files.readString(Path.of("src/main/resources/META-INF/neoforge.mods.toml"), StandardCharsets.UTF_8);
        assertTrue(modsToml.contains("license=\"AGPL-3.0-only\""), "neoforge.mods.toml must declare AGPL-3.0-only");
        String rootLicense = Files.readString(Path.of("../LICENSE"), StandardCharsets.UTF_8);
        assertTrue(rootLicense.contains("GNU AFFERO GENERAL PUBLIC LICENSE"), "Root LICENSE must be GNU AGPL v3.0");
    }

    private static List<NodeDef> loadNodes(Path root, String ownerNamespace) throws IOException {
        List<NodeDef> list = new ArrayList<>();
        try (Stream<Path> paths = Files.walk(root)) {
            for (Path file : paths.filter(p -> p.toString().endsWith(".json")).sorted().toList()) {
                String rel = root.relativize(file).toString().replace('\\', '/').replaceAll("\\.json$", "");
                String id = ownerNamespace + ":" + rel;
                JsonObject obj = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
                String discipline = obj.get("discipline").getAsString();
                int tier = obj.get("tier").getAsInt();
                Gate gate = Gate.parse(obj.get("gate").getAsString()).orElseThrow();
                List<Prereq> requires = new ArrayList<>();
                for (JsonElement reqEl : obj.getAsJsonArray("requires")) {
                    JsonObject reqObj = reqEl.getAsJsonObject();
                    if (reqObj.has("all")) {
                        requires.add(new Prereq.All(reqObj.get("all").getAsString()));
                    } else if (reqObj.has("any")) {
                        List<String> members = new ArrayList<>();
                        JsonArray arr = reqObj.getAsJsonArray("any");
                        arr.forEach(m -> members.add(m.getAsString()));
                        requires.add(new Prereq.Any(members));
                    }
                }
                List<String> unlockKeys = new ArrayList<>();
                for (JsonElement uEl : obj.getAsJsonArray("unlocks")) {
                    JsonObject uObj = uEl.getAsJsonObject();
                    Map.Entry<String, JsonElement> entry = uObj.entrySet().iterator().next();
                    String kind = entry.getKey();
                    String val = entry.getValue().getAsString();
                    unlockKeys.add("capstone".equals(kind) ? ("capstone:" + val + "@" + ownerNamespace) : (kind + ":" + val));
                }
                list.add(new NodeDef(id, discipline, tier, gate, requires, unlockKeys, false));
            }
        }
        return list;
    }
}
