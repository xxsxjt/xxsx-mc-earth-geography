package com.xxsx.earth.geography;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;
import com.xxsx.earth.geography.api.EarthGeographyApi;
import com.xxsx.earth.geography.api.GeoMath;
import com.xxsx.earth.core.api.v1.GeologyQueryApi;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.Direction;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * BlockEntities for Survey Table, Stevenson Weather Station, Survey Beacon, and Core Sample Rack.
 */
public final class GeoBlockEntities {
    private GeoBlockEntities() {
    }

    /**
     * Geological Survey Table: 3-slot drafting desk (0 = sample, 1 = paper/barograph paper, 2 = output chart/report).
     * Instant physical drafting whenever inputs are valid (no slow magic progress bar).
     */
    public static final class SurveyTableBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
        private static final int[] SLOTS_TOP = new int[]{0};
        private static final int[] SLOTS_SIDE = new int[]{1};
        private static final int[] SLOTS_BOTTOM = new int[]{2};
        private NonNullList<ItemStack> items = NonNullList.withSize(3, ItemStack.EMPTY);

        public SurveyTableBlockEntity(BlockPos pos, BlockState state) {
            super(EarthGeography.SURVEY_TABLE_BE.get(), pos, state);
        }

        @Override
        protected Component getDefaultName() {
            return Component.translatable("container.earth_geography.survey_table");
        }

        @Override
        protected NonNullList<ItemStack> getItems() {
            return items;
        }

        @Override
        protected void setItems(NonNullList<ItemStack> next) {
            this.items = next;
        }

        @Override
        public int getContainerSize() {
            return 3;
        }

        @Override
        protected AbstractContainerMenu createMenu(int containerId, Inventory playerInv) {
            return new GeoMenus.SurveyTableMenu(containerId, playerInv, this, worldPosition);
        }

        public static boolean isValidSampleInput(ItemStack stack) {
            return stack.is(EarthGeography.CORE_SAMPLE.get())
                    || stack.is(EarthGeography.SOIL_SAMPLE.get())
                    || stack.is(EarthGeography.SEISMIC_PROFILE_STRIP.get());
        }

        public static boolean isValidPaperInput(ItemStack stack) {
            return stack.is(Items.PAPER) || stack.is(EarthGeography.FIELD_BAROGRAPH_PAPER.get());
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            if (slot == 0) {
                return isValidSampleInput(stack);
            }
            if (slot == 1) {
                return isValidPaperInput(stack);
            }
            return false;
        }

        @Override
        public int[] getSlotsForFace(Direction side) {
            if (side == Direction.DOWN) {
                return SLOTS_BOTTOM;
            }
            return side == Direction.UP ? SLOTS_TOP : SLOTS_SIDE;
        }

        @Override
        public boolean canPlaceItemThroughFace(int index, ItemStack stack, @Nullable Direction direction) {
            if (direction == Direction.DOWN) {
                return false;
            }
            return canPlaceItem(index, stack);
        }

