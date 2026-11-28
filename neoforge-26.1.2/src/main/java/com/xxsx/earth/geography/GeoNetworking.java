package com.xxsx.earth.geography;

import com.xxsx.earth.core.DepositBlock;
import com.xxsx.earth.core.DepositBlockEntity;
import com.xxsx.earth.core.DepositSpec;
import com.xxsx.earth.core.api.v1.EarthCoreApi;
import com.xxsx.earth.geography.api.EarthGeographyApi;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server <-> Client payloads for Earth: Geography's Dynamic Deposit Locator Map
 * and interactive Field Geology Handbook.
 */
public final class GeoNetworking {
    public static final int MAP_GRID = 25;       // 25 x 25 terrain cells
    public static final int MAP_STEP = 4;        // 4 blocks per cell => 100x100 coverage (radius ~48)
    public static final int SCAN_RADIUS = 48;

    private GeoNetworking() {}

    public record DepositMarker(int x, int y, int z, String label, String family, int reserve, int colorArgb) {
        public static final StreamCodec<ByteBuf, DepositMarker> STREAM_CODEC = new StreamCodec<>() {
            @Override
            public DepositMarker decode(ByteBuf buf) {
                return new DepositMarker(
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.STRING_UTF8.decode(buf),
                        ByteBufCodecs.STRING_UTF8.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.INT.decode(buf)
                );
            }

            @Override
            public void encode(ByteBuf buf, DepositMarker m) {
                ByteBufCodecs.VAR_INT.encode(buf, m.x);
                ByteBufCodecs.VAR_INT.encode(buf, m.y);
                ByteBufCodecs.VAR_INT.encode(buf, m.z);
                ByteBufCodecs.STRING_UTF8.encode(buf, m.label);
                ByteBufCodecs.STRING_UTF8.encode(buf, m.family);
                ByteBufCodecs.VAR_INT.encode(buf, m.reserve);
                ByteBufCodecs.INT.encode(buf, m.colorArgb);
            }
        };
    }

