# Changelog

All notable changes to `xxsx-mc-earth-geography` are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [0.4.3] - 2026-12-08

### §7.1–§7.5 Vanilla+ Survey GUI, JEI & BadMat Patch (Strict Patch Bump Only)
- **Vanilla+ 256×256 Cartographic Survey Table GUI**: Replaced flat `g.fill` rectangles in `SurveyTableScreen` with `survey_table_gui.png` rendered via `RenderPipelines.GUI_TEXTURED` (keeping `@IPNPlayerSideOnly`, 0 `org/anti_ad` leakage).
- **Optional JEI Integration (`GeographyJeiPlugin`)**: Added pure-Java `GeoSurveyRecipeCatalog` (6 real survey drafting & field sampling chains) + `GeoSurveyJeiCategory` + 3 crafting stations + 3 info pages (`compileOnly` JEI API).
- **0 BadMat & 0 `[LANG-DUP-NAME]`**: Replaced `minecraft:redstone` with `minecraft:copper_ingot` in `barometer_altimeter.json`, `deposit_scanner.json`, `hygrometer_thermometer.json`, `seismic_thumper.json`, and `survey_beacon.json`, and cleaned all 5 duplicate `item.earth_geography.*` lang entries across `en_us`/`zh_cn`.
- **Automated §7.1–§7.5 Gate**: Added `GeographyStage10ComplianceTest` verifying all 5 blocks / 23 items are 100% obtainable and linked.

## [Unreleased]

### Added
- Standardized bilingual documentation (`README.md` + `README.zh-CN.md`) and repository governance files (`NOTICE.md`, `CONTRIBUTING.md`, `SECURITY.md`, `CHANGELOG.md`).
- Baseline summary: 地球（硬核）系列 · 地球：地理学 (earth_geography) — Overworld Ore Replacement, Dynamic Deposit Radar Map, Field Handbook & 3D Composite Lodes (NeoForge 26.1.2 / AGPL-3.0).
