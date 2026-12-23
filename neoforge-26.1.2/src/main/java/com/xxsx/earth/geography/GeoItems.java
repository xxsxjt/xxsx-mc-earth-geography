package com.xxsx.earth.geography;

import com.xxsx.earth.core.api.v1.EarthCoreApi;
import com.xxsx.earth.core.api.v1.GeologyQueryApi;
import com.xxsx.earth.geography.api.EarthGeographyApi;
import com.xxsx.earth.geography.api.GeoMath;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
 * v0.9.5: All field instruments use compact ActionBar telemetry + 3D world particles/guide rays
 * (zero chat-wall spam) and hook directly into precision mining yields and hydro-agronomy conditioning.
 */
public final class GeoItems {
    private GeoItems() {
    }

    /**
     * Pure helper that executes {@code mutateAction} (such as shrinking a stack or damaging a tool)
     * and applies cooldown to a pre-captured target snapshot, ensuring consuming the last item or
     * breaking a tool on its final durability point attaches the cooldown to the original item
     * rather than {@code Items.AIR}.
     */
    static <T> void mutateAndApplyCooldown(
            T cooldownTarget,
            boolean targetPresent,
            Runnable mutateAction,
            Consumer<T> applyCooldown) {
        mutateAction.run();
        if (targetPresent) {
            applyCooldown.accept(cooldownTarget);
        }
    }

    /**
     * Consumes one item (unless in creative mode) and applies cooldown using a pre-consume copy.
     */
    static void consumeOneAndCooldown(ServerPlayer player, ItemStack stack, int cooldownTicks) {
        ItemStack cooldownItem = stack.copyWithCount(1);
        mutateAndApplyCooldown(
                cooldownItem,
                !cooldownItem.isEmpty(),
                () -> {
                    if (!player.isCreative()) {
                        stack.shrink(1);
                    }
                },
                target -> player.getCooldowns().addCooldown(target, cooldownTicks)
        );
    }

    /**
     * Damages a tool by {@code amount} and applies cooldown using a pre-damage copy.
     */
    static void damageAndCooldown(ServerPlayer player, ItemStack tool, EquipmentSlot slot, int amount, int cooldownTicks) {
        ItemStack cooldownItem = tool.copyWithCount(1);
        mutateAndApplyCooldown(
                cooldownItem,
                !cooldownItem.isEmpty(),
                () -> tool.hurtAndBreak(amount, player, slot),
                target -> player.getCooldowns().addCooldown(target, cooldownTicks)
        );
    }

    public static final class BarometerAltimeterItem extends Item {
        public BarometerAltimeterItem(Properties props) {
            super(props);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
                EarthGeographyApi.EnvironmentSnapshot env = EarthGeographyApi.sampleEnvironment(sl, sp.blockPosition());
                sp.sendOverlayMessage(Component.translatable(
                        "msg.earth_geography.barometer",
                        env.altitudeMeters(),
                        String.format(Locale.ROOT, "%.1f", env.pressureKpa()),
                        String.format(Locale.ROOT, "%.2f", env.airDensityKgM3()),
                        env.weatherTrendLabel()
                ).withStyle(ChatFormatting.AQUA));
                sl.sendParticles(ParticleTypes.CLOUD, sp.getX(), sp.getY() + 1.4D, sp.getZ(), 5, 0.25D, 0.15D, 0.25D, 0.01D);
                sl.playSound(null, sp.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.5F, 1.25F);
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
            if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
                EarthGeographyApi.EnvironmentSnapshot env = EarthGeographyApi.sampleEnvironment(sl, sp.blockPosition());
                sp.sendOverlayMessage(Component.translatable(
                        "msg.earth_geography.hygrometer",
                        String.format(Locale.ROOT, "%.1f", env.temperatureC()),
                        env.humidityPercent(),
                        String.format(Locale.ROOT, "%.1f", env.dewPointC()),
                        Component.translatable(env.climateZone().translationKey())
                ).withStyle(ChatFormatting.GREEN));
                sl.sendParticles(ParticleTypes.SPLASH, sp.getX(), sp.getY() + 1.3D, sp.getZ(), 6, 0.28D, 0.12D, 0.28D, 0.02D);
                sl.playSound(null, sp.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.5F, 1.35F);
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
            if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
                BlockPos pos = sp.blockPosition();
                if (!sl.canSeeSky(pos.above())) {
                    sp.sendOverlayMessage(Component.translatable("msg.earth_geography.sextant_sky").withStyle(ChatFormatting.YELLOW));
                    return InteractionResult.FAIL;
                }
                double lat = GeoMath.latitudeDegrees(pos.getZ());
                double solarElev = GeoMath.solarElevationDegrees(sl.getGameTime(), lat);
                sp.sendOverlayMessage(Component.translatable(
                        "msg.earth_geography.sextant",
                        GeoMath.formatLatitude(lat),
                        String.format(Locale.ROOT, "%.1f", solarElev),
                        pos.getX(),
                        pos.getZ()
                ).withStyle(ChatFormatting.GOLD));
                sl.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.9D, sp.getZ(), 6, 0.15D, 0.35D, 0.15D, 0.01D);
                sl.playSound(null, pos, SoundEvents.SPYGLASS_USE, SoundSource.PLAYERS, 0.7F, 1.15F);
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
            ItemStack stack = player.getItemInHand(hand);
            if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
                BlockPos pos = sp.blockPosition();
                EarthGeographyApi.EnvironmentSnapshot env = EarthGeographyApi.sampleEnvironment(sl, pos);
                int heading = Math.floorMod(Math.round(sp.getYRot() + 180.0F), 360);
                int tectonicPct = (int) Math.round(env.tectonicResonance() * 100.0D);
                Optional<GeologyQueryApi.RemoteDepositOutline> nearest = EarthGeographyApi.nearestDeposit(sl, pos, 64);

