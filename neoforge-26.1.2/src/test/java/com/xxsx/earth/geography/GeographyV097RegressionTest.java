package com.xxsx.earth.geography;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * v0.9.7 regression tests verifying that all 9 consume/damage cooldown sites in {@link GeoItems}
 * cache the pre-mutation item before {@code shrink(1)} or {@code hurtAndBreak(...)} so consuming
 * the last item or breaking a tool on its final durability point never attaches cooldown to AIR.
 */
class GeographyV097RegressionTest {

    private static Path moduleRoot() {
        Path p = Path.of("").toAbsolutePath();
        return Files.exists(p.resolve("src/main/java")) ? p : p.resolve("neoforge-26.1.2");
    }

    private static final class FakeStack {
        String itemId;
        int count;
        int durability;

        FakeStack(String itemId, int count, int durability) {
            this.itemId = itemId;
            this.count = count;
            this.durability = durability;
        }

        FakeStack copyWithCountOne() {
            if (isEmpty()) {
                return new FakeStack("minecraft:air", 0, 0);
            }
            return new FakeStack(this.itemId, 1, this.durability);
        }

        boolean isEmpty() {
            return count <= 0 || "minecraft:air".equals(itemId);
        }

        void shrink(int amount) {
            count = Math.max(0, count - amount);
            if (count == 0) {
                itemId = "minecraft:air";
            }
        }

        void hurtAndBreak(int amount) {
            durability = Math.max(0, durability - amount);
            if (durability == 0) {
                count = 0;
                itemId = "minecraft:air";
            }
        }
    }

    @Test
    void lastItemShrinkAppliesCooldownToOriginalItemInsteadOfAir() {
        FakeStack lastSoilSample = new FakeStack("earth_geography:soil_sample", 1, 0);
        List<String> cooldownItems = new ArrayList<>();

        FakeStack cached = lastSoilSample.copyWithCountOne();
        GeoItems.mutateAndApplyCooldown(
                cached,
                !cached.isEmpty(),
                () -> lastSoilSample.shrink(1),
                target -> cooldownItems.add(target.itemId)
        );

        assertTrue(lastSoilSample.isEmpty(), "Original stack must be depleted after consuming the last item");
        assertEquals("minecraft:air", lastSoilSample.itemId);
        assertEquals(List.of("earth_geography:soil_sample"), cooldownItems,
                "Cooldown must attach to cached soil_sample copy, not minecraft:air");
    }

    @Test
    void finalDurabilityBreakAppliesCooldownToOriginalToolInsteadOfAir() {
        FakeStack wornDrill = new FakeStack("earth_geography:core_drill", 1, 1);
        List<String> cooldownItems = new ArrayList<>();

        FakeStack cached = wornDrill.copyWithCountOne();
        GeoItems.mutateAndApplyCooldown(
                cached,
                !cached.isEmpty(),
                () -> wornDrill.hurtAndBreak(1),
                target -> cooldownItems.add(target.itemId)
        );

        assertTrue(wornDrill.isEmpty(), "Tool stack must break to empty on final durability");
        assertEquals("minecraft:air", wornDrill.itemId);
        assertEquals(List.of("earth_geography:core_drill"), cooldownItems,
                "Cooldown must attach to cached core_drill copy, not minecraft:air");
    }

    @Test
    void emptyPreMutationStackSkipsCooldownApplication() {
        FakeStack empty = new FakeStack("minecraft:air", 0, 0);
        List<String> cooldownItems = new ArrayList<>();

        FakeStack cached = empty.copyWithCountOne();
        GeoItems.mutateAndApplyCooldown(
                cached,
                !cached.isEmpty(),
                () -> empty.shrink(1),
                target -> cooldownItems.add(target.itemId)
        );

        assertTrue(cooldownItems.isEmpty(), "Empty pre-mutation stack must never register a cooldown on AIR");
    }

    @Test
    void geoItemsHelpersCacheCopyBeforeMutationAndCoverAllNineCallSites() throws IOException {
        String src = Files.readString(
                moduleRoot().resolve("src/main/java/com/xxsx/earth/geography/GeoItems.java"),
                StandardCharsets.UTF_8);

        int consumeDef = src.indexOf("static void consumeOneAndCooldown(");
        int damageDef = src.indexOf("static void damageAndCooldown(");
        assertTrue(consumeDef >= 0, "consumeOneAndCooldown helper must exist");
        assertTrue(damageDef > consumeDef, "damageAndCooldown helper must exist");

        String consumeBody = src.substring(consumeDef, damageDef);
        assertTrue(consumeBody.indexOf("stack.copyWithCount(1)") >= 0
                        && consumeBody.indexOf("stack.copyWithCount(1)") < consumeBody.indexOf("stack.shrink(1)"),
                "consumeOneAndCooldown must capture copyWithCount(1) before stack.shrink(1)");

        String damageBody = src.substring(damageDef, Math.min(src.length(), damageDef + 600));
        assertTrue(damageBody.indexOf("tool.copyWithCount(1)") >= 0
                        && damageBody.indexOf("tool.copyWithCount(1)") < damageBody.indexOf("tool.hurtAndBreak("),
                "damageAndCooldown must capture copyWithCount(1) before tool.hurtAndBreak(...)");

        // All 2 shrink sites and 7 hurtAndBreak sites must go through the helpers
        assertEquals(2, countMatches(src, "\\bconsumeOneAndCooldown\\(sp,\\s*stack,\\s*15\\)"),
                "Both SoilSampleItem shrink sites must delegate to consumeOneAndCooldown");
        assertEquals(7, countMatches(src, "\\bdamageAndCooldown\\(sp,\\s*\\w+,\\s*slot,\\s*1,\\s*\\d+\\)"),
                "All 7 tool hurtAndBreak sites must delegate to damageAndCooldown");

        // Exactly 1 raw shrink(1) and 1 raw hurtAndBreak( should exist (inside the two helpers only)
        assertEquals(1, countMatches(src, "\\.shrink\\(1\\)"),
                "Raw stack.shrink(1) should only appear inside consumeOneAndCooldown");
        assertEquals(1, countMatches(src, "\\.hurtAndBreak\\("),
                "Raw hurtAndBreak(...) should only appear inside damageAndCooldown");
    }

    @Test
    void versionSyncedTo097AcrossBuildAndModsToml() throws IOException {
        String gradle = Files.readString(moduleRoot().resolve("build.gradle"), StandardCharsets.UTF_8);
        String toml = Files.readString(
                moduleRoot().resolve("src/main/resources/META-INF/neoforge.mods.toml"),
                StandardCharsets.UTF_8);
        assertTrue(gradle.contains("version = '0.9.7'"), "build.gradle must be bumped to 0.9.7");
        assertTrue(toml.contains("version=\"0.9.7\""), "neoforge.mods.toml must be bumped to 0.9.7");
    }

    private static int countMatches(String text, String regex) {
        Matcher m = Pattern.compile(regex).matcher(text);
        int n = 0;
        while (m.find()) {
            n++;
        }
        return n;
    }
}
