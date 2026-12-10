package com.xxsx.earth.geography.client;

import net.minecraft.world.phys.AABB;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.xxsx.earth.geography.GeoBlockEntities;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Live 3D BlockEntityRenderer for Earth: Geography stations:
 * - Weather Station: wind-speed-driven spinning compass/anemometer vane
 * - Survey Beacon: floating rotating sonar crystal
 * - Survey Table: displayed survey map/sample resting on drafting surface
 * - Core Sample Rack: displays up to 3 visible rock/soil core specimens on shelf
 */
public final class GeographyBlockEntityRenderer<T extends BlockEntity>
        implements BlockEntityRenderer<T, GeographyBlockEntityRenderer.GeoRenderState> {

    private static final int FULLBRIGHT = 0x00F000F0;
    private final ItemModelResolver itemModelResolver;

    public GeographyBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {
        this.itemModelResolver = ctx.itemModelResolver();
    }


    @Override
    public AABB getRenderBoundingBox(T blockEntity) {
        return new AABB(blockEntity.getBlockPos()).inflate(0.5D, 1.25D, 0.5D);
    }

    @Override
    public GeoRenderState createRenderState() {
        return new GeoRenderState();
    }

    @Override
    public void extractRenderState(T be, GeoRenderState state, float partialTick, Vec3 cameraPos,
                                   @Nullable ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(be, state, crumbling);
        long gameTime = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
        state.animTime = gameTime + partialTick;
        state.kind = 0;
        state.windSpeed = 2.0F;
        state.slotCount = 0;
        state.slot0.clear();
        state.slot1.clear();
        state.slot2.clear();

        if (be instanceof GeoBlockEntities.WeatherStationBlockEntity ws) {
            state.kind = 1;
            state.windSpeed = (float) Math.max(0.5D, ws.getWindSpeed());
            itemModelResolver.updateForTopItem(state.slot0, new ItemStack(Items.COMPASS), ItemDisplayContext.FIXED, be.getLevel(), null, 0);
        } else if (be instanceof GeoBlockEntities.SurveyBeaconBlockEntity sb) {
            state.kind = 2;
            ItemStack crystal = new ItemStack(sb.hasDetectedLode() ? Items.EMERALD : Items.AMETHYST_SHARD);
            itemModelResolver.updateForTopItem(state.slot0, crystal, ItemDisplayContext.FIXED, be.getLevel(), null, 0);
        } else if (be instanceof GeoBlockEntities.SurveyTableBlockEntity st) {
            state.kind = 3;
            ItemStack disp = st.getDisplayItem();
            if (disp.isEmpty()) disp = new ItemStack(Items.FILLED_MAP);
            itemModelResolver.updateForTopItem(state.slot0, disp, ItemDisplayContext.FIXED, be.getLevel(), null, 0);
        } else if (be instanceof GeoBlockEntities.CoreSampleRackBlockEntity rack) {
            state.kind = 4;
            ItemStackRenderState[] slots = { state.slot0, state.slot1, state.slot2 };
            int idx = 0;
            for (int i = 0; i < GeoBlockEntities.CoreSampleRackBlockEntity.CAPACITY && idx < 3; i++) {
                ItemStack s = rack.getSpecimen(i);
                if (!s.isEmpty()) {
                    itemModelResolver.updateForTopItem(slots[idx], s, ItemDisplayContext.FIXED, be.getLevel(), null, i);
                    idx++;
                }
            }
            state.slotCount = idx;
        }
    }

    @Override
    public void submit(GeoRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.kind == 1 && !state.slot0.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(0.5F, 1.02F, 0.5F);
            poseStack.mulPose(Axis.YP.rotationDegrees((state.animTime * (2.5F + state.windSpeed * 1.4F)) % 360.0F));
            poseStack.scale(0.36F, 0.36F, 0.36F);
            state.slot0.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        } else if (state.kind == 2 && !state.slot0.isEmpty()) {
            poseStack.pushPose();
            float bob = Mth.sin(state.animTime * 0.1F) * 0.04F;
            poseStack.translate(0.5F, 1.08F + bob, 0.5F);
            poseStack.mulPose(Axis.YP.rotationDegrees((state.animTime * 3.0F) % 360.0F));
            poseStack.scale(0.38F, 0.38F, 0.38F);
            state.slot0.submit(poseStack, collector, FULLBRIGHT, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        } else if (state.kind == 3 && !state.slot0.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(0.5F, 0.90F, 0.5F);
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            poseStack.scale(0.46F, 0.46F, 0.46F);
            state.slot0.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        } else if (state.kind == 4 && state.slotCount > 0) {
            ItemStackRenderState[] slots = { state.slot0, state.slot1, state.slot2 };
            for (int i = 0; i < state.slotCount; i++) {
                poseStack.pushPose();
                float xOff = 0.28F + i * 0.22F;
                poseStack.translate(xOff, 0.62F, 0.5F);
                poseStack.scale(0.28F, 0.28F, 0.28F);
                slots[i].submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
                poseStack.popPose();
            }
        }
    }

    public static final class GeoRenderState extends BlockEntityRenderState {
        public float animTime;
        public int kind;
        public float windSpeed;
        public int slotCount;
        public final ItemStackRenderState slot0 = new ItemStackRenderState();
        public final ItemStackRenderState slot1 = new ItemStackRenderState();
        public final ItemStackRenderState slot2 = new ItemStackRenderState();
    }
}