                if (nearest.isPresent()) {
                    GeologyQueryApi.RemoteDepositOutline lode = nearest.get();
                    BlockPos target = lode.nearestPos();
                    double dx = target.getX() - pos.getX();
                    double dz = target.getZ() - pos.getZ();
                    String bearing = GeoMath.cardinalBearing(dx, dz);
                    String tierKey = GeoSurveyFeedback.toolTierHintForOre(lode.lodeId());
                    GeoSurveyYieldHandler.spawnGuideRay(sl, sp.getX(), sp.getEyeY() - 0.15D, sp.getZ(), target, true);
                    GeoSurveyYieldHandler.grantProspectLock(sp, 900, Math.max(tectonicPct, 60));
                    sp.sendOverlayMessage(Component.translatable(
                            "msg.earth_geography.compass_lode_compact",
                            lode.lodeId(),
                            bearing,
                            Math.round(lode.horizontalDistance()),
                            GeoSurveyFeedback.formatSignedDelta(target.getY() - pos.getY()),
                            Component.translatable(tierKey)
                    ).withStyle(ChatFormatting.GOLD));
                } else {
                    Optional<GeoSurveyYieldHandler.OreHit> ore = GeoSurveyYieldHandler.findNearestRealOre(sl, pos, 14, 18);
                    if (ore.isPresent()) {
                        GeoSurveyYieldHandler.OreHit hit = ore.get();
                        String bearing = GeoMath.cardinalBearing(hit.pos().getX() - pos.getX(), hit.pos().getZ() - pos.getZ());
                        String path = BuiltInRegistries.BLOCK.getKey(hit.block()).getPath();
                        String tierKey = GeoSurveyFeedback.toolTierHintForOre(path);
                        GeoSurveyYieldHandler.spawnGuideRay(sl, sp.getX(), sp.getEyeY() - 0.15D, sp.getZ(), hit.pos(), true);
                        GeoSurveyYieldHandler.grantProspectLock(sp, 900, Math.max(tectonicPct, 55));
                        sp.sendOverlayMessage(Component.translatable(
                                "msg.earth_geography.compass_ore_compact",
                                hit.block().getName(),
                                bearing,
                                Math.round(hit.distance()),
                                GeoSurveyFeedback.formatSignedDelta(hit.pos().getY() - pos.getY()),
                                Component.translatable(tierKey)
                        ).withStyle(ChatFormatting.GOLD));
                    } else {
                        sl.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getEyeY() - 0.2D, sp.getZ(), 4, 0.2D, 0.1D, 0.2D, 0.01D);
                        sp.sendOverlayMessage(Component.translatable(
                                "msg.earth_geography.compass_none",
                                heading,
                                tectonicPct
                        ).withStyle(ChatFormatting.AQUA));
                    }
                }
                sp.getCooldowns().addCooldown(stack, 15);
                sl.playSound(null, pos, SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 0.5F, 1.2F);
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
                    || GeoSurveyYieldHandler.isRealOreOrDeposit(state)
                    || EarthCoreApi.geology().inspect(level, pos).isPresent();

