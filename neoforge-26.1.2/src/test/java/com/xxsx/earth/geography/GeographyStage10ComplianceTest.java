package com.xxsx.earth.geography;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class GeographyStage10ComplianceTest {

    @Test
    void versionSyncedTo043() throws IOException {
        String gradle = Files.readString(Path.of("build.gradle"), StandardCharsets.UTF_8);
        String toml = Files.readString(Path.of("src/main/resources/META-INF/neoforge.mods.toml"), StandardCharsets.UTF_8);
        assertTrue(gradle.contains("version = '0.5.2'"));
        assertTrue(toml.contains("version=\"0.5.2\""));
    }

    @Test
    void section71SurveyTableGuiPngAndIpn() throws IOException {
        Path png = Path.of("src/main/resources/assets/earth_geography/textures/gui/survey_table_gui.png");
        assertTrue(Files.isRegularFile(png));
        byte[] b = Files.readAllBytes(png);
        assertEquals(256, ByteBuffer.wrap(b, 16, 4).getInt());
        assertEquals(256, ByteBuffer.wrap(b, 20, 4).getInt());

        String cli = Files.readString(
                Path.of("src/main/java/com/xxsx/earth/geography/client/EarthGeographyClient.java"),
                StandardCharsets.UTF_8);
        assertTrue(cli.contains("@IPNPlayerSideOnly"));
        assertTrue(cli.contains("RenderPipelines.GUI_TEXTURED"));
        assertTrue(cli.contains("textures/gui/survey_table_gui.png"));
        assertFalse(cli.contains("NoopRenderer"));
    }

    @Test
    void section73ZeroBadMatAndZeroLangDuplicates() throws IOException {
        List<String> forbidden = List.of(
                "minecraft:redstone", "minecraft:diamond", "minecraft:netherite",
                "minecraft:blaze_rod", "minecraft:blaze_powder", "minecraft:nether_star", "minecraft:ender_pearl"
        );
        try (Stream<Path> s = Files.list(Path.of("src/main/resources/data/earth_geography/recipe"))) {
            for (Path p : s.filter(f -> f.toString().endsWith(".json")).toList()) {
                String txt = Files.readString(p, StandardCharsets.UTF_8);
                for (String bad : forbidden) {
                    assertFalse(txt.contains(bad), "Forbidden shortcut " + bad + " in " + p.getFileName());
                }
            }
        }
        for (String lang : List.of("en_us", "zh_cn")) {
            JsonObject obj = JsonParser.parseString(
                    Files.readString(Path.of("src/main/resources/assets/earth_geography/lang/" + lang + ".json"),
                            StandardCharsets.UTF_8)).getAsJsonObject();
            for (String k : obj.keySet()) {
                if (k.startsWith("item.earth_geography.")) {
                    assertFalse(obj.has("block." + k.substring("item.".length())), "[LANG-DUP-NAME] " + k);
                }
            }
            assertTrue(obj.has("jei.earth_geography.category.survey"));
            assertTrue(obj.has("jei.earth_geography.info.survey_table"));
        }
    }

    @Test
    void section75All23ItemsObtainableAndLinked() throws IOException {
        Set<String> obtainable = new HashSet<>();
        try (Stream<Path> s = Files.list(Path.of("src/main/resources/data/earth_geography/recipe"))) {
            for (Path p : s.filter(f -> f.toString().endsWith(".json")).toList()) {
                JsonObject obj = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
                JsonObject inner = obj.has("recipe") && obj.get("recipe").isJsonObject()
                        ? obj.getAsJsonObject("recipe") : obj;
                if (inner.has("result") && inner.get("result").isJsonObject()) {
                    JsonElement idEl = inner.getAsJsonObject("result").get("id");
                    if (idEl != null) obtainable.add(idEl.getAsString());
                }
            }
        }
        for (GeoSurveyRecipeCatalog.SurveyRecipe r : GeoSurveyRecipeCatalog.all()) {
            obtainable.add(r.outputId());
        }
        List<String> packaged;
        try (Stream<Path> s = Files.list(Path.of("src/main/resources/assets/earth_geography/items"))) {
            packaged = s.filter(f -> f.toString().endsWith(".json"))
                    .map(p -> p.getFileName().toString().replace(".json", ""))
                    .sorted().toList();
        }
        assertEquals(23, packaged.size());
        for (String iid : packaged) {
            assertTrue(obtainable.contains("earth_geography:" + iid), "Unobtainable item: " + iid);
        }
    }
}
