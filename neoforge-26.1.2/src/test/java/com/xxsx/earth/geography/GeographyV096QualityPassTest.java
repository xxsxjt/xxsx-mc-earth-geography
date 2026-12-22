package com.xxsx.earth.geography;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

final class GeographyV096QualityPassTest {
    private static final Pattern MC_FORMAT = Pattern.compile("%(?:(\\d+)\\$)?([A-Za-z%]|$)");

    private static Path moduleRoot() {
        Path p = Path.of("").toAbsolutePath();
        return Files.exists(p.resolve("src/main/java")) ? p : p.resolve("neoforge-26.1.2");
    }

    @Test
    void signedDeltaFormattingProducesCleanPlusMinusAndZero() {
        assertEquals("+12", GeoSurveyFeedback.formatSignedDelta(12));
        assertEquals("-5", GeoSurveyFeedback.formatSignedDelta(-5));
        assertEquals("0", GeoSurveyFeedback.formatSignedDelta(0));
    }

    @Test
    void sonarCooldownPassesRemainingSecondsAndSurveyTableEnforcesDownExtraction() throws IOException {
        String blocks = Files.readString(
                moduleRoot().resolve("src/main/java/com/xxsx/earth/geography/GeoBlocks.java"),
                StandardCharsets.UTF_8);
        assertFalse(blocks.contains("translatable(\"msg.earth_geography.sonar_cooldown\")"),
                "sonar_cooldown must pass remaining seconds argument");
        assertTrue(blocks.contains("translatable(\"msg.earth_geography.sonar_cooldown\", remainSec)"),
                "sonar_cooldown must pass remainSec");

        String bes = Files.readString(
                moduleRoot().resolve("src/main/java/com/xxsx/earth/geography/GeoBlockEntities.java"),
                StandardCharsets.UTF_8);
        assertTrue(bes.contains("return direction == Direction.DOWN && index == 2;"),
                "SurveyTableBlockEntity must restrict hopper extraction to Direction.DOWN");

        String cli = Files.readString(
                moduleRoot().resolve("src/main/java/com/xxsx/earth/geography/client/EarthGeographyClient.java"),
                StandardCharsets.UTF_8);
        assertTrue(cli.contains(".bounds(leftPos + imageWidth - 22, topPos + 3, 16, 16)"),
                "SurveyTableScreen [?] button must be 16x16");
    }

    @Test
    void langFilesContainZeroInvalidPrintfSpecifiersAndMatchPlaceholders() throws IOException {
        JsonObject en = JsonParser.parseString(Files.readString(
                moduleRoot().resolve("src/main/resources/assets/earth_geography/lang/en_us.json"),
                StandardCharsets.UTF_8)).getAsJsonObject();
        JsonObject zh = JsonParser.parseString(Files.readString(
                moduleRoot().resolve("src/main/resources/assets/earth_geography/lang/zh_cn.json"),
                StandardCharsets.UTF_8)).getAsJsonObject();
        assertEquals(en.keySet(), zh.keySet());
        for (Map.Entry<String, JsonElement> e : en.entrySet()) {
            String k = e.getKey();
            String ve = e.getValue().getAsString();
            String vz = zh.get(k).getAsString();
            assertFalse(ve.contains("%+d") || ve.contains("%d"), "Invalid printf spec in en_us " + k);
            assertFalse(vz.contains("%+d") || vz.contains("%d"), "Invalid printf spec in zh_cn " + k);
            assertEquals(validateMcFormat(k, "en_us", ve), validateMcFormat(k, "zh_cn", vz),
                    "Placeholder count mismatch for " + k);
        }
    }

    private static int validateMcFormat(String key, String lang, String val) {
        Matcher m = MC_FORMAT.matcher(val);
        int idx = 0, max = 0;
        while (m.find()) {
            String pos = m.group(1);
            String spec = m.group(2);
            if ("%".equals(spec)) continue;
            assertEquals("s", spec, "Invalid MC specifier '" + m.group(0) + "' in " + lang + " " + key);
            if (pos != null) max = Math.max(max, Integer.parseInt(pos));
            else max = Math.max(max, ++idx);
        }
        return max;
    }
}
