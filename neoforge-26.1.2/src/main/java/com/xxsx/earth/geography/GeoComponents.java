package com.xxsx.earth.geography;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Persistent item DataComponents for Earth: Geography field samples, reports, and linked benchmarks.
 */
public final class GeoComponents {
    private GeoComponents() {
    }

    public record CoreSampleData(
            boolean sampled,
            int x,
            int y,
            int z,
            int depth,
            String lithologySlug,
            String dominantRock,
            String lodeId,
            int reserve,
            int tectonicPct
    ) {
        public static final CoreSampleData EMPTY = new CoreSampleData(false, 0, 0, 0, 0, "sedimentary", "", "", 0, 0);

        public static final Codec<CoreSampleData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                Codec.BOOL.optionalFieldOf("sampled", false).forGetter(CoreSampleData::sampled),
                Codec.INT.optionalFieldOf("x", 0).forGetter(CoreSampleData::x),
                Codec.INT.optionalFieldOf("y", 0).forGetter(CoreSampleData::y),
                Codec.INT.optionalFieldOf("z", 0).forGetter(CoreSampleData::z),
                Codec.INT.optionalFieldOf("depth", 0).forGetter(CoreSampleData::depth),
                Codec.STRING.optionalFieldOf("lithology", "sedimentary").forGetter(CoreSampleData::lithologySlug),
                Codec.STRING.optionalFieldOf("dominant_rock", "").forGetter(CoreSampleData::dominantRock),
                Codec.STRING.optionalFieldOf("lode_id", "").forGetter(CoreSampleData::lodeId),
                Codec.INT.optionalFieldOf("reserve", 0).forGetter(CoreSampleData::reserve),
                Codec.INT.optionalFieldOf("tectonic_pct", 0).forGetter(CoreSampleData::tectonicPct)
        ).apply(inst, CoreSampleData::new));

        public static final StreamCodec<ByteBuf, CoreSampleData> STREAM_CODEC = new StreamCodec<>() {
            @Override
            public CoreSampleData decode(ByteBuf buf) {
                return new CoreSampleData(
                        ByteBufCodecs.BOOL.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.STRING_UTF8.decode(buf),
                        ByteBufCodecs.STRING_UTF8.decode(buf),
                        ByteBufCodecs.STRING_UTF8.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf)
                );
            }

            @Override
            public void encode(ByteBuf buf, CoreSampleData val) {
                ByteBufCodecs.BOOL.encode(buf, val.sampled());
                ByteBufCodecs.VAR_INT.encode(buf, val.x());
                ByteBufCodecs.VAR_INT.encode(buf, val.y());
                ByteBufCodecs.VAR_INT.encode(buf, val.z());
                ByteBufCodecs.VAR_INT.encode(buf, val.depth());
                ByteBufCodecs.STRING_UTF8.encode(buf, val.lithologySlug());
                ByteBufCodecs.STRING_UTF8.encode(buf, val.dominantRock());
                ByteBufCodecs.STRING_UTF8.encode(buf, val.lodeId());
                ByteBufCodecs.VAR_INT.encode(buf, val.reserve());
                ByteBufCodecs.VAR_INT.encode(buf, val.tectonicPct());
            }
        };
    }

    public record SoilSampleData(
            boolean sampled,
            int x,
            int y,
            int z,
            String climateSlug,
            String soilSlug,
            int fertilityPct,
            int humidityPct,
            int groundwaterDepth
    ) {
        public static final SoilSampleData EMPTY = new SoilSampleData(false, 0, 0, 0, "temperate", "loam", 0, 0, 0);

        public static final Codec<SoilSampleData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                Codec.BOOL.optionalFieldOf("sampled", false).forGetter(SoilSampleData::sampled),
                Codec.INT.optionalFieldOf("x", 0).forGetter(SoilSampleData::x),
                Codec.INT.optionalFieldOf("y", 0).forGetter(SoilSampleData::y),
                Codec.INT.optionalFieldOf("z", 0).forGetter(SoilSampleData::z),
                Codec.STRING.optionalFieldOf("climate", "temperate").forGetter(SoilSampleData::climateSlug),
                Codec.STRING.optionalFieldOf("soil", "loam").forGetter(SoilSampleData::soilSlug),
                Codec.INT.optionalFieldOf("fertility_pct", 0).forGetter(SoilSampleData::fertilityPct),
                Codec.INT.optionalFieldOf("humidity_pct", 0).forGetter(SoilSampleData::humidityPct),
                Codec.INT.optionalFieldOf("groundwater_depth", 0).forGetter(SoilSampleData::groundwaterDepth)
        ).apply(inst, SoilSampleData::new));

        public static final StreamCodec<ByteBuf, SoilSampleData> STREAM_CODEC = new StreamCodec<>() {
            @Override
            public SoilSampleData decode(ByteBuf buf) {
                return new SoilSampleData(
                        ByteBufCodecs.BOOL.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.STRING_UTF8.decode(buf),
                        ByteBufCodecs.STRING_UTF8.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf)
                );
            }

            @Override
            public void encode(ByteBuf buf, SoilSampleData val) {
                ByteBufCodecs.BOOL.encode(buf, val.sampled());
                ByteBufCodecs.VAR_INT.encode(buf, val.x());
                ByteBufCodecs.VAR_INT.encode(buf, val.y());
                ByteBufCodecs.VAR_INT.encode(buf, val.z());
                ByteBufCodecs.STRING_UTF8.encode(buf, val.climateSlug());
                ByteBufCodecs.STRING_UTF8.encode(buf, val.soilSlug());
                ByteBufCodecs.VAR_INT.encode(buf, val.fertilityPct());
                ByteBufCodecs.VAR_INT.encode(buf, val.humidityPct());
                ByteBufCodecs.VAR_INT.encode(buf, val.groundwaterDepth());
            }
        };
    }

    public record SurveyReportData(
            boolean filled,
            int x,
            int z,
            String primarySlug,
            String secondaryLabel,
            int metricPct,
            String notes
    ) {
        public static final SurveyReportData EMPTY = new SurveyReportData(false, 0, 0, "", "", 0, "");

        public static final Codec<SurveyReportData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                Codec.BOOL.optionalFieldOf("filled", false).forGetter(SurveyReportData::filled),
                Codec.INT.optionalFieldOf("x", 0).forGetter(SurveyReportData::x),
                Codec.INT.optionalFieldOf("z", 0).forGetter(SurveyReportData::z),
                Codec.STRING.optionalFieldOf("primary", "").forGetter(SurveyReportData::primarySlug),
                Codec.STRING.optionalFieldOf("secondary", "").forGetter(SurveyReportData::secondaryLabel),
                Codec.INT.optionalFieldOf("metric_pct", 0).forGetter(SurveyReportData::metricPct),
                Codec.STRING.optionalFieldOf("notes", "").forGetter(SurveyReportData::notes)
        ).apply(inst, SurveyReportData::new));

        public static final StreamCodec<ByteBuf, SurveyReportData> STREAM_CODEC = new StreamCodec<>() {
            @Override
            public SurveyReportData decode(ByteBuf buf) {
                return new SurveyReportData(
                        ByteBufCodecs.BOOL.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.STRING_UTF8.decode(buf),
                        ByteBufCodecs.STRING_UTF8.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.STRING_UTF8.decode(buf)
                );
            }

            @Override
            public void encode(ByteBuf buf, SurveyReportData val) {
                ByteBufCodecs.BOOL.encode(buf, val.filled());
                ByteBufCodecs.VAR_INT.encode(buf, val.x());
                ByteBufCodecs.VAR_INT.encode(buf, val.z());
                ByteBufCodecs.STRING_UTF8.encode(buf, val.primarySlug());
                ByteBufCodecs.STRING_UTF8.encode(buf, val.secondaryLabel());
                ByteBufCodecs.VAR_INT.encode(buf, val.metricPct());
                ByteBufCodecs.STRING_UTF8.encode(buf, val.notes());
            }
        };
    }

    public record SeismicProfileData(
            boolean recorded,
            int originX,
            int originY,
            int originZ,
            int targetX,
            int targetY,
            int targetZ,
            String morphologySlug,
            String lodeId,
            String companionForecast,
            int reserve,
            int anomalyPct
    ) {
        public static final SeismicProfileData EMPTY = new SeismicProfileData(
                false, 0, 0, 0, 0, 0, 0, "lens", "", "", 0, 0);

        public static final Codec<SeismicProfileData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                Codec.BOOL.optionalFieldOf("recorded", false).forGetter(SeismicProfileData::recorded),
                Codec.INT.optionalFieldOf("ox", 0).forGetter(SeismicProfileData::originX),
                Codec.INT.optionalFieldOf("oy", 0).forGetter(SeismicProfileData::originY),
                Codec.INT.optionalFieldOf("oz", 0).forGetter(SeismicProfileData::originZ),
                Codec.INT.optionalFieldOf("tx", 0).forGetter(SeismicProfileData::targetX),
                Codec.INT.optionalFieldOf("ty", 0).forGetter(SeismicProfileData::targetY),
                Codec.INT.optionalFieldOf("tz", 0).forGetter(SeismicProfileData::targetZ),
                Codec.STRING.optionalFieldOf("morphology", "lens").forGetter(SeismicProfileData::morphologySlug),
                Codec.STRING.optionalFieldOf("lode_id", "").forGetter(SeismicProfileData::lodeId),
                Codec.STRING.optionalFieldOf("companions", "").forGetter(SeismicProfileData::companionForecast),
                Codec.INT.optionalFieldOf("reserve", 0).forGetter(SeismicProfileData::reserve),
                Codec.INT.optionalFieldOf("anomaly_pct", 0).forGetter(SeismicProfileData::anomalyPct)
        ).apply(inst, SeismicProfileData::new));

        public static final StreamCodec<ByteBuf, SeismicProfileData> STREAM_CODEC = new StreamCodec<>() {
            @Override
            public SeismicProfileData decode(ByteBuf buf) {
                return new SeismicProfileData(
                        ByteBufCodecs.BOOL.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.STRING_UTF8.decode(buf),
                        ByteBufCodecs.STRING_UTF8.decode(buf),
                        ByteBufCodecs.STRING_UTF8.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf),
                        ByteBufCodecs.VAR_INT.decode(buf)
                );
            }

            @Override
            public void encode(ByteBuf buf, SeismicProfileData val) {
                ByteBufCodecs.BOOL.encode(buf, val.recorded());
                ByteBufCodecs.VAR_INT.encode(buf, val.originX());
                ByteBufCodecs.VAR_INT.encode(buf, val.originY());
                ByteBufCodecs.VAR_INT.encode(buf, val.originZ());
                ByteBufCodecs.VAR_INT.encode(buf, val.targetX());
                ByteBufCodecs.VAR_INT.encode(buf, val.targetY());
                ByteBufCodecs.VAR_INT.encode(buf, val.targetZ());
                ByteBufCodecs.STRING_UTF8.encode(buf, val.morphologySlug());
                ByteBufCodecs.STRING_UTF8.encode(buf, val.lodeId());
                ByteBufCodecs.STRING_UTF8.encode(buf, val.companionForecast());
                ByteBufCodecs.VAR_INT.encode(buf, val.reserve());
                ByteBufCodecs.VAR_INT.encode(buf, val.anomalyPct());
            }
        };
    }
}
