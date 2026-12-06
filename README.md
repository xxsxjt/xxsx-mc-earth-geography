[English](README.md) | [简体中文](README.zh-CN.md)

# Earth: Geography (`earth_geography`)

Standalone **physical geography, field prospecting, and cartography** discipline mod for the Earth series (Minecraft `26.1.2` / NeoForge `26.1.2.124` / JDK `25` / `AGPL-3.0-only`).

## Core Features (`v0.2.0`)

- **True 3D Composite Ore Lode Worldgen (`earth_geography:composite_lode`)**: Generates 5 realistic 3D lithology-province composite deposits (zoned magnetite lenses, granitic hydrothermal Cu-Au veins, deep kimberlite pipes, sedimentary coal/evaporite-phosphate beds, alluvial cassiterite/bauxite placers) unifying primary cores, grade zones, associated minerals, and wall-rock alteration halos using `earth_core`'s finite-reserve ore blocks.
- **Shallow Seismic Prospecting & Outcrop Calibration**: Portable seismic source hammer (64-block 3D morphology & halo scan onto paper strips), detailed mineral survey maps, field outcrop cairns, and drill-core alteration hints.
- **Cross-Mod Geography API (`EarthGeographyApi` v2)**: Exposes temperature (°C), humidity, dew point, pressure (kPa), air density (kg/m³), climate zone, rock province, soil fertility, water table depth, tectonic activity, lode morphology inference, and seismic scanning.
- **Content & Verification**: 15 prospecting items, 5 functional blocks, 14 recipes, and 12 `earth_lore` geography knowledge nodes, verified by JUnit 5 tests and 9 live NeoForge 26.1.2 in-world checks.

## Build

```bash
cd neoforge-26.1.2
gradle build --no-daemon
```

## Governance & Compliance

- [NOTICE.md](./NOTICE.md) — Original authorship, public API/format references & non-affiliation notice
- [CONTRIBUTING.md](./CONTRIBUTING.md) — Contribution & bilingual documentation guidelines
- [SECURITY.md](./SECURITY.md) — Security policy & issue reporting
- [CHANGELOG.md](./CHANGELOG.md) — Version history
- [LICENSE](./LICENSE) — GNU AGPLv3
