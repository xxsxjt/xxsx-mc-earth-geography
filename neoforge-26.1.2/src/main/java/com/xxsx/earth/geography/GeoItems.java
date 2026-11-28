package com.xxsx.earth.geography;

import com.xxsx.earth.geography.api.EarthGeographyApi;
import com.xxsx.earth.geography.api.GeoMath;
import com.xxsx.earth.core.api.v1.EarthCoreApi;
import com.xxsx.earth.core.api.v1.GeologyQueryApi;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Interactive field instruments, physical samples, and regional cartography scrolls for Earth: Geography.
 */
public final class GeoItems {
    private GeoItems() {
    }

    public static final class BarometerAltimeterItem extends Item {
        public BarometerAltimeterItem(Properties props) {
            super(props);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                EarthGeographyApi.EnvironmentSnapshot env = EarthGeographyApi.sampleEnvironment(level, sp.blockPosition());
                sp.sendSystemMessage(Component.translatable(
                        "msg.earth_geography.barometer",
                        env.altitudeMeters(),
                        String.format(Locale.ROOT, "%.2f", env.pressureKpa()),
                        String.format(Locale.ROOT, "%.3f", env.airDensityKgM3()),
                        env.weatherTrendLabel()
                ).withStyle(ChatFormatting.AQUA));
                level.playSound(null, sp.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.5F, 1.25F);
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
            out.accept(Component.translatable("tooltip.earth_geography.barometer").withStyle(ChatFormatting.GRAY));
        }
    }

    public static final class HygrometerThermometerItem extends Item {
        public HygrometerThermometerItem(Properties props) {
            super(props);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                EarthGeographyApi.EnvironmentSnapshot env = EarthGeographyApi.sampleEnvironment(level, sp.blockPosition());
                sp.sendSystemMessage(Component.translatable(
                        "msg.earth_geography.hygrometer",
                        String.format(Locale.ROOT, "%.1f", env.temperatureC()),
                        env.humidityPercent(),
                        String.format(Locale.ROOT, "%.1f", env.dewPointC()),
                        Component.translatable(env.climateZone().translationKey())
                ).withStyle(ChatFormatting.GREEN));
                level.playSound(null, sp.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.5F, 1.35F);
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
            out.accept(Component.translatable("tooltip.earth_geography.hygrometer").withStyle(ChatFormatting.GRAY));
        }
    }

    public static final class SurveyorSextantItem extends Item {
        public SurveyorSextantItem(Properties props) {
            super(props);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                BlockPos pos = sp.blockPosition();
                if (!level.canSeeSky(pos.above())) {
                    sp.sendSystemMessage(Component.translatable("msg.earth_geography.sextant_sky").withStyle(ChatFormatting.YELLOW));
                    return InteractionResult.FAIL;
                }
                double lat = GeoMath.latitudeDegrees(pos.getZ());
                double solarElev = GeoMath.solarElevationDegrees(level.getGameTime(), lat);
                sp.sendSystemMessage(Component.translatable(
                        "msg.earth_geography.sextant",
                        GeoMath.formatLatitude(lat),
                        String.format(Locale.ROOT, "%.1f", solarElev),
                        pos.getX(),
                        pos.getZ()
                ).withStyle(ChatFormatting.GOLD));
                level.playSound(null, pos, SoundEvents.SPYGLASS_USE, SoundSource.PLAYERS, 0.7F, 1.15F);
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
            out.accept(Component.translatable("tooltip.earth_geography.sextant").withStyle(ChatFormatting.GRAY));
        }
    }

