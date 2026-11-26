# Earth: Geography (`earth_geography`)

地球系列 **自然地理、野外勘探与测绘学** 独立学科附属模组（NeoForge `26.1.2` / JDK `25`）。

## 核心特性（v0.1.0）
- **跨模组自然地理 API（`EarthGeographyApi` v1）**：按坐标/海拔/群系统一计算气温（℃）、相对湿度（%）、露点、大气压（kPa）、空气密度（kg/m³，供未来机械动力/航空学联动）、风速、气候带、地质岩区、土壤类型与肥力（供生命科学联动）、地下水位及构造活跃度（供玄学/魔法/神学灵脉权重联动）。
- **6 类野外测绘与采样仪表**：气压高度计、干湿温湿度计、测绘六分仪、地质罗盘（直连 `earth_core` 真实矿床 `GeologyQueryApi` 搜寻 64 格内矿脉）、便携岩芯采样钻（向下 32 格垂直取芯）、土壤取土器，以及地质标本箱与标本/报告卷宗。
- **4 个无黑盒实用方块**：地质测绘台（Vanilla+ 羊皮纸制图界面，直接签发区域地质报告与气候适种图卷）、百叶箱气象站、测绘标桩、岩芯标本架。
- **完整学识接入**：8 项 `earth_geography:geo/*` 节点锚定于 `earth_on_minecraft:geo/geology_basics`，原生支持 `earth_lore` 分级读条、Hold-W 直达与 JEI 联动。

## 构建方式
```bash
cd neoforge-26.1.2
gradle build --no-daemon
```