        @Override
        public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction direction) {
            return direction == Direction.DOWN && index == 2;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            super.setItem(slot, stack);
            if (slot == 0 || slot == 1 || (slot == 2 && stack.isEmpty())) {
                tryDraftOutput();
            }
            syncToClient();
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            ItemStack out = super.removeItem(slot, amount);
            if (slot == 2 && items.get(2).isEmpty()) {
                tryDraftOutput();
            }
            syncToClient();
            return out;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            ItemStack out = super.removeItemNoUpdate(slot);
            if (slot == 2 && items.get(2).isEmpty()) {
                tryDraftOutput();
            }
            return out;
        }

        public void tryDraftOutput() {
            ItemStack sample = items.get(0);
            ItemStack paper = items.get(1);
            ItemStack out = items.get(2);
            if (!out.isEmpty() || sample.isEmpty() || paper.isEmpty()) {
                return;
            }
            boolean validPaper = paper.is(Items.PAPER) || paper.is(EarthGeography.FIELD_BAROGRAPH_PAPER.get());
            if (!validPaper) {
                return;
            }

            if (sample.is(EarthGeography.CORE_SAMPLE.get())) {
                GeoComponents.CoreSampleData d = sample.getOrDefault(EarthGeography.CORE_SAMPLE_DATA.get(), GeoComponents.CoreSampleData.EMPTY);
                if (!d.sampled()) {
                    return;
                }
                ItemStack report = new ItemStack(EarthGeography.GEOLOGICAL_REPORT.get());
                report.set(EarthGeography.REPORT_DATA.get(), new GeoComponents.SurveyReportData(
                        true, d.x(), d.z(), d.lithologySlug(), d.lodeId(), d.tectonicPct(), d.dominantRock()
                ));
                paper.shrink(1);
                items.set(2, report);
            } else if (sample.is(EarthGeography.SOIL_SAMPLE.get())) {
                GeoComponents.SoilSampleData d = sample.getOrDefault(EarthGeography.SOIL_SAMPLE_DATA.get(), GeoComponents.SoilSampleData.EMPTY);
                if (!d.sampled()) {
                    return;
                }
                ItemStack atlas = new ItemStack(EarthGeography.CLIMATE_ATLAS_SCROLL.get());
                atlas.set(EarthGeography.REPORT_DATA.get(), new GeoComponents.SurveyReportData(
                        true, d.x(), d.z(), d.climateSlug(), d.soilSlug(), d.fertilityPct(), ""
                ));
                paper.shrink(1);
                items.set(2, atlas);
            } else if (sample.is(EarthGeography.SEISMIC_PROFILE_STRIP.get())) {
                GeoComponents.SeismicProfileData d = sample.getOrDefault(EarthGeography.SEISMIC_PROFILE_DATA.get(), GeoComponents.SeismicProfileData.EMPTY);
                if (!d.recorded()) {
                    return;
                }
                ItemStack prospectMap = new ItemStack(EarthGeography.MINERAL_PROSPECT_MAP.get());
                prospectMap.set(EarthGeography.SEISMIC_PROFILE_DATA.get(), d);
                paper.shrink(1);
                items.set(2, prospectMap);
            }
            if (!items.get(2).isEmpty()) {
                setChanged();
                syncToClient();
            }
        }

        @Override
        protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            ContainerHelper.saveAllItems(output, items);
        }


        public void syncToClient() {
            if (level != null && !level.isClientSide()) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
                level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            }
        }

        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
            return saveWithoutMetadata(registries);
        }

        @Nullable
        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }

        public ItemStack getDisplayItem() {
            for (ItemStack s : items) {
                if (!s.isEmpty()) return s;
            }
            return ItemStack.EMPTY;
        }

        @Override
        protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            items = NonNullList.withSize(3, ItemStack.EMPTY);
            ContainerHelper.loadAllItems(input, items);
        }
    }

    /** Stevenson Weather Station: caches ambient meteorological snapshots every 5 seconds. */
    public static final class WeatherStationBlockEntity extends BlockEntity {
        private int tickCounter = 0;
        private double temperatureC = 18.0D;
        private int humidityPct = 50;
        private double pressureKpa = GeoMath.SEA_LEVEL_PRESSURE_KPA;
        private double airDensity = 1.225D;
        private double windSpeed = 2.0D;
        private String climateSlug = "temperate";
        public double getWindSpeed() { return windSpeed; }
        public void syncToClient() {
            if (level != null && !level.isClientSide()) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
                level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            }
        }

        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
            return saveWithoutMetadata(registries);
        }

        @Nullable
        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }


        public WeatherStationBlockEntity(BlockPos pos, BlockState state) {
            super(EarthGeography.WEATHER_STATION_BE.get(), pos, state);
        }

        public static void serverTick(Level level, BlockPos pos, BlockState state, WeatherStationBlockEntity be) {
            if (be.tickCounter++ % 100 != 0) {
                return;
            }
            be.refresh(level, pos);
        }

        public void refresh(Level level, BlockPos pos) {
            EarthGeographyApi.EnvironmentSnapshot env = EarthGeographyApi.sampleEnvironment(level, pos);
            this.temperatureC = env.temperatureC();
            this.humidityPct = env.humidityPercent();
            this.pressureKpa = env.pressureKpa();
            this.airDensity = env.airDensityKgM3();
            this.windSpeed = env.windSpeedMs();
            this.climateSlug = env.climateZone().slug();
            setChanged();
        }

        public double temperatureC() {
            return temperatureC;
        }

        public int humidityPercent() {
            return humidityPct;
        }

        public double pressureKpa() {
            return pressureKpa;
        }

        public double airDensityKgM3() {
            return airDensity;
        }

        public void reportTo(ServerPlayer player) {
            if (level != null) {
                refresh(level, worldPosition);
            }
            EarthGeographyApi.ClimateZone z = EarthGeographyApi.ClimateZone.bySlug(climateSlug);
            player.sendOverlayMessage(Component.translatable(
                    "msg.earth_geography.weather_station",
                    String.format(Locale.ROOT, "%.1f", temperatureC),
                    humidityPct,
                    String.format(Locale.ROOT, "%.2f", pressureKpa),
                    String.format(Locale.ROOT, "%.3f", airDensity),
                    String.format(Locale.ROOT, "%.1f", windSpeed),
                    Component.translatable(z.translationKey())
            ).withStyle(ChatFormatting.AQUA));
        }

        @Override
        protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            output.putDouble("temp_c", temperatureC);
            output.putInt("humidity_pct", humidityPct);
            output.putDouble("pressure_kpa", pressureKpa);
            output.putDouble("air_density", airDensity);
            output.putDouble("wind_speed", windSpeed);
            output.putString("climate", climateSlug);
        }

        @Override
        protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            temperatureC = input.getDoubleOr("temp_c", 18.0D);
            humidityPct = input.getIntOr("humidity_pct", 50);
            pressureKpa = input.getDoubleOr("pressure_kpa", GeoMath.SEA_LEVEL_PRESSURE_KPA);
            airDensity = input.getDoubleOr("air_density", 1.225D);
            windSpeed = input.getDoubleOr("wind_speed", 2.0D);
            climateSlug = input.getStringOr("climate", "temperate");
        }
    }

    /** Survey Benchmark Beacon: records fixed triangulation metadata for field mapping. */
    public static final class SurveyBeaconBlockEntity extends BlockEntity {
        private String climateSlug = "temperate";
        private String nearestLode = "";
        private boolean initialized = false;
        public boolean hasDetectedLode() { return initialized && !nearestLode.isEmpty(); }
        public void syncToClient() {
            if (level != null && !level.isClientSide()) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
                level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            }
        }

        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
            return saveWithoutMetadata(registries);
        }

        @Nullable
        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }


        public SurveyBeaconBlockEntity(BlockPos pos, BlockState state) {
            super(EarthGeography.SURVEY_BEACON_BE.get(), pos, state);
        }

        private void ensureInitialized() {
            if (initialized || level == null) {
                return;
            }
            EarthGeographyApi.EnvironmentSnapshot env = EarthGeographyApi.sampleEnvironment(level, worldPosition);
            this.climateSlug = env.climateZone().slug();
            Optional<GeologyQueryApi.RemoteDepositOutline> lode = EarthGeographyApi.nearestDeposit(level, worldPosition, 64);
            this.nearestLode = lode.map(GeologyQueryApi.RemoteDepositOutline::lodeId).orElse("");
            this.initialized = true;
            setChanged();
        }

        public void reportTo(ServerPlayer player) {
            ensureInitialized();
            EarthGeographyApi.ClimateZone z = EarthGeographyApi.ClimateZone.bySlug(climateSlug);
            player.sendOverlayMessage(Component.translatable(
                    "msg.earth_geography.beacon_read",
                    worldPosition.getX(),
                    worldPosition.getY(),
                    worldPosition.getZ(),
                    GeoMath.altitudeMeters(worldPosition.getY()),
                    Component.translatable(z.translationKey()),
                    nearestLode.isEmpty() ? Component.translatable("msg.earth_geography.no_lode_nearby") : Component.literal(nearestLode)
            ).withStyle(ChatFormatting.GOLD));
        }

        public void measureBaselineFor(ServerPlayer player) {
            ensureInitialized();
            BlockPos p = player.blockPosition();
            double dx = worldPosition.getX() - p.getX();
            double dz = worldPosition.getZ() - p.getZ();
            long dist = Math.round(Math.hypot(dx, dz));
            String bearing = GeoMath.cardinalBearing(dx, dz);
            player.sendOverlayMessage(Component.translatable(
                    "msg.earth_geography.beacon_linked",
                    worldPosition.getX(),
                    worldPosition.getY(),
                    worldPosition.getZ(),
                    dist,
                    bearing
            ).withStyle(ChatFormatting.AQUA));
        }

        @Override
        protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            output.putBoolean("init", initialized);
            output.putString("climate", climateSlug);
            output.putString("lode", nearestLode);
        }

        @Override
        protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            initialized = input.getBooleanOr("init", false);
            climateSlug = input.getStringOr("climate", "temperate");
            nearestLode = input.getStringOr("lode", "");
        }
    }

    /** Core Sample Rack: holds and catalogs up to 6 core/soil specimens. */
    public static final class CoreSampleRackBlockEntity extends BlockEntity {
        public static final int CAPACITY = 6;
        private NonNullList<ItemStack> specimens = NonNullList.withSize(CAPACITY, ItemStack.EMPTY);

        public CoreSampleRackBlockEntity(BlockPos pos, BlockState state) {
            super(EarthGeography.CORE_SAMPLE_RACK_BE.get(), pos, state);
        }


        public void syncToClient() {
            if (level != null && !level.isClientSide()) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
                level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            }
        }

        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
            return saveWithoutMetadata(registries);
        }

        @Nullable
        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }

        public ItemStack getSpecimen(int idx) {
            return (idx >= 0 && idx < specimens.size()) ? specimens.get(idx) : ItemStack.EMPTY;
        }

        @Override
        public void preRemoveSideEffects(BlockPos pos, BlockState state) {
            if (level != null && !level.isClientSide()) {
                Containers.dropContents(level, pos, specimens);
            }
            super.preRemoveSideEffects(pos, state);
        }

        public int count() {
            int c = 0;
            for (ItemStack s : specimens) {
                if (!s.isEmpty()) {
                    c++;
                }
            }
            return c;
        }

        public void storeSpecimen(ServerPlayer player, ItemStack handStack) {
            for (int i = 0; i < CAPACITY; i++) {
                if (specimens.get(i).isEmpty()) {
                    specimens.set(i, handStack.split(1));
                    setChanged();
                    syncToClient();
                    player.sendOverlayMessage(Component.translatable("msg.earth_geography.rack_stored", count()).withStyle(ChatFormatting.GREEN));
                    if (level != null) {
                        level.playSound(null, worldPosition, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.7F, 1.1F);
                    }
                    return;
                }
            }
            player.sendOverlayMessage(Component.translatable("msg.earth_geography.rack_full").withStyle(ChatFormatting.YELLOW));
        }

        public void retrieveLast(ServerPlayer player) {
            for (int i = CAPACITY - 1; i >= 0; i--) {
                ItemStack s = specimens.get(i);
                if (!s.isEmpty()) {
                    specimens.set(i, ItemStack.EMPTY);
                    setChanged();
                    syncToClient();
                    if (!player.getInventory().add(s)) {
                        player.drop(s, false);
                    }
                    player.sendOverlayMessage(Component.translatable("msg.earth_geography.rack_retrieved", count()).withStyle(ChatFormatting.AQUA));
                    return;
                }
            }
            player.sendOverlayMessage(Component.translatable("msg.earth_geography.rack_empty").withStyle(ChatFormatting.GRAY));
        }

        public void listSpecimens(ServerPlayer player) {
            List<String> labels = new ArrayList<>();
            for (ItemStack s : specimens) {
                if (s.isEmpty()) {
                    continue;
                }
                if (s.is(EarthGeography.CORE_SAMPLE.get())) {
                    GeoComponents.CoreSampleData d = s.getOrDefault(EarthGeography.CORE_SAMPLE_DATA.get(), GeoComponents.CoreSampleData.EMPTY);
                    labels.add(d.sampled() ? ("岩芯(" + d.x() + "," + d.z() + ":" + (d.lodeId().isEmpty() ? d.lithologySlug() : d.lodeId()) + ")") : "空白岩芯");
                } else if (s.is(EarthGeography.SOIL_SAMPLE.get())) {
                    GeoComponents.SoilSampleData d = s.getOrDefault(EarthGeography.SOIL_SAMPLE_DATA.get(), GeoComponents.SoilSampleData.EMPTY);
                    labels.add(d.sampled() ? ("土样(" + d.soilSlug() + " " + d.fertilityPct() + "%)") : "空白土样");
                }
            }
            if (labels.isEmpty()) {
                player.sendOverlayMessage(Component.translatable("msg.earth_geography.rack_empty").withStyle(ChatFormatting.GRAY));
            } else {
                player.sendOverlayMessage(Component.translatable("msg.earth_geography.rack_list", labels.size(), String.join(" | ", labels)).withStyle(ChatFormatting.GOLD));
            }
        }

        @Override
        protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            ContainerHelper.saveAllItems(output, specimens);
        }

        @Override
        protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            specimens = NonNullList.withSize(CAPACITY, ItemStack.EMPTY);
            ContainerHelper.loadAllItems(input, specimens);
        }
    }

    /** Geological Outcrop Marker Cairn: persists regional lithology province, nearest ore deposit, morphology & depth. */
    public static final class OutcropMarkerCairnBlockEntity extends BlockEntity {
        private boolean scanned = false;
        private String lithologySlug = "sedimentary";
        private String depositId = "";
        private String morphologySlug = "lens";
        private int depthDelta = 0;

        public OutcropMarkerCairnBlockEntity(BlockPos pos, BlockState state) {
            super(EarthGeography.OUTCROP_MARKER_CAIRN_BE.get(), pos, state);
        }

        public void rescan(Level level, BlockPos pos) {
            EarthGeographyApi.SeismicSurveyReport report = EarthGeographyApi.runSeismicSurvey(level, pos, 64);
            this.lithologySlug = report.lithology().slug();
            this.depositId = report.primaryLodeId();
            this.morphologySlug = report.morphology().slug();
            this.depthDelta = report.depthDelta();
            this.scanned = true;
            setChanged();
        }

        public String depositId() {
            return depositId;
        }

        public String morphologySlug() {
            return morphologySlug;
        }

        public void reportTo(ServerPlayer player) {
            if (!scanned && level != null) {
                rescan(level, worldPosition);
            }
            EarthGeographyApi.LithologyProvince lith = EarthGeographyApi.LithologyProvince.bySlug(lithologySlug);
            EarthGeographyApi.LodeMorphology morph = EarthGeographyApi.LodeMorphology.bySlug(morphologySlug);
            player.sendOverlayMessage(Component.translatable(
                    "msg.earth_geography.cairn_read",
                    Component.translatable(lith.translationKey()),
                    depositId.isEmpty() ? Component.translatable("msg.earth_geography.no_deposit_found") : Component.literal(depositId),
                    Component.translatable(morph.translationKey()),
                    depthDelta
            ).withStyle(ChatFormatting.GOLD));
        }

        @Override
        protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            output.putBoolean("scanned", scanned);
            output.putString("lithology", lithologySlug);
            output.putString("deposit", depositId);
            output.putString("morphology", morphologySlug);
            output.putInt("depth_delta", depthDelta);
        }

        @Override
        protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            scanned = input.getBooleanOr("scanned", false);
            lithologySlug = input.getStringOr("lithology", "sedimentary");
            depositId = input.getStringOr("deposit", "");
            morphologySlug = input.getStringOr("morphology", "lens");
            depthDelta = input.getIntOr("depth_delta", 0);
        }
    }
}