    public static final class GeologicalCompassItem extends Item {
        public GeologicalCompassItem(Properties props) {
            super(props);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                BlockPos pos = sp.blockPosition();
                EarthGeographyApi.EnvironmentSnapshot env = EarthGeographyApi.sampleEnvironment(level, pos);
                int heading = Math.floorMod(Math.round(sp.getYRot() + 180.0F), 360);
                int tectonicPct = (int) Math.round(env.tectonicResonance() * 100.0D);
                Optional<GeologyQueryApi.RemoteDepositOutline> nearest = EarthGeographyApi.nearestDeposit(level, pos, 64);

                if (nearest.isPresent()) {
                    GeologyQueryApi.RemoteDepositOutline lode = nearest.get();
                    double dx = lode.nearestPos().getX() - pos.getX();
                    double dz = lode.nearestPos().getZ() - pos.getZ();
                    String bearing = GeoMath.cardinalBearing(dx, dz);
                    sp.sendSystemMessage(Component.translatable(
                            "msg.earth_geography.compass_lode",
                            heading,
                            tectonicPct,
                            lode.lodeId(),
                            bearing,
                            Math.round(lode.horizontalDistance())
                    ).withStyle(ChatFormatting.GOLD));
                } else {
                    sp.sendSystemMessage(Component.translatable(
                            "msg.earth_geography.compass_none",
                            heading,
                            tectonicPct
                    ).withStyle(ChatFormatting.AQUA));
                }
                level.playSound(null, pos, SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 0.5F, 1.2F);
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
            out.accept(Component.translatable("tooltip.earth_geography.compass").withStyle(ChatFormatting.GRAY));
        }
    }

    public static final class CoreDrillItem extends Item {
        public CoreDrillItem(Properties props) {
            super(props);
        }

        @Override
        public InteractionResult useOn(UseOnContext ctx) {
            Level level = ctx.getLevel();
            Player player = ctx.getPlayer();
            BlockPos pos = ctx.getClickedPos();
            BlockState state = level.getBlockState(pos);

            boolean validStrata = state.is(BlockTags.BASE_STONE_OVERWORLD)
                    || state.is(BlockTags.DIRT)
                    || state.is(BlockTags.SAND)
                    || state.is(BlockTags.TERRACOTTA)
                    || state.is(Blocks.GRAVEL)
                    || state.is(Blocks.COBBLESTONE)
                    || state.is(Blocks.DEEPSLATE)
                    || EarthCoreApi.geology().inspect(level, pos).isPresent();

            if (!validStrata) {
                if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                    sp.sendSystemMessage(Component.translatable("msg.earth_geography.core_invalid_block").withStyle(ChatFormatting.RED));
                }
                return InteractionResult.FAIL;
            }

            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                EarthGeographyApi.StrataProfile profile = EarthGeographyApi.sampleStrata(level, pos, 32);
                GeoComponents.CoreSampleData data = new GeoComponents.CoreSampleData(
                        true,
                        pos.getX(),
                        pos.getY(),
                        pos.getZ(),
                        profile.drilledDepth(),
                        profile.lithology().slug(),
                        profile.dominantRockId(),
                        profile.detectedLodeId(),
                        profile.estimatedReserve(),
                        (int) Math.round(profile.tectonicResonance() * 100.0D)
                );

                ItemStack sample = new ItemStack(EarthGeography.CORE_SAMPLE.get());
                sample.set(EarthGeography.CORE_SAMPLE_DATA.get(), data);
                if (!sp.getInventory().add(sample)) {
                    sp.drop(sample, false);
                }

                ItemStack drill = ctx.getItemInHand();
                EquipmentSlot slot = ctx.getHand() == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
                drill.hurtAndBreak(1, sp, slot);
                sp.getCooldowns().addCooldown(drill, 20);

