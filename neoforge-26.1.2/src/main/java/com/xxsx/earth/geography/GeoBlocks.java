package com.xxsx.earth.geography;

import net.minecraft.util.Mth;
import net.minecraft.world.inventory.AbstractContainerMenu;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Functional world blocks for Earth: Geography (no magic progress-bar boxes; real field stations & drafting).
 */
public final class GeoBlocks {
    private GeoBlocks() {
    }

    public static final class SurveyTableBlock extends BaseEntityBlock {
        public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
        public static final MapCodec<SurveyTableBlock> CODEC = simpleCodec(SurveyTableBlock::new);

        public SurveyTableBlock(Properties props) {
            super(props);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected MapCodec<? extends BaseEntityBlock> codec() {
            return CODEC;
        }

        @Override
        protected RenderShape getRenderShape(BlockState state) {
            return RenderShape.MODEL;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new GeoBlockEntities.SurveyTableBlockEntity(pos, state);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                BlockEntity be = level.getBlockEntity(pos);
                if (be instanceof MenuProvider provider) {
                    sp.openMenu(provider, pos);
                }
            }
            return InteractionResult.SUCCESS;
        }
    
        private static final VoxelShape TABLE_SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 14.0D, 16.0D);

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return TABLE_SHAPE;
        }

        @Override
        protected boolean hasAnalogOutputSignal(BlockState state) { return true; }

        @Override
        protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
            return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
        }
    }

    public static final class WeatherStationBlock extends BaseEntityBlock {
        public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
        public static final MapCodec<WeatherStationBlock> CODEC = simpleCodec(WeatherStationBlock::new);
        private static final VoxelShape SHAPE = Block.box(2.0D, 0.0D, 2.0D, 14.0D, 16.0D, 14.0D);

        public WeatherStationBlock(Properties props) {
            super(props);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected MapCodec<? extends BaseEntityBlock> codec() {
            return CODEC;
        }

        @Override
        protected RenderShape getRenderShape(BlockState state) {
            return RenderShape.MODEL;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return SHAPE;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new GeoBlockEntities.WeatherStationBlockEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return level.isClientSide() ? null : createTickerHelper(type, EarthGeography.WEATHER_STATION_BE.get(),
                    GeoBlockEntities.WeatherStationBlockEntity::serverTick);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide() && player instanceof ServerPlayer sp
                    && level.getBlockEntity(pos) instanceof GeoBlockEntities.WeatherStationBlockEntity station) {
                station.reportTo(sp);
            }
            return InteractionResult.SUCCESS;
        }
    
        @Override
        protected boolean hasAnalogOutputSignal(BlockState state) { return true; }

        @Override
        protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
            if (level.getBlockEntity(pos) instanceof GeoBlockEntities.WeatherStationBlockEntity ws) {
                return Mth.clamp((int) Math.round(ws.getWindSpeed() * 1.2D), 1, 15);
            }
            return 0;
        }
    }

    public static final class SurveyBeaconBlock extends BaseEntityBlock {
        public static final MapCodec<SurveyBeaconBlock> CODEC = simpleCodec(SurveyBeaconBlock::new);
        private static final VoxelShape SHAPE = Block.box(4.0D, 0.0D, 4.0D, 12.0D, 16.0D, 12.0D);

        public SurveyBeaconBlock(Properties props) {
            super(props);
        }

        @Override
        protected MapCodec<? extends BaseEntityBlock> codec() {
            return CODEC;
        }

        @Override
        protected RenderShape getRenderShape(BlockState state) {
            return RenderShape.MODEL;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return SHAPE;
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new GeoBlockEntities.SurveyBeaconBlockEntity(pos, state);
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
            if (!level.isClientSide() && player instanceof ServerPlayer sp
                    && level.getBlockEntity(pos) instanceof GeoBlockEntities.SurveyBeaconBlockEntity beacon) {
                if (stack.is(EarthGeography.GEOLOGICAL_COMPASS.get())) {
                    beacon.measureBaselineFor(sp);
                    return InteractionResult.SUCCESS;
                }
            }
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide() && player instanceof ServerPlayer sp
                    && level.getBlockEntity(pos) instanceof GeoBlockEntities.SurveyBeaconBlockEntity beacon) {
                if (sp.isShiftKeyDown() && level instanceof net.minecraft.server.level.ServerLevel sl) {
                    long now = sl.getGameTime();
                    long until = sp.getPersistentData().getLongOr("earth_geo_beacon_sonar_cd", 0L);
                    if (now < until) {
                        long remainSec = Math.max(1L, (until - now + 19L) / 20L);
                        sp.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("msg.earth_geography.sonar_cooldown", remainSec));
                        return InteractionResult.SUCCESS;
                    }
                    sp.getPersistentData().putLong("earth_geo_beacon_sonar_cd", now + 160L);
                    BlockPos foundPos = null;
                    Block foundBlock = null;
                    double bestDist = Double.MAX_VALUE;
                    for (int dy = 1; dy <= 10; dy++) {
                        int r = Math.min(6, 1 + dy / 2);
                        for (int dx = -r; dx <= r; dx++) {
                            for (int dz = -r; dz <= r; dz++) {
                                BlockPos q = pos.offset(dx, -dy, dz);
                                BlockState bs = sl.getBlockState(q);
                                String key = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(bs.getBlock()).getPath();
                                if (GeoSurveyYieldHandler.isRealOreOrDeposit(bs) || key.contains("ore") || key.startsWith("raw_")) {
                                    double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
                                    if (d < bestDist) {
                                        bestDist = d;
                                        foundPos = q;
                                        foundBlock = bs.getBlock();
                                    }
                                }
                            }
                        }
                    }
                    sl.playSound(null, pos, net.minecraft.sounds.SoundEvents.BEACON_ACTIVATE, net.minecraft.sounds.SoundSource.BLOCKS, 0.75F, 1.4F);
                    sl.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.15, pos.getZ() + 0.5, 16, 0.4, 0.3, 0.4, 0.05);
                    if (foundPos != null && foundBlock != null) {
                        String foundPath = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(foundBlock).getPath();
                        String tierKey = GeoSurveyFeedback.toolTierHintForOre(foundPath);
                        GeoSurveyYieldHandler.spawnGuideRay(sl, pos.getX() + 0.5D, pos.getY() + 1.15D, pos.getZ() + 0.5D, foundPos, true);
                        GeoSurveyYieldHandler.grantProspectLock(sp, 1200, 85);
                        sp.sendOverlayMessage(net.minecraft.network.chat.Component.translatable(
                                "msg.earth_geography.beacon_sonar_hit",
                                foundBlock.getName(),
                                pos.getY() - foundPos.getY(),
                                Math.round(bestDist),
                                net.minecraft.network.chat.Component.translatable(tierKey)
                        ).withStyle(net.minecraft.ChatFormatting.GOLD));
                    } else {
                        sp.sendOverlayMessage(net.minecraft.network.chat.Component.translatable(
                                "msg.earth_geography.beacon_sonar_empty"
                        ).withStyle(net.minecraft.ChatFormatting.GRAY));
                    }
                    return InteractionResult.SUCCESS;
                }
                beacon.reportTo(sp);
            }
            return InteractionResult.SUCCESS;
        }
    
        @Override
        protected boolean hasAnalogOutputSignal(BlockState state) { return true; }

        @Override
        protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
            if (level.getBlockEntity(pos) instanceof GeoBlockEntities.SurveyBeaconBlockEntity sb) {
                return sb.hasDetectedLode() ? 15 : 4;
            }
            return 0;
        }
    }

    public static final class CoreSampleRackBlock extends BaseEntityBlock {
        public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
        public static final MapCodec<CoreSampleRackBlock> CODEC = simpleCodec(CoreSampleRackBlock::new);

        public CoreSampleRackBlock(Properties props) {
            super(props);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected MapCodec<? extends BaseEntityBlock> codec() {
            return CODEC;
        }

        @Override
        protected RenderShape getRenderShape(BlockState state) {
            return RenderShape.MODEL;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new GeoBlockEntities.CoreSampleRackBlockEntity(pos, state);
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
            if (stack.is(EarthGeography.CORE_SAMPLE.get()) || stack.is(EarthGeography.SOIL_SAMPLE.get())) {
                if (!level.isClientSide() && player instanceof ServerPlayer sp
                        && level.getBlockEntity(pos) instanceof GeoBlockEntities.CoreSampleRackBlockEntity rack) {
                    rack.storeSpecimen(sp, stack);
                }
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide() && player instanceof ServerPlayer sp
                    && level.getBlockEntity(pos) instanceof GeoBlockEntities.CoreSampleRackBlockEntity rack) {
                if (sp.isShiftKeyDown()) {
                    rack.retrieveLast(sp);
                } else {
                    rack.listSpecimens(sp);
                }
            }
            return InteractionResult.SUCCESS;
        }
    
        private static final VoxelShape RACK_SHAPE = Block.box(1.0D, 0.0D, 2.0D, 15.0D, 15.0D, 14.0D);

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return RACK_SHAPE;
        }

        @Override
        protected boolean hasAnalogOutputSignal(BlockState state) { return true; }

        @Override
        protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
            if (level.getBlockEntity(pos) instanceof GeoBlockEntities.CoreSampleRackBlockEntity rack) {
                return rack.count() == 0 ? 0 : Mth.clamp((int) Math.round((rack.count() / 6.0D) * 15.0D), 1, 15);
            }
            return 0;
        }
    }

    public static final class OutcropMarkerCairnBlock extends BaseEntityBlock {
        public static final MapCodec<OutcropMarkerCairnBlock> CODEC = simpleCodec(OutcropMarkerCairnBlock::new);
        private static final VoxelShape SHAPE = Block.box(2.0D, 0.0D, 2.0D, 14.0D, 14.0D, 14.0D);

        public OutcropMarkerCairnBlock(Properties props) {
            super(props);
        }

        @Override
        protected MapCodec<? extends BaseEntityBlock> codec() {
            return CODEC;
        }

        @Override
        protected RenderShape getRenderShape(BlockState state) {
            return RenderShape.MODEL;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return SHAPE;
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new GeoBlockEntities.OutcropMarkerCairnBlockEntity(pos, state);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide() && player instanceof ServerPlayer sp
                    && level.getBlockEntity(pos) instanceof GeoBlockEntities.OutcropMarkerCairnBlockEntity cairn) {
                if (sp.isShiftKeyDown()) {
                    long now = level.getGameTime();
                    long until = sp.getPersistentData().getLongOr("earth_geo_sonar_cd", 0L);
                    if (now < until) {
                        sp.sendOverlayMessage(net.minecraft.network.chat.Component.translatable(
                                "msg.earth_geography.ability_cooldown", Math.max(1L, (until - now + 19L) / 20L)));
                        return InteractionResult.SUCCESS;
                    }
                    sp.getPersistentData().putLong("earth_geo_sonar_cd", now + 160L);
                    cairn.rescan(level, pos);
                    if (level instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.WAX_ON, pos.getX() + 0.5D, pos.getY() + 0.95D, pos.getZ() + 0.5D, 10, 0.25D, 0.2D, 0.25D, 0.02D);
                    }
                    GeoSurveyYieldHandler.grantProspectLock(sp, 900, 70);
                    sp.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("msg.earth_geography.cairn_refreshed")
                            .withStyle(net.minecraft.ChatFormatting.GREEN));
                    return InteractionResult.SUCCESS;
                }
                cairn.reportTo(sp);
            }
            return InteractionResult.SUCCESS;
        }
    }
}