            if (!validStrata) {
                if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                    sp.sendOverlayMessage(Component.translatable("msg.earth_geography.core_invalid_block").withStyle(ChatFormatting.RED));
                }
                return InteractionResult.FAIL;
            }

            if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
                EarthGeographyApi.StrataProfile profile = EarthGeographyApi.sampleStrata(sl, pos, 32);
                int tectonicPct = (int) Math.round(profile.tectonicResonance() * 100.0D);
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
                        tectonicPct
                );

                ItemStack sample = new ItemStack(EarthGeography.CORE_SAMPLE.get());
                sample.set(EarthGeography.CORE_SAMPLE_DATA.get(), data);
                if (!sp.getInventory().add(sample)) {
                    sp.drop(sample, false);
                }

                ItemStack drill = ctx.getItemInHand();
                EquipmentSlot slot = ctx.getHand() == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
                damageAndCooldown(sp, drill, slot, 1, 20);

                sl.sendParticles(ParticleTypes.CRIT, pos.getX() + 0.5D, pos.getY() + 1.05D, pos.getZ() + 0.5D, 12, 0.25D, 0.15D, 0.25D, 0.04D);

                if (!profile.detectedLodeId().isEmpty()) {
                    GeoSurveyYieldHandler.grantProspectLock(sp, 900, Math.max(tectonicPct, 75));
                    sl.sendParticles(ParticleTypes.WAX_ON, pos.getX() + 0.5D, pos.getY() + 1.15D, pos.getZ() + 0.5D, 8, 0.25D, 0.2D, 0.25D, 0.02D);
                    String key = profile.detectedLodeId().endsWith("_halo")
                            ? "msg.earth_geography.core_drilled_halo"
                            : "msg.earth_geography.core_drilled";
                    sp.sendOverlayMessage(Component.translatable(
                            key,
                            Component.translatable(profile.lithology().translationKey()),
                            profile.dominantRockId(),
                            profile.detectedLodeId()
                    ).withStyle(ChatFormatting.GOLD));
                } else {
                    Optional<GeoSurveyYieldHandler.OreHit> ore = GeoSurveyYieldHandler.findNearestRealOre(sl, pos, 10, 24);
                    if (ore.isPresent()) {
                        GeoSurveyYieldHandler.OreHit hit = ore.get();
                        GeoSurveyYieldHandler.spawnGuideRay(sl, pos.getX() + 0.5D, pos.getY() + 1.1D, pos.getZ() + 0.5D, hit.pos(), true);
                        GeoSurveyYieldHandler.grantProspectLock(sp, 900, Math.max(tectonicPct, 65));
                        sp.sendOverlayMessage(Component.translatable(
                                "msg.earth_geography.core_drilled",
                                Component.translatable(profile.lithology().translationKey()),
                                profile.dominantRockId(),
                                hit.block().getName()
                        ).withStyle(ChatFormatting.GREEN));
                    } else {
                        sp.sendOverlayMessage(Component.translatable(
                                "msg.earth_geography.core_drilled",
                                Component.translatable(profile.lithology().translationKey()),
                                profile.dominantRockId(),
                                Component.translatable("msg.earth_geography.no_lode_nearby")
                        ).withStyle(ChatFormatting.GREEN));
                    }
                }
                sl.playSound(null, pos, SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 0.85F, 0.85F);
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
                    sp.sendOverlayMessage(Component.translatable("msg.earth_geography.soil_invalid_block").withStyle(ChatFormatting.RED));
                }
                return InteractionResult.FAIL;
            }

            if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
                EarthGeographyApi.EnvironmentSnapshot env = EarthGeographyApi.sampleEnvironment(sl, pos);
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
                damageAndCooldown(sp, auger, slot, 1, 15);

                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5D, pos.getY() + 1.05D, pos.getZ() + 0.5D, 6, 0.25D, 0.15D, 0.25D, 0.02D);
                sl.sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5D, pos.getY() + 1.05D, pos.getZ() + 0.5D, 5, 0.22D, 0.12D, 0.22D, 0.02D);
                sp.sendOverlayMessage(Component.translatable(
                        "msg.earth_geography.soil_sampled",
                        Component.translatable(env.soilClass().translationKey()),
                        fertPct,
                        env.groundwaterDepthMeters()
                ).withStyle(ChatFormatting.GREEN));
                sl.playSound(null, pos, SoundEvents.GRAVEL_BREAK, SoundSource.PLAYERS, 0.8F, 1.0F);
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
            if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
                GeoComponents.CoreSampleData d = stack.getOrDefault(EarthGeography.CORE_SAMPLE_DATA.get(), GeoComponents.CoreSampleData.EMPTY);
                if (!d.sampled()) {
                    sp.sendOverlayMessage(Component.translatable("tooltip.earth_geography.sample_empty").withStyle(ChatFormatting.GRAY));
                    return InteractionResult.PASS;
                }
                EarthGeographyApi.LithologyProvince lith = EarthGeographyApi.LithologyProvince.bySlug(d.lithologySlug());
                Component lodeComp = d.lodeId().isEmpty()
                        ? Component.translatable("msg.earth_geography.no_lode_nearby")
                        : Component.literal(d.lodeId() + " (" + d.reserve() + ")");
                if (GeoSurveyFeedback.isWithinChartedRadius(sp.blockPosition().getX(), sp.blockPosition().getZ(), d.x(), d.z(), 128)) {
                    GeoSurveyYieldHandler.spawnGuideRay(sl, sp.getX(), sp.getEyeY() - 0.15D, sp.getZ(), new BlockPos(d.x(), d.y(), d.z()), false);
                }
                sp.sendOverlayMessage(Component.translatable(
                        "msg.earth_geography.core_sample_compact",
                        d.x(), d.z(),
                        Component.translatable(lith.translationKey()),
                        lodeComp
                ).withStyle(ChatFormatting.AQUA));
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
        public InteractionResult useOn(UseOnContext ctx) {
            Level level = ctx.getLevel();
            Player player = ctx.getPlayer();
            ItemStack stack = ctx.getItemInHand();
            if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
                GeoComponents.SoilSampleData d = stack.getOrDefault(EarthGeography.SOIL_SAMPLE_DATA.get(), GeoComponents.SoilSampleData.EMPTY);
                if (!d.sampled()) {
                    sp.sendOverlayMessage(Component.translatable("tooltip.earth_geography.sample_empty").withStyle(ChatFormatting.GRAY));
                    return InteractionResult.PASS;
                }
                GeoSurveyYieldHandler.AgronomyResult res = GeoSurveyYieldHandler.applyHydroAgronomy(
                        sl, ctx.getClickedPos(), d.fertilityPct(), false);
                if (res.appliedAny()) {
                    consumeOneAndCooldown(sp, stack, 15);
                    sl.playSound(null, ctx.getClickedPos(), SoundEvents.BONE_MEAL_USE, SoundSource.PLAYERS, 0.85F, 1.05F);
                    sp.sendOverlayMessage(Component.translatable(
                            "msg.earth_geography.agronomy_applied",
                            res.hydratedFarmland(),
                            res.grownCrops(),
                            d.fertilityPct()
                    ).withStyle(ChatFormatting.GREEN));
                    return InteractionResult.SUCCESS;
                }
            }
            return InteractionResult.PASS;
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
                GeoComponents.SoilSampleData d = stack.getOrDefault(EarthGeography.SOIL_SAMPLE_DATA.get(), GeoComponents.SoilSampleData.EMPTY);
                if (!d.sampled()) {
                    sp.sendOverlayMessage(Component.translatable("tooltip.earth_geography.sample_empty").withStyle(ChatFormatting.GRAY));
                    return InteractionResult.PASS;
                }
                GeoSurveyYieldHandler.AgronomyResult res = GeoSurveyYieldHandler.applyHydroAgronomy(
                        sl, sp.blockPosition(), d.fertilityPct(), false);
                if (res.appliedAny()) {
                    consumeOneAndCooldown(sp, stack, 15);
                    sl.playSound(null, sp.blockPosition(), SoundEvents.BONE_MEAL_USE, SoundSource.PLAYERS, 0.85F, 1.05F);
                    sp.sendOverlayMessage(Component.translatable(
                            "msg.earth_geography.agronomy_applied",
                            res.hydratedFarmland(),
                            res.grownCrops(),
                            d.fertilityPct()
                    ).withStyle(ChatFormatting.GREEN));
                } else {
                    EarthGeographyApi.SoilClass soil = EarthGeographyApi.SoilClass.bySlug(d.soilSlug());
                    sp.sendOverlayMessage(Component.translatable(
                            "tooltip.earth_geography.soil_summary",
                            Component.translatable(soil.translationKey()),
                            d.fertilityPct(),
                            d.humidityPct()
                    ).withStyle(ChatFormatting.GREEN));
                }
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
            out.accept(Component.translatable("tooltip.earth_geography.soil_agronomy_use").withStyle(ChatFormatting.DARK_GREEN));
        }
    }

    public static final class GeologicalReportItem extends Item {
        public GeologicalReportItem(Properties props) {
            super(props);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
                GeoComponents.SurveyReportData d = stack.getOrDefault(EarthGeography.REPORT_DATA.get(), GeoComponents.SurveyReportData.EMPTY);
                if (!d.filled()) {
                    EarthGeographyApi.StrataProfile p = EarthGeographyApi.sampleStrata(sl, sp.blockPosition(), 24);
                    int idx = (int) Math.round(p.tectonicResonance() * 100.0D);
                    GeoSurveyYieldHandler.grantProspectLock(sp, 900, Math.max(idx, 60));
                    sp.sendOverlayMessage(Component.translatable(
                            "msg.earth_geography.report_read",
                            sp.blockPosition().getX(),
                            sp.blockPosition().getZ(),
                            Component.translatable(p.lithology().translationKey()),
                            p.detectedLodeId().isEmpty() ? Component.translatable("msg.earth_geography.no_lode_nearby") : Component.literal(p.detectedLodeId()),
                            idx
                    ).withStyle(ChatFormatting.GOLD));
                } else {
                    EarthGeographyApi.LithologyProvince lith = EarthGeographyApi.LithologyProvince.bySlug(d.primarySlug());
                    GeoSurveyYieldHandler.grantProspectLock(sp, 1200, Math.max(d.metricPct(), 80));
                    if (GeoSurveyFeedback.isWithinChartedRadius(sp.blockPosition().getX(), sp.blockPosition().getZ(), d.x(), d.z(), 128)) {
                        GeoSurveyYieldHandler.spawnGuideRay(sl, sp.getX(), sp.getEyeY() - 0.15D, sp.getZ(), new BlockPos(d.x(), sp.blockPosition().getY(), d.z()), true);
                    }
                    sp.sendOverlayMessage(Component.translatable(
                            "msg.earth_geography.report_read",
                            d.x(),
                            d.z(),
                            Component.translatable(lith.translationKey()),
                            d.secondaryLabel().isEmpty() ? Component.translatable("msg.earth_geography.no_lode_nearby") : Component.literal(d.secondaryLabel()),
                            d.metricPct()
                    ).withStyle(ChatFormatting.GOLD));
                }
                sp.getCooldowns().addCooldown(stack, 20);
                sl.playSound(null, sp.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.7F, 1.0F);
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
                        d.secondaryLabel().isEmpty() ? "-" : d.secondaryLabel(), d.metricPct()).withStyle(ChatFormatting.GOLD));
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
            if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
                GeoComponents.SurveyReportData d = stack.getOrDefault(EarthGeography.REPORT_DATA.get(), GeoComponents.SurveyReportData.EMPTY);
                EarthGeographyApi.ClimateZone climate;
                EarthGeographyApi.SoilClass soil;
                int fertPct;
                if (d.filled()) {
                    climate = EarthGeographyApi.ClimateZone.bySlug(d.primarySlug());
                    soil = EarthGeographyApi.SoilClass.bySlug(d.secondaryLabel());
                    fertPct = d.metricPct();
                } else {
                    EarthGeographyApi.EnvironmentSnapshot env = EarthGeographyApi.sampleEnvironment(sl, sp.blockPosition());
                    climate = env.climateZone();
                    soil = env.soilClass();
                    fertPct = (int) Math.round(env.soilFertility() * 100.0D);
                }

                GeoSurveyYieldHandler.AgronomyResult res = GeoSurveyYieldHandler.applyHydroAgronomy(
                        sl, sp.blockPosition(), fertPct, d.filled());
                if (res.appliedAny()) {
                    sp.getCooldowns().addCooldown(stack, 120);
                    sl.playSound(null, sp.blockPosition(), SoundEvents.BONE_MEAL_USE, SoundSource.PLAYERS, 0.85F, 1.15F);
                    sp.sendOverlayMessage(Component.translatable(
                            "msg.earth_geography.agronomy_applied",
                            res.hydratedFarmland(),
                            res.grownCrops(),
                            fertPct
                    ).withStyle(ChatFormatting.GREEN));
                } else {
                    String crops = GeoMath.recommendedCrops(climate, fertPct / 100.0D);
                    sp.sendOverlayMessage(Component.translatable(
                            "msg.earth_geography.atlas_read",
                            Component.translatable(climate.translationKey()),
                            Component.translatable(soil.translationKey()),
                            fertPct,
                            crops
                    ).withStyle(ChatFormatting.GREEN));
                    sl.playSound(null, sp.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.7F, 1.1F);
                }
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
            if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
                ItemStack other = hand == InteractionHand.MAIN_HAND ? sp.getOffhandItem() : sp.getMainHandItem();
                if (other.isEmpty() || !(other.getItem() instanceof BlockItem blockItem)) {
                    sp.sendOverlayMessage(Component.translatable("msg.earth_geography.specimen_empty").withStyle(ChatFormatting.YELLOW));
                    return InteractionResult.FAIL;
                }
                Identifier blockId = BuiltInRegistries.BLOCK.getKey(blockItem.getBlock());
                Optional<GeologyQueryApi.GeologySample> sample = EarthCoreApi.geology().describe(blockId);
                if (sample.isPresent()) {
                    GeologyQueryApi.GeologySample s = sample.get();
                    String tierKey = GeoSurveyFeedback.toolTierHintForOre(blockId.getPath() + "_" + s.mineralFamily());
                    sl.sendParticles(ParticleTypes.WAX_ON, sp.getX(), sp.getY() + 1.2D, sp.getZ(), 6, 0.25D, 0.15D, 0.25D, 0.02D);
                    sp.sendOverlayMessage(Component.translatable(
                            "msg.earth_geography.specimen_identified_compact",
                            blockItem.getBlock().getName(),
                            s.miningStage(),
                            s.mineralFamily().isEmpty() ? "-" : s.mineralFamily(),
                            Component.translatable(tierKey)
                    ).withStyle(ChatFormatting.GOLD));
                } else {
                    sp.sendOverlayMessage(Component.translatable(
                            "msg.earth_geography.specimen_generic",
                            blockId.getPath()
                    ).withStyle(ChatFormatting.GRAY));
                }
                sl.playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.5F, 1.3F);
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
                    || GeoSurveyYieldHandler.isRealOreOrDeposit(state)
                    || EarthCoreApi.geology().inspect(level, pos).isPresent();

            if (!validGround) {
                if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                    sp.sendOverlayMessage(Component.translatable("msg.earth_geography.seismic_invalid").withStyle(ChatFormatting.RED));
                }
                return InteractionResult.FAIL;
            }

            if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
                EarthGeographyApi.SeismicSurveyReport report = EarthGeographyApi.runSeismicSurvey(sl, pos, 64);
                List<GeoSurveyYieldHandler.OreHit> localOres = GeoSurveyYieldHandler.findSubsurfaceOres(sl, pos, 10, 3);

                BlockPos recordTarget = report.detected()
                        ? report.targetPos()
                        : (!localOres.isEmpty() ? localOres.getFirst().pos() : pos);
                String recordLode = report.detected()
                        ? report.primaryLodeId()
                        : (!localOres.isEmpty() ? BuiltInRegistries.BLOCK.getKey(localOres.getFirst().block()).getPath() : "");
                int anomalyPct = Math.max(report.anomalyStrengthPct(), localOres.isEmpty() ? 0 : 75);

                ItemStack strip = new ItemStack(EarthGeography.SEISMIC_PROFILE_STRIP.get());
                strip.set(EarthGeography.SEISMIC_PROFILE_DATA.get(), new GeoComponents.SeismicProfileData(
                        true,
                        pos.getX(), pos.getY(), pos.getZ(),
                        recordTarget.getX(), recordTarget.getY(), recordTarget.getZ(),
                        report.morphology().slug(),
                        recordLode,
                        report.companionForecast(),
                        Math.max(report.estimatedReserve(), localOres.size() * 12),
                        anomalyPct
                ));
                if (!sp.getInventory().add(strip)) {
                    sp.drop(strip, false);
                }

                ItemStack thumper = ctx.getItemInHand();
                EquipmentSlot slot = ctx.getHand() == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
                damageAndCooldown(sp, thumper, slot, 1, 40);

                // Ground shockwave ring
                for (int i = 0; i < 12; i++) {
                    double angle = (Math.PI * 2.0D * i) / 12.0D;
                    sl.sendParticles(ParticleTypes.CRIT,
                            pos.getX() + 0.5D + Math.cos(angle) * 1.4D,
                            pos.getY() + 1.05D,
                            pos.getZ() + 0.5D + Math.sin(angle) * 1.4D,
                            1, 0.05D, 0.05D, 0.05D, 0.03D);
                }

                // Vertical ping columns above local subsurface ores
                for (GeoSurveyYieldHandler.OreHit hit : localOres) {
                    sl.sendParticles(ParticleTypes.WAX_ON,
                            hit.pos().getX() + 0.5D,
                            Math.max(pos.getY() + 1.2D, hit.pos().getY() + 1.2D),
                            hit.pos().getZ() + 0.5D,
                            6, 0.15D, 0.45D, 0.15D, 0.02D);
                }

                if (report.detected()) {
                    String bearing = GeoMath.cardinalBearing(
                            report.targetPos().getX() - pos.getX(),
                            report.targetPos().getZ() - pos.getZ());
                    String tierKey = GeoSurveyFeedback.toolTierHintForOre(report.primaryLodeId());
                    GeoSurveyYieldHandler.spawnGuideRay(sl, pos.getX() + 0.5D, pos.getY() + 1.2D, pos.getZ() + 0.5D, report.targetPos(), true);
                    GeoSurveyYieldHandler.grantProspectLock(sp, 1200, Math.max(anomalyPct, 80));
                    sp.addEffect(new MobEffectInstance(MobEffects.HASTE, 160, 0, false, false, true));
                    sp.sendOverlayMessage(Component.translatable(
                            "msg.earth_geography.seismic_hit_compact",
                            report.primaryLodeId(),
                            bearing,
                            report.horizontalDistance(),
                            GeoSurveyFeedback.formatSignedDelta(report.depthDelta()),
                            Component.translatable(tierKey)
                    ).withStyle(ChatFormatting.GOLD));
                } else if (!localOres.isEmpty()) {
                    GeoSurveyYieldHandler.OreHit primary = localOres.getFirst();
                    String bearing = GeoMath.cardinalBearing(
                            primary.pos().getX() - pos.getX(),
                            primary.pos().getZ() - pos.getZ());
                    String path = BuiltInRegistries.BLOCK.getKey(primary.block()).getPath();
                    String tierKey = GeoSurveyFeedback.toolTierHintForOre(path);
                    GeoSurveyYieldHandler.spawnGuideRay(sl, pos.getX() + 0.5D, pos.getY() + 1.2D, pos.getZ() + 0.5D, primary.pos(), true);
                    GeoSurveyYieldHandler.grantProspectLock(sp, 1200, 75);
                    sp.addEffect(new MobEffectInstance(MobEffects.HASTE, 160, 0, false, false, true));
                    sp.sendOverlayMessage(Component.translatable(
                            "msg.earth_geography.seismic_ore_compact",
                            primary.block().getName(),
                            bearing,
                            Math.round(primary.distance()),
                            GeoSurveyFeedback.formatSignedDelta(primary.pos().getY() - pos.getY()),
                            localOres.size(),
                            Component.translatable(tierKey)
                    ).withStyle(ChatFormatting.GOLD));
                } else {
                    sp.sendOverlayMessage(Component.translatable(
                            "msg.earth_geography.seismic_none",
                            Component.translatable(report.lithology().translationKey()),
                            report.anomalyStrengthPct()
                    ).withStyle(ChatFormatting.AQUA));
                }
                sl.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.55F, 0.55F);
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
            if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
                GeoComponents.SeismicProfileData d = stack.getOrDefault(EarthGeography.SEISMIC_PROFILE_DATA.get(), GeoComponents.SeismicProfileData.EMPTY);
                if (!d.recorded()) {
                    sp.sendOverlayMessage(Component.translatable("tooltip.earth_geography.sample_empty").withStyle(ChatFormatting.GRAY));
                    return InteractionResult.PASS;
                }
                EarthGeographyApi.LodeMorphology morph = EarthGeographyApi.LodeMorphology.bySlug(d.morphologySlug());
                if (GeoSurveyFeedback.isWithinChartedRadius(sp.blockPosition().getX(), sp.blockPosition().getZ(), d.targetX(), d.targetZ(), 128)) {
                    GeoSurveyYieldHandler.spawnGuideRay(sl, sp.getX(), sp.getEyeY() - 0.15D, sp.getZ(), new BlockPos(d.targetX(), d.targetY(), d.targetZ()), false);
                }
                sp.sendOverlayMessage(Component.translatable(
                        "msg.earth_geography.seismic_strip_compact",
                        d.lodeId().isEmpty() ? Component.translatable("msg.earth_geography.no_lode_nearby") : Component.literal(d.lodeId()),
                        Component.translatable(morph.translationKey()),
                        d.targetX(), d.targetY(), d.targetZ(),
                        d.anomalyPct()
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
                        d.lodeId().isEmpty() ? "-" : d.lodeId(),
                        Component.translatable(morph.translationKey()),
                        d.anomalyPct(),
                        d.companionForecast().isEmpty() ? "-" : d.companionForecast()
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
            if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
                GeoComponents.SeismicProfileData d = stack.getOrDefault(EarthGeography.SEISMIC_PROFILE_DATA.get(), GeoComponents.SeismicProfileData.EMPTY);
                if (!d.recorded()) {
                    EarthGeographyApi.SeismicSurveyReport live = EarthGeographyApi.runSeismicSurvey(sl, sp.blockPosition(), 64);
                    GeoSurveyYieldHandler.grantProspectLock(sp, 1200, Math.max(live.anomalyStrengthPct(), 70));
                    if (live.detected()) {
                        GeoSurveyYieldHandler.spawnGuideRay(sl, sp.getX(), sp.getEyeY() - 0.15D, sp.getZ(), live.targetPos(), true);
                    }
                    sp.sendOverlayMessage(Component.translatable(
                            "msg.earth_geography.prospect_map_compact",
                            live.primaryLodeId().isEmpty() ? Component.translatable("msg.earth_geography.no_lode_nearby") : Component.literal(live.primaryLodeId()),
                            live.targetPos().getX(), live.targetPos().getY(), live.targetPos().getZ(),
                            live.estimatedReserve()
                    ).withStyle(ChatFormatting.GOLD));
                } else {
                    GeoSurveyYieldHandler.grantProspectLock(sp, 1200, Math.max(d.anomalyPct(), 85));
                    if (GeoSurveyFeedback.isWithinChartedRadius(sp.blockPosition().getX(), sp.blockPosition().getZ(), d.targetX(), d.targetZ(), 128)) {
                        GeoSurveyYieldHandler.spawnGuideRay(sl, sp.getX(), sp.getEyeY() - 0.15D, sp.getZ(), new BlockPos(d.targetX(), d.targetY(), d.targetZ()), true);
                    }
                    sp.sendOverlayMessage(Component.translatable(
                            "msg.earth_geography.prospect_map_compact",
                            d.lodeId().isEmpty() ? Component.translatable("msg.earth_geography.no_lode_nearby") : Component.literal(d.lodeId()),
                            d.targetX(), d.targetY(), d.targetZ(),
                            d.reserve()
                    ).withStyle(ChatFormatting.GOLD));
                }
                GeoNetworking.sendRadarScan(sp);
                sp.getCooldowns().addCooldown(stack, 20);
                sl.playSound(null, sp.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.7F, 0.95F);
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
                        d.lodeId().isEmpty() ? "-" : d.lodeId(),
                        Component.translatable(morph.translationKey()),
                        d.targetX(), d.targetY(), d.targetZ(),
                        d.companionForecast().isEmpty() ? "-" : d.companionForecast(),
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
            if (player == null) {
                return InteractionResult.PASS;
            }
            if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
                BlockPos pos = ctx.getClickedPos();
                BlockState state = sl.getBlockState(pos);
                ItemStack hammer = ctx.getItemInHand();
                EquipmentSlot slot = ctx.getHand() == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;

                if (state.getBlock() instanceof com.xxsx.earth.core.DepositBlock db) {
                    com.xxsx.earth.core.DepositSpec spec = db.spec();
                    int reserve = spec.defaultReserve();
                    int init = spec.defaultReserve();
                    if (sl.getBlockEntity(pos) instanceof com.xxsx.earth.core.DepositBlockEntity dbe) {
                        reserve = dbe.reserve();
                        init = dbe.initialReserve();
                    }
                    String tierKey = GeoSurveyFeedback.toolTierHintForOre(spec.id() + "_" + spec.mineralFamily());
                    GeoSurveyYieldHandler.grantProspectLock(sp, 900, Math.min(100, (int) Math.round(spec.gradeFactor() * 75.0D)));
                    sp.addEffect(new MobEffectInstance(MobEffects.HASTE, 120, 0, false, false, true));
                    sl.sendParticles(ParticleTypes.WAX_ON, pos.getX() + 0.5D, pos.getY() + 0.8D, pos.getZ() + 0.5D, 10, 0.3D, 0.25D, 0.3D, 0.03D);
                    sp.sendOverlayMessage(Component.translatable(
                            "msg.earth_geography.hammer_deposit_compact",
                            db.getName(),
                            reserve,
                            init,
                            String.format(Locale.ROOT, "%.2f", spec.gradeFactor()),
                            Component.translatable(tierKey)
                    ).withStyle(ChatFormatting.GOLD));

                    ItemStack sample = new ItemStack(EarthGeography.CORE_SAMPLE.get());
                    EarthGeographyApi.EnvironmentSnapshot env = EarthGeographyApi.sampleEnvironment(sl, pos);
                    sample.set(EarthGeography.CORE_SAMPLE_DATA.get(), new GeoComponents.CoreSampleData(
                            true, pos.getX(), pos.getY(), pos.getZ(), 1,
                            env.lithology().slug(),
                            db.spec().mineralFamily(),
                            db.spec().id(),
                            reserve,
                            (int) Math.round(env.tectonicResonance() * 100.0D)
                    ));
                    if (!sp.getInventory().add(sample)) {
                        sp.drop(sample, false);
                    }
                    damageAndCooldown(sp, hammer, slot, 1, 20);
                    sl.playSound(null, pos, SoundEvents.STONE_HIT, SoundSource.PLAYERS, 0.9F, 1.15F);
                } else if (GeoSurveyYieldHandler.isRealOreOrDeposit(state)) {
                    String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
                    String tierKey = GeoSurveyFeedback.toolTierHintForOre(path);
                    GeoSurveyYieldHandler.grantProspectLock(sp, 900, 75);
                    sp.addEffect(new MobEffectInstance(MobEffects.HASTE, 120, 0, false, false, true));
                    sl.sendParticles(ParticleTypes.WAX_ON, pos.getX() + 0.5D, pos.getY() + 0.8D, pos.getZ() + 0.5D, 8, 0.25D, 0.2D, 0.25D, 0.02D);
                    sp.sendOverlayMessage(Component.translatable(
                            "msg.earth_geography.hammer_ore_assay",
                            state.getBlock().getName(),
                            Component.translatable(tierKey)
                    ).withStyle(ChatFormatting.GOLD));
                    damageAndCooldown(sp, hammer, slot, 1, 12);
                    sl.playSound(null, pos, SoundEvents.STONE_HIT, SoundSource.PLAYERS, 0.85F, 1.2F);
                } else {
                    EarthGeographyApi.EnvironmentSnapshot snap = EarthGeographyApi.sampleEnvironment(sl, pos);
                    var nearest = EarthCoreApi.geology().findNearestDeposit(sl, pos, 32);
                    if (nearest.isPresent()) {
                        var info = nearest.get();
                        int dist = (int) Math.round(Math.sqrt(info.center().distSqr(pos)));
                        GeoSurveyYieldHandler.spawnGuideRay(sl, pos.getX() + 0.5D, pos.getY() + 1.05D, pos.getZ() + 0.5D, info.center(), true);
                        GeoSurveyYieldHandler.grantProspectLock(sp, 600, 60);
                        sp.sendOverlayMessage(Component.translatable(
                                "msg.earth_geography.hammer_rock_hint",
                                Component.translatable(snap.lithology().translationKey()),
                                dist, GeoSurveyFeedback.formatSignedDelta(info.center().getY() - pos.getY())
                        ).withStyle(ChatFormatting.AQUA));
                    } else {
                        Optional<GeoSurveyYieldHandler.OreHit> ore = GeoSurveyYieldHandler.findNearestRealOre(sl, pos, 12, 16);
                        if (ore.isPresent()) {
                            GeoSurveyYieldHandler.OreHit hit = ore.get();
                            GeoSurveyYieldHandler.spawnGuideRay(sl, pos.getX() + 0.5D, pos.getY() + 1.05D, pos.getZ() + 0.5D, hit.pos(), true);
                            GeoSurveyYieldHandler.grantProspectLock(sp, 600, 60);
                            sp.sendOverlayMessage(Component.translatable(
                                    "msg.earth_geography.hammer_rock_hint",
                                    Component.translatable(snap.lithology().translationKey()),
                                    Math.round(hit.distance()), GeoSurveyFeedback.formatSignedDelta(hit.pos().getY() - pos.getY())
                            ).withStyle(ChatFormatting.AQUA));
                        } else {
                            sl.sendParticles(ParticleTypes.CRIT, pos.getX() + 0.5D, pos.getY() + 1.05D, pos.getZ() + 0.5D, 5, 0.2D, 0.1D, 0.2D, 0.02D);
                            sp.sendOverlayMessage(Component.translatable(
                                    "msg.earth_geography.hammer_rock_plain",
                                    Component.translatable(snap.lithology().translationKey())
                            ).withStyle(ChatFormatting.GRAY));
                        }
                    }
                    damageAndCooldown(sp, hammer, slot, 1, 10);
                    sl.playSound(null, pos, SoundEvents.STONE_HIT, SoundSource.PLAYERS, 0.7F, 0.95F);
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
            if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
                GeoSurveyYieldHandler.grantProspectLock(sp, 900, 75);
                GeoNetworking.sendRadarScan(sp);
                EquipmentSlot slot = hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
                damageAndCooldown(sp, stack, slot, 1, 20);
                sl.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getEyeY(), sp.getZ(), 8, 0.35D, 0.15D, 0.35D, 0.02D);
                sl.playSound(null, sp.blockPosition(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.PLAYERS, 0.7F, 1.15F);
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