                String lodeLabel = profile.detectedLodeId().isEmpty() ? "无显著富集" : profile.detectedLodeId();
                sp.sendSystemMessage(Component.translatable(
                        "msg.earth_geography.core_drilled",
                        Component.translatable(profile.lithology().translationKey()),
                        profile.dominantRockId(),
                        lodeLabel
                ).withStyle(ChatFormatting.GREEN));
                if (profile.detectedLodeId().endsWith("_halo")) {
                    sp.sendSystemMessage(Component.translatable(
                            "msg.earth_geography.core_halo_hint",
                            profile.detectedLodeId()
                    ).withStyle(ChatFormatting.GOLD));
                }
                level.playSound(null, pos, SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 0.85F, 0.85F);
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
            out.accept(Component.translatable("tooltip.earth_geography.core_drill").withStyle(ChatFormatting.GRAY));
        }
    }

    public static final class SoilAugerItem extends Item {
        public SoilAugerItem(Properties props) {
            super(props);
        }

        @Override
        public InteractionResult useOn(UseOnContext ctx) {
            Level level = ctx.getLevel();
            Player player = ctx.getPlayer();
            BlockPos pos = ctx.getClickedPos();
            BlockState state = level.getBlockState(pos);

            boolean validSoil = state.is(BlockTags.DIRT)
                    || state.is(BlockTags.SAND)
                    || state.is(Blocks.FARMLAND)
                    || state.is(Blocks.CLAY)
                    || state.is(Blocks.MUD)
                    || state.is(Blocks.SNOW_BLOCK);

            if (!validSoil) {
                if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                    sp.sendSystemMessage(Component.translatable("msg.earth_geography.soil_invalid_block").withStyle(ChatFormatting.RED));
                }
                return InteractionResult.FAIL;
            }

            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                EarthGeographyApi.EnvironmentSnapshot env = EarthGeographyApi.sampleEnvironment(level, pos);
                int fertPct = (int) Math.round(env.soilFertility() * 100.0D);
                GeoComponents.SoilSampleData data = new GeoComponents.SoilSampleData(
                        true,
                        pos.getX(),
                        pos.getY(),
                        pos.getZ(),
                        env.climateZone().slug(),
                        env.soilClass().slug(),
                        fertPct,
                        env.humidityPercent(),
                        env.groundwaterDepthMeters()
                );

                ItemStack sample = new ItemStack(EarthGeography.SOIL_SAMPLE.get());
                sample.set(EarthGeography.SOIL_SAMPLE_DATA.get(), data);
                if (!sp.getInventory().add(sample)) {
                    sp.drop(sample, false);
                }

                ItemStack auger = ctx.getItemInHand();
                EquipmentSlot slot = ctx.getHand() == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
                auger.hurtAndBreak(1, sp, slot);
                sp.getCooldowns().addCooldown(auger, 15);

                sp.sendSystemMessage(Component.translatable(
                        "msg.earth_geography.soil_sampled",
                        Component.translatable(env.soilClass().translationKey()),
                        fertPct,
                        env.groundwaterDepthMeters()
                ).withStyle(ChatFormatting.GREEN));
                level.playSound(null, pos, SoundEvents.GRAVEL_BREAK, SoundSource.PLAYERS, 0.8F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
            out.accept(Component.translatable("tooltip.earth_geography.soil_auger").withStyle(ChatFormatting.GRAY));
        }
    }

    public static final class CoreSampleItem extends Item {
        public CoreSampleItem(Properties props) {
            super(props);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                GeoComponents.CoreSampleData d = stack.getOrDefault(EarthGeography.CORE_SAMPLE_DATA.get(), GeoComponents.CoreSampleData.EMPTY);
                if (!d.sampled()) {
                    sp.sendSystemMessage(Component.translatable("tooltip.earth_geography.sample_empty").withStyle(ChatFormatting.GRAY));
                    return InteractionResult.PASS;
                }
                EarthGeographyApi.LithologyProvince lith = EarthGeographyApi.LithologyProvince.bySlug(d.lithologySlug());
                sp.sendSystemMessage(Component.translatable("tooltip.earth_geography.sample_coords", d.x(), d.y(), d.z(), d.depth()).withStyle(ChatFormatting.AQUA));
                sp.sendSystemMessage(Component.translatable("tooltip.earth_geography.sample_lithology",
                        Component.translatable(lith.translationKey()), d.dominantRock()).withStyle(ChatFormatting.WHITE));
                if (!d.lodeId().isEmpty()) {
                    sp.sendSystemMessage(Component.translatable("tooltip.earth_geography.sample_lode", d.lodeId(), d.reserve()).withStyle(ChatFormatting.GOLD));
                } else {
                    sp.sendSystemMessage(Component.translatable("tooltip.earth_geography.sample_no_lode").withStyle(ChatFormatting.GRAY));
                }
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
            GeoComponents.CoreSampleData d = stack.getOrDefault(EarthGeography.CORE_SAMPLE_DATA.get(), GeoComponents.CoreSampleData.EMPTY);
            if (!d.sampled()) {
                out.accept(Component.translatable("tooltip.earth_geography.sample_empty").withStyle(ChatFormatting.DARK_GRAY));
                return;
            }
            EarthGeographyApi.LithologyProvince lith = EarthGeographyApi.LithologyProvince.bySlug(d.lithologySlug());
            out.accept(Component.translatable("tooltip.earth_geography.sample_coords", d.x(), d.y(), d.z(), d.depth()).withStyle(ChatFormatting.AQUA));
            out.accept(Component.translatable("tooltip.earth_geography.sample_lithology",
                    Component.translatable(lith.translationKey()), d.dominantRock()).withStyle(ChatFormatting.GRAY));
            if (!d.lodeId().isEmpty()) {
                out.accept(Component.translatable("tooltip.earth_geography.sample_lode", d.lodeId(), d.reserve()).withStyle(ChatFormatting.GOLD));
            } else {
                out.accept(Component.translatable("tooltip.earth_geography.sample_no_lode").withStyle(ChatFormatting.DARK_GRAY));
            }
        }
    }

    public static final class SoilSampleItem extends Item {
        public SoilSampleItem(Properties props) {
            super(props);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                GeoComponents.SoilSampleData d = stack.getOrDefault(EarthGeography.SOIL_SAMPLE_DATA.get(), GeoComponents.SoilSampleData.EMPTY);
                if (!d.sampled()) {
                    sp.sendSystemMessage(Component.translatable("tooltip.earth_geography.sample_empty").withStyle(ChatFormatting.GRAY));
                    return InteractionResult.PASS;
                }
                EarthGeographyApi.SoilClass soil = EarthGeographyApi.SoilClass.bySlug(d.soilSlug());
                sp.sendSystemMessage(Component.translatable(
                        "tooltip.earth_geography.soil_summary",
                        Component.translatable(soil.translationKey()),
                        d.fertilityPct(),
                        d.humidityPct()
                ).withStyle(ChatFormatting.GREEN));
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
            GeoComponents.SoilSampleData d = stack.getOrDefault(EarthGeography.SOIL_SAMPLE_DATA.get(), GeoComponents.SoilSampleData.EMPTY);
            if (!d.sampled()) {
                out.accept(Component.translatable("tooltip.earth_geography.sample_empty").withStyle(ChatFormatting.DARK_GRAY));
                return;
            }
            EarthGeographyApi.SoilClass soil = EarthGeographyApi.SoilClass.bySlug(d.soilSlug());
            out.accept(Component.translatable("tooltip.earth_geography.sample_coords", d.x(), d.y(), d.z(), d.groundwaterDepth()).withStyle(ChatFormatting.AQUA));
            out.accept(Component.translatable("tooltip.earth_geography.soil_summary",
                    Component.translatable(soil.translationKey()), d.fertilityPct(), d.humidityPct()).withStyle(ChatFormatting.GREEN));
        }
    }

    public static final class GeologicalReportItem extends Item {
        public GeologicalReportItem(Properties props) {
            super(props);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                GeoComponents.SurveyReportData d = stack.getOrDefault(EarthGeography.REPORT_DATA.get(), GeoComponents.SurveyReportData.EMPTY);
                if (!d.filled()) {
                    EarthGeographyApi.StrataProfile p = EarthGeographyApi.sampleStrata(level, sp.blockPosition(), 24);
                    sp.sendSystemMessage(Component.translatable(
                            "msg.earth_geography.report_read",
                            sp.blockPosition().getX(),
                            sp.blockPosition().getZ(),
                            Component.translatable(p.lithology().translationKey()),
                            p.detectedLodeId().isEmpty() ? "无显著富集" : p.detectedLodeId(),
                            (int) Math.round(p.tectonicResonance() * 100.0D)
                    ).withStyle(ChatFormatting.GOLD));
                } else {
                    EarthGeographyApi.LithologyProvince lith = EarthGeographyApi.LithologyProvince.bySlug(d.primarySlug());
                    sp.sendSystemMessage(Component.translatable(
                            "msg.earth_geography.report_read",
                            d.x(),
                            d.z(),
                            Component.translatable(lith.translationKey()),
                            d.secondaryLabel().isEmpty() ? "无显著富集" : d.secondaryLabel(),
                            d.metricPct()
                    ).withStyle(ChatFormatting.GOLD));
                }
                level.playSound(null, sp.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.7F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
            out.accept(Component.translatable("tooltip.earth_geography.report_hint").withStyle(ChatFormatting.GRAY));
            GeoComponents.SurveyReportData d = stack.getOrDefault(EarthGeography.REPORT_DATA.get(), GeoComponents.SurveyReportData.EMPTY);
            if (d.filled()) {
                EarthGeographyApi.LithologyProvince lith = EarthGeographyApi.LithologyProvince.bySlug(d.primarySlug());
                out.accept(Component.translatable("msg.earth_geography.report_read",
                        d.x(), d.z(), Component.translatable(lith.translationKey()),
                        d.secondaryLabel().isEmpty() ? "无显著富集" : d.secondaryLabel(), d.metricPct()).withStyle(ChatFormatting.GOLD));
            }
        }
    }

    public static final class ClimateAtlasScrollItem extends Item {
        public ClimateAtlasScrollItem(Properties props) {
            super(props);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                GeoComponents.SurveyReportData d = stack.getOrDefault(EarthGeography.REPORT_DATA.get(), GeoComponents.SurveyReportData.EMPTY);
                EarthGeographyApi.ClimateZone climate;
                EarthGeographyApi.SoilClass soil;
                int fertPct;
                if (d.filled()) {
                    climate = EarthGeographyApi.ClimateZone.bySlug(d.primarySlug());
                    soil = EarthGeographyApi.SoilClass.bySlug(d.secondaryLabel());
                    fertPct = d.metricPct();
                } else {
                    EarthGeographyApi.EnvironmentSnapshot env = EarthGeographyApi.sampleEnvironment(level, sp.blockPosition());
                    climate = env.climateZone();
                    soil = env.soilClass();
                    fertPct = (int) Math.round(env.soilFertility() * 100.0D);
                }
                String crops = GeoMath.recommendedCrops(climate, fertPct / 100.0D);
                sp.sendSystemMessage(Component.translatable(
                        "msg.earth_geography.atlas_read",
                        Component.translatable(climate.translationKey()),
                        Component.translatable(soil.translationKey()),
                        fertPct,
                        crops
                ).withStyle(ChatFormatting.GREEN));
                level.playSound(null, sp.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.7F, 1.1F);
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
            out.accept(Component.translatable("tooltip.earth_geography.atlas_hint").withStyle(ChatFormatting.GRAY));
            GeoComponents.SurveyReportData d = stack.getOrDefault(EarthGeography.REPORT_DATA.get(), GeoComponents.SurveyReportData.EMPTY);
            if (d.filled()) {
                EarthGeographyApi.ClimateZone climate = EarthGeographyApi.ClimateZone.bySlug(d.primarySlug());
                EarthGeographyApi.SoilClass soil = EarthGeographyApi.SoilClass.bySlug(d.secondaryLabel());
                out.accept(Component.translatable("tooltip.earth_geography.soil_summary",
                        Component.translatable(soil.translationKey()), d.metricPct(), 0).withStyle(ChatFormatting.GREEN));
                out.accept(Component.translatable(climate.translationKey()).withStyle(ChatFormatting.AQUA));
            }
        }
    }

    public static final class MineralSpecimenCaseItem extends Item {
        public MineralSpecimenCaseItem(Properties props) {
            super(props);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                ItemStack other = hand == InteractionHand.MAIN_HAND ? sp.getOffhandItem() : sp.getMainHandItem();
                if (other.isEmpty() || !(other.getItem() instanceof BlockItem blockItem)) {
                    sp.sendSystemMessage(Component.translatable("msg.earth_geography.specimen_empty").withStyle(ChatFormatting.YELLOW));
                    return InteractionResult.FAIL;
                }
                Identifier blockId = BuiltInRegistries.BLOCK.getKey(blockItem.getBlock());
                Optional<GeologyQueryApi.GeologySample> sample = EarthCoreApi.geology().describe(blockId);
                if (sample.isPresent()) {
                    GeologyQueryApi.GeologySample s = sample.get();
                    sp.sendSystemMessage(Component.translatable(
                            "msg.earth_geography.specimen_identified",
                            blockId.getPath(),
                            s.miningStage(),
                            s.mineralFamily().isEmpty() ? "-" : s.mineralFamily(),
                            s.earthNaturalSource() ? "是" : "否"
                    ).withStyle(ChatFormatting.GOLD));
                } else {
                    sp.sendSystemMessage(Component.translatable(
                            "msg.earth_geography.specimen_generic",
                            blockId.toString()
                    ).withStyle(ChatFormatting.GRAY));
                }
                level.playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.5F, 1.3F);
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
            out.accept(Component.translatable("tooltip.earth_geography.specimen_case").withStyle(ChatFormatting.GRAY));
        }
    }

    public static final class SeismicThumperItem extends Item {
        public SeismicThumperItem(Properties props) {
            super(props);
        }

        @Override
        public InteractionResult useOn(UseOnContext ctx) {
            Level level = ctx.getLevel();
            Player player = ctx.getPlayer();
            BlockPos pos = ctx.getClickedPos();
            BlockState state = level.getBlockState(pos);

            boolean validGround = state.is(BlockTags.BASE_STONE_OVERWORLD)
                    || state.is(BlockTags.DIRT)
                    || state.is(BlockTags.SAND)
                    || state.is(BlockTags.TERRACOTTA)
                    || state.is(Blocks.GRAVEL)
                    || state.is(Blocks.DEEPSLATE)
                    || EarthCoreApi.geology().inspect(level, pos).isPresent();

            if (!validGround) {
                if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                    sp.sendSystemMessage(Component.translatable("msg.earth_geography.seismic_invalid").withStyle(ChatFormatting.RED));
                }
                return InteractionResult.FAIL;
            }

            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                EarthGeographyApi.SeismicSurveyReport report = EarthGeographyApi.runSeismicSurvey(level, pos, 64);
                ItemStack strip = new ItemStack(EarthGeography.SEISMIC_PROFILE_STRIP.get());
                strip.set(EarthGeography.SEISMIC_PROFILE_DATA.get(), new GeoComponents.SeismicProfileData(
                        true,
                        pos.getX(), pos.getY(), pos.getZ(),
                        report.targetPos().getX(), report.targetPos().getY(), report.targetPos().getZ(),
                        report.morphology().slug(),
                        report.primaryLodeId(),
                        report.companionForecast(),
                        report.estimatedReserve(),
                        report.anomalyStrengthPct()
                ));
                if (!sp.getInventory().add(strip)) {
                    sp.drop(strip, false);
                }

                ItemStack thumper = ctx.getItemInHand();
                EquipmentSlot slot = ctx.getHand() == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
                thumper.hurtAndBreak(1, sp, slot);
                sp.getCooldowns().addCooldown(thumper, 40);

                if (report.detected()) {
                    String bearing = GeoMath.cardinalBearing(
                            report.targetPos().getX() - pos.getX(),
                            report.targetPos().getZ() - pos.getZ());
                    sp.sendSystemMessage(Component.translatable(
                            "msg.earth_geography.seismic_hit",
                            report.primaryLodeId(),
                            Component.translatable(report.morphology().translationKey()),
                            bearing,
                            report.horizontalDistance(),
                            report.depthDelta(),
                            report.anomalyStrengthPct(),
                            report.companionForecast()
                    ).withStyle(ChatFormatting.GOLD));
                } else {
                    sp.sendSystemMessage(Component.translatable(
                            "msg.earth_geography.seismic_none",
                            Component.translatable(report.lithology().translationKey()),
                            report.anomalyStrengthPct()
                    ).withStyle(ChatFormatting.AQUA));
                }
                level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.55F, 0.55F);
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
            out.accept(Component.translatable("tooltip.earth_geography.seismic_thumper").withStyle(ChatFormatting.GRAY));
        }
    }

    public static final class SeismicProfileStripItem extends Item {
        public SeismicProfileStripItem(Properties props) {
            super(props);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                GeoComponents.SeismicProfileData d = stack.getOrDefault(EarthGeography.SEISMIC_PROFILE_DATA.get(), GeoComponents.SeismicProfileData.EMPTY);
                if (!d.recorded()) {
                    sp.sendSystemMessage(Component.translatable("tooltip.earth_geography.sample_empty").withStyle(ChatFormatting.GRAY));
                    return InteractionResult.PASS;
                }
                EarthGeographyApi.LodeMorphology morph = EarthGeographyApi.LodeMorphology.bySlug(d.morphologySlug());
                sp.sendSystemMessage(Component.translatable(
                        "msg.earth_geography.seismic_strip_read",
                        d.originX(), d.originZ(),
                        d.lodeId().isEmpty() ? "无显著富集" : d.lodeId(),
                        Component.translatable(morph.translationKey()),
                        d.anomalyPct(),
                        d.companionForecast().isEmpty() ? "无" : d.companionForecast()
                ).withStyle(ChatFormatting.AQUA));
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
            out.accept(Component.translatable("tooltip.earth_geography.seismic_strip").withStyle(ChatFormatting.GRAY));
            GeoComponents.SeismicProfileData d = stack.getOrDefault(EarthGeography.SEISMIC_PROFILE_DATA.get(), GeoComponents.SeismicProfileData.EMPTY);
            if (d.recorded()) {
                EarthGeographyApi.LodeMorphology morph = EarthGeographyApi.LodeMorphology.bySlug(d.morphologySlug());
                out.accept(Component.translatable(
                        "msg.earth_geography.seismic_strip_read",
                        d.originX(), d.originZ(),
                        d.lodeId().isEmpty() ? "无显著富集" : d.lodeId(),
                        Component.translatable(morph.translationKey()),
                        d.anomalyPct(),
                        d.companionForecast().isEmpty() ? "无" : d.companionForecast()
                ).withStyle(ChatFormatting.GOLD));
            }
        }
    }

    public static final class MineralProspectMapItem extends Item {
        public MineralProspectMapItem(Properties props) {
            super(props);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                GeoComponents.SeismicProfileData d = stack.getOrDefault(EarthGeography.SEISMIC_PROFILE_DATA.get(), GeoComponents.SeismicProfileData.EMPTY);
                if (!d.recorded()) {
                    EarthGeographyApi.SeismicSurveyReport live = EarthGeographyApi.runSeismicSurvey(level, sp.blockPosition(), 64);
                    sp.sendSystemMessage(Component.translatable(
                            "msg.earth_geography.prospect_map_read",
                            live.primaryLodeId().isEmpty() ? "无显著富集" : live.primaryLodeId(),
                            Component.translatable(live.morphology().translationKey()),
                            live.targetPos().getX(), live.targetPos().getY(), live.targetPos().getZ(),
                            live.companionForecast(),
                            live.estimatedReserve()
                    ).withStyle(ChatFormatting.GOLD));
                } else {
                    EarthGeographyApi.LodeMorphology morph = EarthGeographyApi.LodeMorphology.bySlug(d.morphologySlug());
                    sp.sendSystemMessage(Component.translatable(
                            "msg.earth_geography.prospect_map_read",
                            d.lodeId().isEmpty() ? "无显著富集" : d.lodeId(),
                            Component.translatable(morph.translationKey()),
                            d.targetX(), d.targetY(), d.targetZ(),
                            d.companionForecast().isEmpty() ? "无" : d.companionForecast(),
                            d.reserve()
                    ).withStyle(ChatFormatting.GOLD));
                }
                GeoNetworking.sendRadarScan(sp);
                level.playSound(null, sp.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.7F, 0.95F);
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
            out.accept(Component.translatable("tooltip.earth_geography.prospect_map").withStyle(ChatFormatting.GRAY));
            GeoComponents.SeismicProfileData d = stack.getOrDefault(EarthGeography.SEISMIC_PROFILE_DATA.get(), GeoComponents.SeismicProfileData.EMPTY);
            if (d.recorded()) {
                EarthGeographyApi.LodeMorphology morph = EarthGeographyApi.LodeMorphology.bySlug(d.morphologySlug());
                out.accept(Component.translatable(
                        "msg.earth_geography.prospect_map_read",
                        d.lodeId().isEmpty() ? "无显著富集" : d.lodeId(),
                        Component.translatable(morph.translationKey()),
                        d.targetX(), d.targetY(), d.targetZ(),
                        d.companionForecast().isEmpty() ? "无" : d.companionForecast(),
                        d.reserve()
                ).withStyle(ChatFormatting.GOLD));
            }
        }
    }

    public static final class GeologyHammerItem extends Item {
        public GeologyHammerItem(Properties props) {
            super(props);
        }

        @Override
        public InteractionResult useOn(UseOnContext ctx) {
            Level level = ctx.getLevel();
            Player player = ctx.getPlayer();
            if (player == null) return InteractionResult.PASS;
            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                BlockPos pos = ctx.getClickedPos();
                BlockState state = level.getBlockState(pos);
                ItemStack hammer = ctx.getItemInHand();
                EquipmentSlot slot = ctx.getHand() == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
                if (state.getBlock() instanceof com.xxsx.earth.core.DepositBlock db) {
                    com.xxsx.earth.core.DepositSpec spec = db.spec();
                    int reserve = spec.defaultReserve();
                    int init = spec.defaultReserve();
                    if (level.getBlockEntity(pos) instanceof com.xxsx.earth.core.DepositBlockEntity dbe) {
                        reserve = dbe.reserve();
                        init = dbe.initialReserve();
                    }
                    sp.sendSystemMessage(Component.translatable(
                            "msg.earth_geography.hammer_deposit_assay",
                            db.getName().getString(), spec.mineralFamily(), reserve, init,
                            String.format("%.2f", spec.gradeFactor())
                    ).withStyle(ChatFormatting.GOLD));
                    ItemStack sample = new ItemStack(EarthGeography.CORE_SAMPLE.get());
                    EarthGeographyApi.EnvironmentSnapshot env = EarthGeographyApi.sampleEnvironment(level, pos);
                    sample.set(EarthGeography.CORE_SAMPLE_DATA.get(), new GeoComponents.CoreSampleData(
                            true, pos.getX(), pos.getY(), pos.getZ(), 1,
                            env.lithology().slug(),
                            db.spec().mineralFamily(),
                            db.spec().id(),
                            reserve,
                            (int) Math.round(env.tectonicResonance() * 100.0D)
                    ));
                    if (!sp.getInventory().add(sample)) sp.drop(sample, false);
                    hammer.hurtAndBreak(1, sp, slot);
                    level.playSound(null, pos, SoundEvents.STONE_HIT, SoundSource.PLAYERS, 0.9F, 1.15F);
                } else {
                    EarthGeographyApi.EnvironmentSnapshot snap = EarthGeographyApi.sampleEnvironment(level, pos);
                    var nearest = com.xxsx.earth.core.api.v1.EarthCoreApi.geology().findNearestDeposit(level, pos, 32);
                    if (nearest.isPresent()) {
                        var info = nearest.get();
                        int dist = (int) Math.round(Math.sqrt(info.center().distSqr(pos)));
                        sp.sendSystemMessage(Component.translatable(
                                "msg.earth_geography.hammer_rock_hint",
                                Component.translatable(snap.lithology().translationKey()),
                                dist, info.center().getY() - pos.getY()
                        ).withStyle(ChatFormatting.AQUA));
                    } else {
                        sp.sendSystemMessage(Component.translatable(
                                "msg.earth_geography.hammer_rock_plain",
                                Component.translatable(snap.lithology().translationKey())
                        ).withStyle(ChatFormatting.GRAY));
                    }
                    hammer.hurtAndBreak(1, sp, slot);
                    level.playSound(null, pos, SoundEvents.STONE_HIT, SoundSource.PLAYERS, 0.7F, 0.95F);
                }
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
            out.accept(Component.translatable("tooltip.earth_geography.geology_hammer").withStyle(ChatFormatting.GRAY));
            out.accept(Component.translatable("tooltip.earth_geography.geology_hammer_use").withStyle(ChatFormatting.DARK_AQUA));
        }
    }

    public static final class DepositScannerItem extends Item {
        public DepositScannerItem(Properties props) {
            super(props);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                GeoNetworking.sendRadarScan(sp);
                EquipmentSlot slot = hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
                stack.hurtAndBreak(1, sp, slot);
                sp.getCooldowns().addCooldown(stack, 20);
                level.playSound(null, sp.blockPosition(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.PLAYERS, 0.7F, 1.15F);
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
            out.accept(Component.translatable("tooltip.earth_geography.deposit_scanner").withStyle(ChatFormatting.GRAY));
            out.accept(Component.translatable("tooltip.earth_geography.deposit_scanner_use").withStyle(ChatFormatting.GOLD));
        }
    }

    public static final class FieldHandbookItem extends Item {
        public FieldHandbookItem(Properties props) {
            super(props);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                GeoNetworking.sendFieldHandbook(sp);
                level.playSound(null, sp.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.85F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext ctx, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
            out.accept(Component.translatable("tooltip.earth_geography.field_handbook").withStyle(ChatFormatting.GRAY));
            out.accept(Component.translatable("tooltip.earth_geography.field_handbook_use").withStyle(ChatFormatting.DARK_AQUA));
        }
    }
}
