package com.xxsx.earth.geography;

import com.xxsx.earth.core.DepositBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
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
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

/**
 * Connects field prospecting instruments and drafted charts to real, verifiable world feedback:
 * 1) 3D world-space directional ore-vein guide rays & subsurface ping markers.
 * 2) Precision Mining Yield Bonus when mining real ores/deposits under an active Prospecting Lock
 *    or within range of a drafted Geological Report / Mineral Prospect Map.
 * 3) Hydro-Agronomy Conditioning when applying sampled soil data / Climate Atlas Scrolls to farmland & crops.
 */
public final class GeoSurveyYieldHandler {
    public static final String NBT_PROSPECT_UNTIL = "earth_geo_prospect_until";
    public static final String NBT_PROSPECT_GRADE = "earth_geo_prospect_grade";
    public static final int CHARTED_RADIUS_BLOCKS = 96;

    public record OreHit(BlockPos pos, Block block, double distance) {
    }

    public record AgronomyResult(int hydratedFarmland, int grownCrops) {
        public boolean appliedAny() {
            return hydratedFarmland > 0 || grownCrops > 0;
        }
    }

    private GeoSurveyYieldHandler() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(GeoSurveyYieldHandler::onBlockDrops);
    }

    public static void grantProspectLock(ServerPlayer sp, int durationTicks, int gradePct) {
        long until = sp.level().getGameTime() + Math.max(200, durationTicks);
        int clampedGrade = Math.max(40, Math.min(100, gradePct));
        long prevUntil = sp.getPersistentData().getLongOr(NBT_PROSPECT_UNTIL, 0L);
        int prevGrade = sp.getPersistentData().getIntOr(NBT_PROSPECT_GRADE, 0);
        sp.getPersistentData().putLong(NBT_PROSPECT_UNTIL, Math.max(prevUntil, until));
        sp.getPersistentData().putInt(NBT_PROSPECT_GRADE, Math.max(prevGrade, clampedGrade));
    }

    public static boolean hasActiveProspectLock(ServerPlayer sp, long now) {
        return sp.getPersistentData().getLongOr(NBT_PROSPECT_UNTIL, 0L) >= now;
    }

    public static int activeProspectGrade(ServerPlayer sp) {
        return sp.getPersistentData().getIntOr(NBT_PROSPECT_GRADE, 50);
    }

    public static boolean hasChartedDocumentInRange(ServerPlayer sp, BlockPos pos) {
        int px = pos.getX();
        int pz = pos.getZ();
        for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
            ItemStack st = sp.getInventory().getItem(i);
            if (st.isEmpty()) {
                continue;
            }
            if (st.is(EarthGeography.GEOLOGICAL_REPORT.get())) {
                GeoComponents.SurveyReportData d = st.getOrDefault(
                        EarthGeography.REPORT_DATA.get(), GeoComponents.SurveyReportData.EMPTY);
                if (d.filled() && GeoSurveyFeedback.isWithinChartedRadius(px, pz, d.x(), d.z(), CHARTED_RADIUS_BLOCKS)) {
                    return true;
                }
            } else if (st.is(EarthGeography.MINERAL_PROSPECT_MAP.get())) {
                GeoComponents.SeismicProfileData d = st.getOrDefault(
                        EarthGeography.SEISMIC_PROFILE_DATA.get(), GeoComponents.SeismicProfileData.EMPTY);
                if (d.recorded() && (GeoSurveyFeedback.isWithinChartedRadius(px, pz, d.targetX(), d.targetZ(), CHARTED_RADIUS_BLOCKS)
                        || GeoSurveyFeedback.isWithinChartedRadius(px, pz, d.originX(), d.originZ(), CHARTED_RADIUS_BLOCKS))) {
                    return true;
                }
            }
        }
        return false;
    }

    public static void spawnGuideRay(ServerLevel sl, double ox, double oy, double oz, BlockPos target, boolean highlightEnd) {
        List<GeoSurveyFeedback.RayPoint> pts = GeoSurveyFeedback.computeGuideRayPoints(
                ox, oy, oz,
                target.getX() + 0.5D, target.getY() + 0.5D, target.getZ() + 0.5D,
                11.0D, 14
        );
        for (int i = 0; i < pts.size(); i++) {
            GeoSurveyFeedback.RayPoint pt = pts.get(i);
            sl.sendParticles(ParticleTypes.END_ROD, pt.x(), pt.y(), pt.z(), 1, 0.02D, 0.02D, 0.02D, 0.0D);
            if (highlightEnd && i >= pts.size() - 2) {
                sl.sendParticles(ParticleTypes.WAX_ON, pt.x(), pt.y(), pt.z(), 2, 0.08D, 0.08D, 0.08D, 0.01D);
            }
        }
    }

    public static boolean isRealOreOrDeposit(BlockState state) {
        if (state.getBlock() instanceof DepositBlock db) {
            return !db.spec().alterationHalo();
        }
        return state.is(BlockTags.COAL_ORES)
                || state.is(BlockTags.COPPER_ORES)
                || state.is(BlockTags.IRON_ORES)
                || state.is(BlockTags.GOLD_ORES)
                || state.is(BlockTags.LAPIS_ORES)
                || state.is(BlockTags.REDSTONE_ORES)
                || state.is(BlockTags.DIAMOND_ORES)
                || state.is(BlockTags.EMERALD_ORES);
    }

    public static Optional<OreHit> findNearestRealOre(ServerLevel sl, BlockPos origin, int radius, int maxDepthDown) {
        BlockPos bestPos = null;
        Block bestBlock = null;
        double bestDistSq = Double.MAX_VALUE;
        int minY = Math.max(sl.getMinY() + 1, origin.getY() - maxDepthDown);
        int maxY = Math.min(sl.getMaxY() - 1, origin.getY() + Math.min(radius, 8));
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius) {
                    continue;
                }
                for (int y = maxY; y >= minY; y--) {
                    BlockPos q = new BlockPos(origin.getX() + dx, y, origin.getZ() + dz);
                    BlockState bs = sl.getBlockState(q);
                    if (isRealOreOrDeposit(bs)) {
                        double dSq = q.distSqr(origin);
                        if (dSq < bestDistSq) {
                            bestDistSq = dSq;
                            bestPos = q;
                            bestBlock = bs.getBlock();
                        }
                    }
                }
            }
        }
        if (bestPos == null || bestBlock == null) {
            return Optional.empty();
        }
        return Optional.of(new OreHit(bestPos, bestBlock, Math.sqrt(bestDistSq)));
    }

    public static List<OreHit> findSubsurfaceOres(ServerLevel sl, BlockPos origin, int radius, int maxCount) {
        List<OreHit> hits = new ArrayList<>();
        int minY = Math.max(sl.getMinY() + 1, origin.getY() - 14);
        int maxY = Math.min(sl.getMaxY() - 1, origin.getY() + 4);
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius) {
                    continue;
                }
                for (int y = maxY; y >= minY; y--) {
                    BlockPos q = new BlockPos(origin.getX() + dx, y, origin.getZ() + dz);
                    BlockState bs = sl.getBlockState(q);
                    if (isRealOreOrDeposit(bs)) {
                        boolean tooClose = false;
                        for (OreHit existing : hits) {
                            if (existing.pos().distSqr(q) < 9.0D) {
                                tooClose = true;
                                break;
                            }
                        }
                        if (!tooClose) {
                            hits.add(new OreHit(q, bs.getBlock(), Math.sqrt(q.distSqr(origin))));
                        }
                    }
                }
            }
        }
        hits.sort((a, b) -> Double.compare(a.distance(), b.distance()));
        return hits.size() > maxCount ? hits.subList(0, maxCount) : hits;
    }

    public static AgronomyResult applyHydroAgronomy(
            ServerLevel sl,
            BlockPos center,
            int fertilityPct,
            boolean isDraftedAtlas
    ) {
        int maxCrops = GeoSurveyFeedback.computeAgronomyTargets(fertilityPct, isDraftedAtlas);
        int hydrated = 0;
        int grown = 0;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos q = center.offset(dx, dy, dz);
                    BlockState st = sl.getBlockState(q);
                    if (st.getBlock() instanceof FarmlandBlock && st.getValue(FarmlandBlock.MOISTURE) < FarmlandBlock.MAX_MOISTURE) {
                        sl.setBlock(q, st.setValue(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE), Block.UPDATE_CLIENTS);
                        sl.sendParticles(ParticleTypes.SPLASH, q.getX() + 0.5D, q.getY() + 1.05D, q.getZ() + 0.5D, 5, 0.25D, 0.08D, 0.25D, 0.02D);
                        hydrated++;
                    } else if (grown < maxCrops && st.getBlock() instanceof CropBlock crop && !crop.isMaxAge(st)) {
                        crop.growCrops(sl, q, st);
                        sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, q.getX() + 0.5D, q.getY() + 0.65D, q.getZ() + 0.5D, 4, 0.22D, 0.18D, 0.22D, 0.01D);
                        grown++;
                    }
                }
            }
        }
        return new AgronomyResult(hydrated, grown);
    }

    private static void onBlockDrops(BlockDropsEvent event) {
        if (event.isCanceled()) {
            return;
        }
        if (!(event.getBreaker() instanceof ServerPlayer sp) || sp.isCreative()) {
            return;
        }
        ServerLevel sl = event.getLevel();
        BlockState state = event.getState();
        if (!isRealOreOrDeposit(state)) {
            return;
        }
        // Exploit guard: require actual drops (proper tool tier) and skip Silk Touch ore-block self-drops
        if (event.getDrops().isEmpty()) {
            return;
        }
        Item selfBlockItem = state.getBlock().asItem();
        if (selfBlockItem != Items.AIR) {
            for (ItemEntity existing : event.getDrops()) {
                if (existing.getItem().is(selfBlockItem)) {
                    return;
                }
            }
        }

        BlockPos pos = event.getPos();
        long now = sl.getGameTime();
        boolean hasLock = hasActiveProspectLock(sp, now);
        boolean inCharted = hasChartedDocumentInRange(sp, pos);
        if (!hasLock && !inCharted) {
            return;
        }

        String blockPath = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        if (state.getBlock() instanceof DepositBlock db) {
            blockPath = blockPath + "_" + db.spec().mineralFamily();
        }
        int grade = hasLock ? activeProspectGrade(sp) : 65;
        GeoSurveyFeedback.MiningYieldBonus bonus = GeoSurveyFeedback.computeMiningBonusYield(
                blockPath, hasLock, inCharted, grade);
        if (!bonus.hasBonus()) {
            return;
        }

        Item bonusItem = BuiltInRegistries.ITEM.getValue(Identifier.parse(bonus.bonusItemId()));
        if (bonusItem == Items.AIR) {
            return;
        }
        ItemStack drop = new ItemStack(bonusItem, bonus.count());
        ItemEntity entity = new ItemEntity(sl, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, drop);
        entity.setDefaultPickUpDelay();
        event.getDrops().add(entity);

        sl.sendParticles(ParticleTypes.WAX_ON, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 8, 0.25D, 0.25D, 0.25D, 0.02D);
        sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5D, pos.getY() + 0.65D, pos.getZ() + 0.5D, 4, 0.2D, 0.2D, 0.2D, 0.01D);
        sl.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.45F, 1.35F);
        sp.sendOverlayMessage(Component.translatable(
                "msg.earth_geography.precision_yield",
                drop.getHoverName(),
                bonus.count()
        ).withStyle(ChatFormatting.GOLD));
    }
}