    public record DepositRadarScanPayload(
            int originX,
            int originY,
            int originZ,
            float playerYaw,
            String biomeName,
            int radiusBlocks,
            List<Integer> terrainColors,
            List<DepositMarker> markers
    ) implements CustomPacketPayload {
        public static final Type<DepositRadarScanPayload> TYPE = new Type<>(EarthGeography.id("deposit_radar_scan"));
        public static final StreamCodec<RegistryFriendlyByteBuf, DepositRadarScanPayload> CODEC = new StreamCodec<>() {
            @Override
            public DepositRadarScanPayload decode(RegistryFriendlyByteBuf buf) {
                int ox = ByteBufCodecs.VAR_INT.decode(buf);
                int oy = ByteBufCodecs.VAR_INT.decode(buf);
                int oz = ByteBufCodecs.VAR_INT.decode(buf);
                float yaw = ByteBufCodecs.FLOAT.decode(buf);
                String biome = ByteBufCodecs.STRING_UTF8.decode(buf);
                int rad = ByteBufCodecs.VAR_INT.decode(buf);
                int tcLen = ByteBufCodecs.VAR_INT.decode(buf);
                List<Integer> colors = new ArrayList<>(tcLen);
                for (int i = 0; i < tcLen; i++) colors.add(ByteBufCodecs.INT.decode(buf));
                int mLen = ByteBufCodecs.VAR_INT.decode(buf);
                List<DepositMarker> mk = new ArrayList<>(mLen);
                for (int i = 0; i < mLen; i++) mk.add(DepositMarker.STREAM_CODEC.decode(buf));
                return new DepositRadarScanPayload(ox, oy, oz, yaw, biome, rad, colors, mk);
            }

            @Override
            public void encode(RegistryFriendlyByteBuf buf, DepositRadarScanPayload p) {
                ByteBufCodecs.VAR_INT.encode(buf, p.originX);
                ByteBufCodecs.VAR_INT.encode(buf, p.originY);
                ByteBufCodecs.VAR_INT.encode(buf, p.originZ);
                ByteBufCodecs.FLOAT.encode(buf, p.playerYaw);
                ByteBufCodecs.STRING_UTF8.encode(buf, p.biomeName);
                ByteBufCodecs.VAR_INT.encode(buf, p.radiusBlocks);
                ByteBufCodecs.VAR_INT.encode(buf, p.terrainColors.size());
                for (int c : p.terrainColors) ByteBufCodecs.INT.encode(buf, c);
                ByteBufCodecs.VAR_INT.encode(buf, p.markers.size());
                for (DepositMarker m : p.markers) DepositMarker.STREAM_CODEC.encode(buf, m);
            }
        };

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record FieldHandbookPayload(
            int x,
            int y,
            int z,
            String biomeName,
            String climateKey,
            String lithologyKey,
            float tempCelsius,
            float pressureKpa,
            int humidityPct,
            int nearbyDeposits,
            String nearestSummary
    ) implements CustomPacketPayload {
        public static final Type<FieldHandbookPayload> TYPE = new Type<>(EarthGeography.id("field_handbook"));
        public static final StreamCodec<RegistryFriendlyByteBuf, FieldHandbookPayload> CODEC = new StreamCodec<>() {
            @Override
            public FieldHandbookPayload decode(RegistryFriendlyByteBuf buf) {
                return new FieldHandbookPayload(
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.STRING_UTF8.decode(buf),
                        ByteBufCodecs.STRING_UTF8.decode(buf),
                        ByteBufCodecs.STRING_UTF8.decode(buf),
                        ByteBufCodecs.FLOAT.decode(buf),
                        ByteBufCodecs.FLOAT.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.STRING_UTF8.decode(buf)
                );
            }

            @Override
            public void encode(RegistryFriendlyByteBuf buf, FieldHandbookPayload p) {
                ByteBufCodecs.VAR_INT.encode(buf, p.x);
                ByteBufCodecs.VAR_INT.encode(buf, p.y);
                ByteBufCodecs.VAR_INT.encode(buf, p.z);
                ByteBufCodecs.STRING_UTF8.encode(buf, p.biomeName);
                ByteBufCodecs.STRING_UTF8.encode(buf, p.climateKey);
                ByteBufCodecs.STRING_UTF8.encode(buf, p.lithologyKey);
                ByteBufCodecs.FLOAT.encode(buf, p.tempCelsius);
                ByteBufCodecs.FLOAT.encode(buf, p.pressureKpa);
                ByteBufCodecs.VAR_INT.encode(buf, p.humidityPct);
                ByteBufCodecs.VAR_INT.encode(buf, p.nearbyDeposits);
                ByteBufCodecs.STRING_UTF8.encode(buf, p.nearestSummary);
            }
        };

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record RequestRadarRescanPayload(int mode) implements CustomPacketPayload {
        public static final Type<RequestRadarRescanPayload> TYPE = new Type<>(EarthGeography.id("request_radar_rescan"));
        public static final StreamCodec<RegistryFriendlyByteBuf, RequestRadarRescanPayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT.cast(), RequestRadarRescanPayload::mode,
                RequestRadarRescanPayload::new
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("0.4.1")
                .playToClient(DepositRadarScanPayload.TYPE, DepositRadarScanPayload.CODEC)
                .playToClient(FieldHandbookPayload.TYPE, FieldHandbookPayload.CODEC)
                .playToServer(RequestRadarRescanPayload.TYPE, RequestRadarRescanPayload.CODEC,
                        GeoNetworking::handleRescan);
    }

    private static void handleRescan(RequestRadarRescanPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) {
                sendRadarScan(sp);
            }
        });
    }

    public static void sendRadarScan(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        BlockPos origin = player.blockPosition();
        int half = MAP_GRID / 2;
        List<Integer> terrain = new ArrayList<>(MAP_GRID * MAP_GRID);
        for (int gz = -half; gz <= half; gz++) {
            for (int gx = -half; gx <= half; gx++) {
                int wx = origin.getX() + gx * MAP_STEP;
                int wz = origin.getZ() + gz * MAP_STEP;
                int sy = level.getHeight(Heightmap.Types.WORLD_SURFACE, wx, wz) - 1;
                BlockState top = level.getBlockState(new BlockPos(wx, Math.max(level.getMinY(), sy), wz));
                terrain.add(sampleTerrainMapColor(top, sy));
            }
        }

        List<DepositMarker> markers = scanDeposits(level, origin, SCAN_RADIUS, 24);
        String biomeId = level.getBiome(origin).unwrapKey().map(k -> k.identifier().getPath()).orElse("overworld");
        PacketDistributor.sendToPlayer(player, new DepositRadarScanPayload(
                origin.getX(), origin.getY(), origin.getZ(),
                player.getYRot(), biomeId, SCAN_RADIUS, terrain, markers
        ));
    }

    public static void sendFieldHandbook(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        BlockPos pos = player.blockPosition();
        EarthGeographyApi.EnvironmentSnapshot snap = EarthGeographyApi.sampleEnvironment(level, pos);
        List<DepositMarker> nearby = scanDeposits(level, pos, 40, 12);
        String biomeId = level.getBiome(pos).unwrapKey().map(k -> k.identifier().getPath()).orElse("overworld");
        double kelvin = EarthCoreApi.thermal().ambientKelvinAt(pos.getY(), snap.temperatureC());
        String nearest = nearby.isEmpty()
                ? "半径 40 格内暂未探明大型矿体（建议换区或用震源夯击器深探）"
                : String.format("%s (%d, %d, %d) · 储量 %d",
                        nearby.getFirst().label(),
                        nearby.getFirst().x(), nearby.getFirst().y(), nearby.getFirst().z(),
                        nearby.getFirst().reserve());
        PacketDistributor.sendToPlayer(player, new FieldHandbookPayload(
                pos.getX(), pos.getY(), pos.getZ(),
                biomeId,
                snap.climateZone().translationKey(),
                snap.lithology().translationKey(),
                (float) EarthCoreApi.thermal().toCelsius(kelvin),
                (float) snap.pressureKpa(),
                (int) Math.round(snap.humidityPercent()),
                nearby.size(),
                nearest
        ));
    }

    public static List<DepositMarker> scanDeposits(ServerLevel level, BlockPos origin, int radius, int maxResults) {
        List<DepositMarker> found = new ArrayList<>();
        Set<Long> seenCells = new HashSet<>();
        int minY = Math.max(level.getMinY() + 1, origin.getY() - 64);
        int maxY = Math.min(level.getMaxY() - 1, origin.getY() + 32);
        // Coarse 3x3x3 stride finds every composite lode & clustered ore vein quickly without lagging server ticks
        for (int dx = -radius; dx <= radius; dx += 3) {
            for (int dz = -radius; dz <= radius; dz += 3) {
                for (int y = maxY; y >= minY; y -= 3) {
                    BlockPos p = new BlockPos(origin.getX() + dx, y, origin.getZ() + dz);
                    BlockState st = level.getBlockState(p);
                    if (st.getBlock() instanceof DepositBlock db) {
                        DepositSpec spec = db.spec();
                        if (spec.alterationHalo()) continue;
                        long cellKey = (((long) (p.getX() >> 3)) << 32) ^ (p.getZ() >> 3) ^ ((long) spec.mineralFamily().hashCode() << 16);
                        if (!seenCells.add(cellKey)) continue;
                        int reserve = spec.defaultReserve();
                        if (level.getBlockEntity(p) instanceof DepositBlockEntity dbe) {
                            reserve = dbe.reserve();
                        }
                        found.add(new DepositMarker(
                                p.getX(), p.getY(), p.getZ(),
                                db.getName().getString(),
                                spec.mineralFamily(),
                                reserve,
                                colorForFamily(spec.mineralFamily())
                        ));
                    } else if (isTrackedOre(st)) {
                        String path = BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath();
                        String family = familyFromOrePath(path);
                        long cellKey = (((long) (p.getX() >> 3)) << 32) ^ (p.getZ() >> 3) ^ ((long) family.hashCode() << 16);
                        if (!seenCells.add(cellKey)) continue;
                        found.add(new DepositMarker(
                                p.getX(), p.getY(), p.getZ(),
                                st.getBlock().getName().getString(),
                                family,
                                12,
                                colorForFamily(family)
                        ));
                    }
                }
            }
        }
        found.sort(Comparator.comparingDouble(m ->
                Math.pow(m.x - origin.getX(), 2) + Math.pow(m.z - origin.getZ(), 2)));
        return found.size() > maxResults ? found.subList(0, maxResults) : found;
    }

    private static boolean isTrackedOre(BlockState st) {
        return st.is(BlockTags.IRON_ORES) || st.is(BlockTags.COPPER_ORES) || st.is(BlockTags.GOLD_ORES)
                || st.is(BlockTags.COAL_ORES) || st.is(BlockTags.REDSTONE_ORES)
                || st.is(BlockTags.LAPIS_ORES) || st.is(BlockTags.DIAMOND_ORES) || st.is(BlockTags.EMERALD_ORES);
    }

    private static String familyFromOrePath(String path) {
        if (path.contains("iron")) return "iron";
        if (path.contains("copper")) return "copper";
        if (path.contains("gold")) return "gold";
        if (path.contains("coal")) return "coal";
        if (path.contains("redstone")) return "redstone";
        if (path.contains("lapis")) return "lapis";
        if (path.contains("diamond")) return "diamond";
        if (path.contains("emerald")) return "emerald";
        return "mineral";
    }

    public static int colorForFamily(String family) {
        String f = family == null ? "" : family.toLowerCase();
        if (f.contains("iron") || f.contains("hematite") || f.contains("magnetite")) return 0xFFD96B43;
        if (f.contains("copper") || f.contains("malachite")) return 0xFFE68A2E;
        if (f.contains("gold") || f.contains("auric")) return 0xFFFFD447;
        if (f.contains("coal") || f.contains("carbon")) return 0xFF3E444D;
        if (f.contains("redstone") || f.contains("cinnabar")) return 0xFFE03A3A;
        if (f.contains("lapis") || f.contains("cobalt")) return 0xFF3B73E8;
        if (f.contains("diamond") || f.contains("kimberlite")) return 0xFF4BE8E0;
        if (f.contains("emerald") || f.contains("jade") || f.contains("spirit")) return 0xFF3FD67A;
        if (f.contains("tin") || f.contains("zinc") || f.contains("silver") || f.contains("lead")) return 0xFFB8C7D6;
        return 0xFFC582FF;
    }

    private static int sampleTerrainMapColor(BlockState top, int y) {
        if (!top.getFluidState().isEmpty() || top.is(Blocks.WATER) || top.is(Blocks.ICE)) {
            return y < 60 ? 0xFF4F7EA8 : 0xFF6B99C2;
        }
        int base;
        if (top.is(Blocks.SAND) || top.is(Blocks.RED_SAND) || top.is(Blocks.SANDSTONE)) {
            base = 0xFFD9C78E;
        } else if (top.is(Blocks.SNOW) || top.is(Blocks.SNOW_BLOCK) || top.is(Blocks.POWDER_SNOW)) {
            base = 0xFFE5ECF0;
        } else if (top.is(BlockTags.LEAVES)) {
            base = 0xFF5D8A4E;
        } else if (top.is(Blocks.GRASS_BLOCK)) {
            base = 0xFF83A864;
        } else if (top.is(Blocks.STONE) || top.is(Blocks.ANDESITE) || top.is(Blocks.GRANITE) || top.is(Blocks.DEEPSLATE)) {
            base = 0xFF9E9C94;
        } else {
            base = 0xFFB5A47E;
        }
        // Vanilla locator-map elevation contour shading
        int shade = Math.max(-22, Math.min(24, (y - 68) / 2));
        int r = Math.max(0, Math.min(255, ((base >> 16) & 0xFF) + shade));
        int g = Math.max(0, Math.min(255, ((base >> 8) & 0xFF) + shade));
        int b = Math.max(0, Math.min(255, (base & 0xFF) + shade));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }
}
