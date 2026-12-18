package com.xxsx.earth.geography;

import com.xxsx.earth.geography.client.EarthGeographyClient;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(EarthGeography.MODID)
public final class EarthGeography {
    public static final String MODID = "earth_geography";
    public static final Logger LOGGER = LoggerFactory.getLogger(MODID);

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, MODID);
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    public static final DeferredRegister<net.minecraft.world.level.levelgen.feature.Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, MODID);

    public static final DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>, com.xxsx.earth.geography.worldgen.CompositeLodeFeature> COMPOSITE_LODE_FEATURE =
            FEATURES.register("composite_lode", () -> new com.xxsx.earth.geography.worldgen.CompositeLodeFeature(
                    net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration.CODEC));

    private static final List<ItemLike> TAB_ITEMS = new ArrayList<>();

    // ---- Data Components ----
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GeoComponents.CoreSampleData>> CORE_SAMPLE_DATA =
            COMPONENTS.registerComponentType("core_sample_data", b -> b
                    .persistent(GeoComponents.CoreSampleData.CODEC)
                    .networkSynchronized(GeoComponents.CoreSampleData.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GeoComponents.SoilSampleData>> SOIL_SAMPLE_DATA =
            COMPONENTS.registerComponentType("soil_sample_data", b -> b
                    .persistent(GeoComponents.SoilSampleData.CODEC)
                    .networkSynchronized(GeoComponents.SoilSampleData.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GeoComponents.SurveyReportData>> REPORT_DATA =
            COMPONENTS.registerComponentType("report_data", b -> b
                    .persistent(GeoComponents.SurveyReportData.CODEC)
                    .networkSynchronized(GeoComponents.SurveyReportData.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GeoComponents.SeismicProfileData>> SEISMIC_PROFILE_DATA =
            COMPONENTS.registerComponentType("seismic_profile_data", b -> b
                    .persistent(GeoComponents.SeismicProfileData.CODEC)
                    .networkSynchronized(GeoComponents.SeismicProfileData.STREAM_CODEC));

    // ---- Blocks (5) ----
    public static final DeferredBlock<GeoBlocks.SurveyTableBlock> SURVEY_TABLE =
            regBlock("survey_table", GeoBlocks.SurveyTableBlock::new,
                    p -> p.mapColor(MapColor.WOOD).strength(2.5F).sound(SoundType.WOOD).noOcclusion());

    public static final DeferredBlock<GeoBlocks.WeatherStationBlock> WEATHER_STATION =
            regBlock("weather_station", GeoBlocks.WeatherStationBlock::new,
                    p -> p.mapColor(MapColor.QUARTZ).strength(2.0F).sound(SoundType.WOOD).noOcclusion());

    public static final DeferredBlock<GeoBlocks.SurveyBeaconBlock> SURVEY_BEACON =
            regBlock("survey_beacon", GeoBlocks.SurveyBeaconBlock::new,
                    p -> p.mapColor(MapColor.COLOR_ORANGE).strength(1.8F).sound(SoundType.METAL).noOcclusion());

    public static final DeferredBlock<GeoBlocks.CoreSampleRackBlock> CORE_SAMPLE_RACK =
            regBlock("core_sample_rack", GeoBlocks.CoreSampleRackBlock::new,
                    p -> p.mapColor(MapColor.WOOD).strength(2.2F).sound(SoundType.WOOD).noOcclusion());

    public static final DeferredBlock<GeoBlocks.OutcropMarkerCairnBlock> OUTCROP_MARKER_CAIRN =
            regBlock("outcrop_marker_cairn", GeoBlocks.OutcropMarkerCairnBlock::new,
                    p -> p.mapColor(MapColor.STONE).strength(2.0F).sound(SoundType.STONE).noOcclusion());

    // ---- BlockEntities (5) ----
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GeoBlockEntities.SurveyTableBlockEntity>> SURVEY_TABLE_BE =
            BLOCK_ENTITY_TYPES.register("survey_table", () -> new BlockEntityType<>(
                    GeoBlockEntities.SurveyTableBlockEntity::new, SURVEY_TABLE.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GeoBlockEntities.WeatherStationBlockEntity>> WEATHER_STATION_BE =
            BLOCK_ENTITY_TYPES.register("weather_station", () -> new BlockEntityType<>(
                    GeoBlockEntities.WeatherStationBlockEntity::new, WEATHER_STATION.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GeoBlockEntities.SurveyBeaconBlockEntity>> SURVEY_BEACON_BE =
            BLOCK_ENTITY_TYPES.register("survey_beacon", () -> new BlockEntityType<>(
                    GeoBlockEntities.SurveyBeaconBlockEntity::new, SURVEY_BEACON.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GeoBlockEntities.CoreSampleRackBlockEntity>> CORE_SAMPLE_RACK_BE =
            BLOCK_ENTITY_TYPES.register("core_sample_rack", () -> new BlockEntityType<>(
                    GeoBlockEntities.CoreSampleRackBlockEntity::new, CORE_SAMPLE_RACK.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GeoBlockEntities.OutcropMarkerCairnBlockEntity>> OUTCROP_MARKER_CAIRN_BE =
            BLOCK_ENTITY_TYPES.register("outcrop_marker_cairn", () -> new BlockEntityType<>(
                    GeoBlockEntities.OutcropMarkerCairnBlockEntity::new, OUTCROP_MARKER_CAIRN.get()));

    // ---- Menus (1) ----
    public static final DeferredHolder<MenuType<?>, MenuType<GeoMenus.SurveyTableMenu>> SURVEY_TABLE_MENU =
            MENUS.register("survey_table", () -> IMenuTypeExtension.create(GeoMenus.SurveyTableMenu::createClient));

    // ---- Items (15) ----
    public static final DeferredItem<GeoItems.BarometerAltimeterItem> BAROMETER_ALTIMETER =
            regItem("barometer_altimeter", GeoItems.BarometerAltimeterItem::new, p -> p.stacksTo(1));

    public static final DeferredItem<GeoItems.HygrometerThermometerItem> HYGROMETER_THERMOMETER =
            regItem("hygrometer_thermometer", GeoItems.HygrometerThermometerItem::new, p -> p.stacksTo(1));

    public static final DeferredItem<GeoItems.SurveyorSextantItem> SURVEYOR_SEXTANT =
            regItem("surveyor_sextant", GeoItems.SurveyorSextantItem::new, p -> p.stacksTo(1));

    public static final DeferredItem<GeoItems.GeologicalCompassItem> GEOLOGICAL_COMPASS =
            regItem("geological_compass", GeoItems.GeologicalCompassItem::new, p -> p.stacksTo(1));

    public static final DeferredItem<GeoItems.CoreDrillItem> CORE_DRILL =
            regItem("core_drill", GeoItems.CoreDrillItem::new, p -> p.stacksTo(1).durability(64));

    public static final DeferredItem<GeoItems.SoilAugerItem> SOIL_AUGER =
            regItem("soil_auger", GeoItems.SoilAugerItem::new, p -> p.stacksTo(1).durability(64));

    public static final DeferredItem<GeoItems.CoreSampleItem> CORE_SAMPLE =
            regItem("core_sample", GeoItems.CoreSampleItem::new,
                    p -> p.stacksTo(16).component(CORE_SAMPLE_DATA.get(), GeoComponents.CoreSampleData.EMPTY));

    public static final DeferredItem<GeoItems.SoilSampleItem> SOIL_SAMPLE =
            regItem("soil_sample", GeoItems.SoilSampleItem::new,
                    p -> p.stacksTo(16).component(SOIL_SAMPLE_DATA.get(), GeoComponents.SoilSampleData.EMPTY));

    public static final DeferredItem<GeoItems.GeologicalReportItem> GEOLOGICAL_REPORT =
            regItem("geological_report", GeoItems.GeologicalReportItem::new,
                    p -> p.stacksTo(1).component(REPORT_DATA.get(), GeoComponents.SurveyReportData.EMPTY));

    public static final DeferredItem<GeoItems.ClimateAtlasScrollItem> CLIMATE_ATLAS_SCROLL =
            regItem("climate_atlas_scroll", GeoItems.ClimateAtlasScrollItem::new,
                    p -> p.stacksTo(1).component(REPORT_DATA.get(), GeoComponents.SurveyReportData.EMPTY));

    public static final DeferredItem<Item> FIELD_BAROGRAPH_PAPER =
            regItem("field_barograph_paper", Item::new, p -> p.stacksTo(64));

    public static final DeferredItem<GeoItems.MineralSpecimenCaseItem> MINERAL_SPECIMEN_CASE =
            regItem("mineral_specimen_case", GeoItems.MineralSpecimenCaseItem::new, p -> p.stacksTo(1));

    public static final DeferredItem<GeoItems.SeismicThumperItem> SEISMIC_THUMPER =
            regItem("seismic_thumper", GeoItems.SeismicThumperItem::new, p -> p.stacksTo(1).durability(96));

    public static final DeferredItem<GeoItems.SeismicProfileStripItem> SEISMIC_PROFILE_STRIP =
            regItem("seismic_profile_strip", GeoItems.SeismicProfileStripItem::new,
                    p -> p.stacksTo(16).component(SEISMIC_PROFILE_DATA.get(), GeoComponents.SeismicProfileData.EMPTY));

    public static final DeferredItem<GeoItems.GeologyHammerItem> GEOLOGY_HAMMER =
            regItem("geology_hammer", GeoItems.GeologyHammerItem::new, p -> p.stacksTo(1).durability(256));
    public static final DeferredItem<GeoItems.DepositScannerItem> DEPOSIT_SCANNER =
            regItem("deposit_scanner", GeoItems.DepositScannerItem::new, p -> p.stacksTo(1).durability(128));
    public static final DeferredItem<GeoItems.FieldHandbookItem> FIELD_HANDBOOK =
            regItem("field_handbook", GeoItems.FieldHandbookItem::new, p -> p.stacksTo(1));
    public static final DeferredItem<GeoItems.MineralProspectMapItem> MINERAL_PROSPECT_MAP =
            regItem("mineral_prospect_map", GeoItems.MineralProspectMapItem::new,
                    p -> p.stacksTo(1).component(SEISMIC_PROFILE_DATA.get(), GeoComponents.SeismicProfileData.EMPTY));

    // ---- Creative Tab ----
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("earth_geography",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.earth_geography"))
                    .icon(() -> new ItemStack(GEOLOGICAL_COMPASS.get()))
                    .displayItems((params, output) -> {
                        for (ItemLike item : TAB_ITEMS) {
                            output.accept(item);
                        }
                    })
                    .build());

    public EarthGeography(IEventBus modBus) {
        COMPONENTS.register(modBus);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITY_TYPES.register(modBus);
        MENUS.register(modBus);
        TABS.register(modBus);
        FEATURES.register(modBus);
        GeoEnergyBridge.register();
        GeoSurveyYieldHandler.register();
        modBus.addListener(GeoNetworking::registerPayloads);
        GeoRuntimeSelfTest.registerIfEnabled();
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            EarthGeographyClient.register(modBus);
        }
        LOGGER.info("[earth_geography] loaded v0.9.5 (ActionBar + 3D ray guidance, precision mining & hydro-agronomy yield loop, hopper-safe Survey Table & [?] visual guide)");
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }

    private static <B extends Block> DeferredBlock<B> regBlock(
            String name,
            Function<BlockBehaviour.Properties, B> factory,
            UnaryOperator<BlockBehaviour.Properties> props) {
        DeferredBlock<B> b = BLOCKS.registerBlock(name, factory, props);
        DeferredItem<BlockItem> item = ITEMS.registerSimpleBlockItem(b);
        TAB_ITEMS.add(item);
        return b;
    }

    private static <I extends Item> DeferredItem<I> regItem(
            String name,
            Function<Item.Properties, I> factory,
            UnaryOperator<Item.Properties> props) {
        DeferredItem<I> item = ITEMS.registerItem(name, factory, props);
        TAB_ITEMS.add(item);
        return item;
    }
}
