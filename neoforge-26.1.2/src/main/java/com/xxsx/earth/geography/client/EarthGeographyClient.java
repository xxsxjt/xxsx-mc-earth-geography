package com.xxsx.earth.geography.client;

import net.minecraft.ChatFormatting;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import com.xxsx.earth.geography.EarthGeography;
import com.xxsx.earth.geography.GeoMenus;
import com.xxsx.earth.geography.GeoNetworking;
import com.xxsx.earth.geography.GeoSurveyRecipeCatalog;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.anti_ad.mc.ipn.api.IPNPlayerSideOnly;

/**
 * Client-side screens & payload handlers for Earth: Geography:
 * - SurveyTableScreen (@IPNPlayerSideOnly Vanilla+ drafting table)
 * - DepositRadarMapScreen (Vanilla Filled Locator Map style dynamic deposit map)
 * - FieldHandbookScreen (Multi-page geology & climate field manual)
 */
public final class EarthGeographyClient {
    private EarthGeographyClient() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(EarthGeographyClient::registerScreens);
        modBus.addListener(EarthGeographyClient::registerPayloads);
        modBus.addListener(EarthGeographyClient::registerRenderers);
        NeoForge.EVENT_BUS.addListener(EarthGeographyClient::onItemTooltip);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(EarthGeography.SURVEY_TABLE_BE.get(), GeographyBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(EarthGeography.WEATHER_STATION_BE.get(), GeographyBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(EarthGeography.SURVEY_BEACON_BE.get(), GeographyBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(EarthGeography.CORE_SAMPLE_RACK_BE.get(), GeographyBlockEntityRenderer::new);
    }

    private static void onItemTooltip(ItemTooltipEvent event) {
        var stack = event.getItemStack();
        if (stack.is(EarthGeography.SURVEY_BEACON.get().asItem())) {
            event.getToolTip().add(Component.translatable("tooltip.earth_geography.survey_beacon").withStyle(ChatFormatting.AQUA));
        } else if (stack.is(EarthGeography.SURVEY_TABLE.get().asItem())) {
            event.getToolTip().add(Component.translatable("tooltip.earth_geography.survey_table").withStyle(ChatFormatting.GOLD));
        } else if (stack.is(EarthGeography.WEATHER_STATION.get().asItem())) {
            event.getToolTip().add(Component.translatable("tooltip.earth_geography.weather_station").withStyle(ChatFormatting.GRAY));
        } else if (stack.is(EarthGeography.CORE_SAMPLE_RACK.get().asItem())) {
            event.getToolTip().add(Component.translatable("tooltip.earth_geography.core_sample_rack").withStyle(ChatFormatting.GRAY));
        }
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(EarthGeography.SURVEY_TABLE_MENU.get(), SurveyTableScreen::new);
    }

    private static void registerPayloads(RegisterClientPayloadHandlersEvent event) {
        event.register(GeoNetworking.DepositRadarScanPayload.TYPE, EarthGeographyClient::handleRadarScan);
        event.register(GeoNetworking.FieldHandbookPayload.TYPE, EarthGeographyClient::handleFieldHandbook);
    }

    private static void handleRadarScan(GeoNetworking.DepositRadarScanPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> Minecraft.getInstance().setScreen(new DepositRadarMapScreen(payload)));
    }

    private static void handleFieldHandbook(GeoNetworking.FieldHandbookPayload payload, IPayloadContext ctx) {
        ctx.enqueueWork(() -> Minecraft.getInstance().setScreen(new FieldHandbookScreen(payload)));
    }

    @IPNPlayerSideOnly
    public static final class SurveyTableScreen extends AbstractContainerScreen<GeoMenus.SurveyTableMenu> {
        public static final Identifier GUI_TEXTURE =
                EarthGeography.id("textures/gui/survey_table_gui.png");
        private static final int GUIDE_W = 132;
        private static final int GUIDE_H = 148;
        private static final int PER_PAGE = 3;

        private boolean showGuide = false;
        private int guidePage = 0;
        private Button prevBtn;
        private Button nextBtn;

        public SurveyTableScreen(GeoMenus.SurveyTableMenu menu, Inventory inv, Component title) {
            super(menu, inv, title);
        }

        @Override
        protected void init() {
            super.init();
            addRenderableWidget(Button.builder(Component.literal("?"), b -> {
                showGuide = !showGuide;
                updateGuideButtons();
            }).bounds(leftPos + imageWidth - 22, topPos + 5, 16, 14).build());

            int gx = guidePanelX();
            int gy = topPos + 6;
            prevBtn = addRenderableWidget(Button.builder(Component.literal("<"), b -> {
                if (guidePage > 0) {
                    guidePage--;
                    updateGuideButtons();
                }
            }).bounds(gx + 8, gy + GUIDE_H - 22, 18, 14).build());
            nextBtn = addRenderableWidget(Button.builder(Component.literal(">"), b -> {
                int maxPage = Math.max(0, (GeoSurveyRecipeCatalog.all().size() - 1) / PER_PAGE);
                if (guidePage < maxPage) {
                    guidePage++;
                    updateGuideButtons();
                }
            }).bounds(gx + GUIDE_W - 26, gy + GUIDE_H - 22, 18, 14).build());
            updateGuideButtons();
        }

        private int guidePanelX() {
            int rightX = leftPos + imageWidth + 4;
            if (rightX + GUIDE_W <= width - 4) {
                return rightX;
            }
            return Math.max(4, leftPos - GUIDE_W - 4);
        }

        private void updateGuideButtons() {
            int totalPages = Math.max(1, (GeoSurveyRecipeCatalog.all().size() + PER_PAGE - 1) / PER_PAGE);
            if (prevBtn != null) {
                prevBtn.visible = showGuide;
                prevBtn.active = showGuide && guidePage > 0;
                prevBtn.setPosition(guidePanelX() + 8, topPos + 6 + GUIDE_H - 22);
            }
            if (nextBtn != null) {
                nextBtn.visible = showGuide;
                nextBtn.active = showGuide && guidePage < totalPages - 1;
                nextBtn.setPosition(guidePanelX() + GUIDE_W - 26, topPos + 6 + GUIDE_H - 22);
            }
        }

        private static ItemStack resolveStack(String id) {
            Identifier parsed = Identifier.tryParse(id);
            if (parsed == null) {
                return ItemStack.EMPTY;
            }
            Item item = BuiltInRegistries.ITEM.getValue(parsed);
            return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
        }

        @Override
        public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            super.extractBackground(g, mouseX, mouseY, delta);
            g.blit(RenderPipelines.GUI_TEXTURED, GUI_TEXTURE,
                    leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);

            if (showGuide) {
                int gx = guidePanelX();
                int gy = topPos + 6;
                g.fill(gx - 1, gy - 1, gx + GUIDE_W + 1, gy + GUIDE_H + 1, 0xFF4A3722);
                g.fill(gx, gy, gx + GUIDE_W, gy + GUIDE_H, 0xFFD9C9A6);
                g.fill(gx + 2, gy + 2, gx + GUIDE_W - 2, gy + GUIDE_H - 2, 0xFFEFE6D0);
                g.text(font, Component.translatable("screen.earth_geography.survey_guide.title"),
                        gx + 7, gy + 7, 0xFF3A2916, false);
                g.fill(gx + 6, gy + 18, gx + GUIDE_W - 6, gy + 19, 0xFF9C8460);

                List<GeoSurveyRecipeCatalog.SurveyRecipe> all = GeoSurveyRecipeCatalog.all();
                int totalPages = Math.max(1, (all.size() + PER_PAGE - 1) / PER_PAGE);
                int start = guidePage * PER_PAGE;
                int end = Math.min(all.size(), start + PER_PAGE);

                int rowY = gy + 24;
                for (int i = start; i < end; i++) {
                    GeoSurveyRecipeCatalog.SurveyRecipe r = all.get(i);
                    ItemStack inA = resolveStack(r.inputA());
                    ItemStack inB = resolveStack(r.inputB());
                    ItemStack out = resolveStack(r.outputId());

                    g.fill(gx + 6, rowY, gx + GUIDE_W - 6, rowY + 30, 0xFFE3D6B8);
                    g.outline(gx + 6, rowY, GUIDE_W - 12, 30, 0xFFB09A74);

                    int ixA = gx + 10;
                    int ixB = gx + 40;
                    int ixOut = gx + 88;
                    int iy = rowY + 7;

                    g.fill(ixA - 1, iy - 1, ixA + 17, iy + 17, 0xFF8C7553);
                    g.fill(ixA, iy, ixA + 16, iy + 16, 0xFFD8CBAE);
                    g.item(inA, ixA, iy);
                    g.text(font, "+", ixA + 20, iy + 4, 0xFF4A3722, false);

                    g.fill(ixB - 1, iy - 1, ixB + 17, iy + 17, 0xFF8C7553);
                    g.fill(ixB, iy, ixB + 16, iy + 16, 0xFFD8CBAE);
                    g.item(inB, ixB, iy);
                    g.text(font, "->", ixB + 22, iy + 4, 0xFF4A3722, false);

                    g.fill(ixOut - 1, iy - 1, ixOut + 17, iy + 17, 0xFF6B5439);
                    g.fill(ixOut, iy, ixOut + 16, iy + 16, 0xFFF3E9D2);
                    g.item(out, ixOut, iy);
                    g.itemDecorations(font, out, ixOut, iy);

                    rowY += 34;
                }

                String pageText = (guidePage + 1) + "/" + totalPages;
                g.text(font, pageText, gx + (GUIDE_W - font.width(pageText)) / 2, gy + GUIDE_H - 18, 0xFF4A3722, false);
            }
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            super.extractRenderState(g, mouseX, mouseY, delta);
            if (showGuide) {
                int gx = guidePanelX();
                int gy = topPos + 6;
                List<GeoSurveyRecipeCatalog.SurveyRecipe> all = GeoSurveyRecipeCatalog.all();
                int start = guidePage * PER_PAGE;
                int end = Math.min(all.size(), start + PER_PAGE);
                int rowY = gy + 24;
                for (int i = start; i < end; i++) {
                    GeoSurveyRecipeCatalog.SurveyRecipe r = all.get(i);
                    int iy = rowY + 7;
                    if (isWithin(mouseX, mouseY, gx + 10, iy, 16, 16)) {
                        g.setTooltipForNextFrame(font, resolveStack(r.inputA()), mouseX, mouseY);
                    } else if (isWithin(mouseX, mouseY, gx + 40, iy, 16, 16)) {
                        g.setTooltipForNextFrame(font, resolveStack(r.inputB()), mouseX, mouseY);
                    } else if (isWithin(mouseX, mouseY, gx + 88, iy, 16, 16)) {
                        g.setTooltipForNextFrame(font, resolveStack(r.outputId()), mouseX, mouseY);
                    }
                    rowY += 34;
                }
            }
            if (menu.getCarried().isEmpty() && hoveredSlot != null && !hoveredSlot.hasItem() && hoveredSlot.index < 3) {
                String tipKey = switch (hoveredSlot.index) {
                    case 0 -> "tooltip.earth_geography.slot_sample";
                    case 1 -> "tooltip.earth_geography.slot_paper";
                    default -> "tooltip.earth_geography.slot_output";
                };
                g.setComponentTooltipForNextFrame(font, List.of(Component.translatable(tipKey).withStyle(ChatFormatting.GOLD)), mouseX, mouseY);
            }
        }

        private static boolean isWithin(int mx, int my, int x, int y, int w, int h) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    /**
     * Vanilla Filled Locator Map style dynamic mineral deposit map.
     * Renders live terrain contours, N/S/E/W compass, pulsing mineral markers with hover info,
     * and real-time player facing indicator.
     */
    public static final class DepositRadarMapScreen extends Screen {
        private static final int CELL_PX = 6;
        private static final int MAP_SIZE = GeoNetworking.MAP_GRID * CELL_PX; // 150x150
        private final GeoNetworking.DepositRadarScanPayload data;

        public DepositRadarMapScreen(GeoNetworking.DepositRadarScanPayload data) {
            super(Component.translatable("screen.earth_geography.radar_map.title"));
            this.data = data;
        }

        @Override
        protected void init() {
            int panelW = 322;
            int panelH = 212;
            int left = (width - panelW) / 2;
            int top = (height - panelH) / 2;
            addRenderableWidget(Button.builder(Component.translatable("screen.earth_geography.radar_map.rescan"),
                            b -> ClientPacketDistributor.sendToServer(new GeoNetworking.RequestRadarRescanPayload(0)))
                    .bounds(left + 176, top + panelH - 28, 66, 18)
                    .build());
            addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
                    .bounds(left + 248, top + panelH - 28, 60, 18)
                    .build());
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            g.fill(0, 0, width, height, 0x99000000);
            int panelW = 322;
            int panelH = 212;
            int left = (width - panelW) / 2;
            int top = (height - panelH) / 2;

            // Vanilla Cartography Parchment Frame
            g.fill(left - 2, top - 2, left + panelW + 2, top + panelH + 2, 0xFF4A3722);
            g.fill(left, top, left + panelW, top + panelH, 0xFFD9C9A6);
            g.fill(left + 3, top + 3, left + panelW - 3, top + panelH - 3, 0xFFEAE0C7);

            // Header
            g.text(font, title, left + 12, top + 9, 0xFF3A2916, false);
            g.text(font, Component.literal(String.format("中心 (%d, %d, %d) · 半径 %dm",
                    data.originX(), data.originY(), data.originZ(), data.radiusBlocks())),
                    left + 12, top + 21, 0xFF6B5439, false);

            // Locator Map canvas (left side)
            int mapX = left + 12;
            int mapY = top + 36;
            g.fill(mapX - 2, mapY - 2, mapX + MAP_SIZE + 2, mapY + MAP_SIZE + 2, 0xFF5D462D);
            List<Integer> colors = data.terrainColors();
            for (int gz = 0; gz < GeoNetworking.MAP_GRID; gz++) {
                for (int gx = 0; gx < GeoNetworking.MAP_GRID; gx++) {
                    int idx = gz * GeoNetworking.MAP_GRID + gx;
                    int col = idx < colors.size() ? colors.get(idx) : 0xFFC9BA95;
                    int px = mapX + gx * CELL_PX;
                    int py = mapY + gz * CELL_PX;
                    g.fill(px, py, px + CELL_PX, py + CELL_PX, col);
                }
            }

            // Subtle coordinate grid + crosshair
            int midX = mapX + MAP_SIZE / 2;
            int midY = mapY + MAP_SIZE / 2;
            for (int step = 30; step < MAP_SIZE; step += 30) {
                g.fill(mapX + step, mapY, mapX + step + 1, mapY + MAP_SIZE, 0x26291D10);
                g.fill(mapX, mapY + step, mapX + MAP_SIZE, mapY + step + 1, 0x26291D10);
            }

            // Compass labels (N/S/W/E)
            g.text(font, "N", midX - 3, mapY + 3, 0xFF2B1C0E, false);
            g.text(font, "S", midX - 3, mapY + MAP_SIZE - 10, 0xFF2B1C0E, false);
            g.text(font, "W", mapX + 3, midY - 4, 0xFF2B1C0E, false);
            g.text(font, "E", mapX + MAP_SIZE - 9, midY - 4, 0xFF2B1C0E, false);

            // Mineral deposit markers
            GeoNetworking.DepositMarker hovered = null;
            float spanBlocks = GeoNetworking.MAP_GRID * GeoNetworking.MAP_STEP;
            long pulse = (System.currentTimeMillis() / 350L) % 2L;
            for (GeoNetworking.DepositMarker m : data.markers()) {
                float nx = (m.x() - data.originX()) / spanBlocks + 0.5F;
                float nz = (m.z() - data.originZ()) / spanBlocks + 0.5F;
                if (nx < 0.02F || nx > 0.98F || nz < 0.02F || nz > 0.98F) continue;
                int mx = mapX + Math.round(nx * MAP_SIZE);
                int my = mapY + Math.round(nz * MAP_SIZE);
                int r = pulse == 0 ? 3 : 2;
                g.fill(mx - r - 1, my - r - 1, mx + r + 2, my + r + 2, 0xCC1E160D);
                g.fill(mx - r, my - r, mx + r + 1, my + r + 1, m.colorArgb());
                if (Math.abs(mouseX - mx) <= 5 && Math.abs(mouseY - my) <= 5) {
                    hovered = m;
                }
            }

            // Live Player Locator Arrow at map center (rotates with player yaw!)
            float liveYaw = (minecraft != null && minecraft.player != null) ? minecraft.player.getYRot() : data.playerYaw();
            float rad = (liveYaw + 90.0F) * Mth.DEG_TO_RAD;
            int tipX = midX + Math.round(Mth.cos(rad) * 6.0F);
            int tipY = midY + Math.round(Mth.sin(rad) * 6.0F);
            g.fill(midX - 3, midY - 3, midX + 4, midY + 4, 0xFF1A1A1A);
            g.fill(midX - 2, midY - 2, midX + 3, midY + 3, 0xFFFFFFFF);
            g.fill(tipX - 2, tipY - 2, tipX + 3, tipY + 3, 0xFFE53935);

            // Right-hand Deposit List Panel
            int listX = left + 174;
            int listY = top + 36;
            int listW = 136;
            int listH = 140;
            g.fill(listX, listY, listX + listW, listY + listH, 0xFFDCCEA8);
            g.outline(listX, listY, listW, listH, 0xFF8C7553);
            g.text(font, Component.translatable("screen.earth_geography.radar.found", data.markers().size()), listX + 6, listY + 6, 0xFF3A2916, false);

            int rowY = listY + 20;
            int shown = Math.min(7, data.markers().size());
            if (shown == 0) {
                g.text(font, Component.translatable("screen.earth_geography.radar.none"), listX + 6, rowY + 6, 0xFF7A6346, false);
                g.text(font, Component.translatable("screen.earth_geography.radar.move"), listX + 6, rowY + 18, 0xFF7A6346, false);
            } else {
                for (int i = 0; i < shown; i++) {
                    GeoNetworking.DepositMarker m = data.markers().get(i);
                    int dy = m.y() - data.originY();
                    String depth = dy < 0 ? ("↓" + (-dy)) : ("↑" + dy);
                    g.fill(listX + 6, rowY + 2, listX + 12, rowY + 8, m.colorArgb());
                    String name = m.label().length() > 7 ? m.label().substring(0, 7) : m.label();
                    g.text(font, Component.literal(name + " " + depth + "m"), listX + 15, rowY + 1, 0xFF2D2013, false);
                    rowY += 16;
                }
            }

            // Footer hint (compact so it never collides with right-hand Rescan/Done buttons)
            String shortBiome = data.biomeName().replace("minecraft:", "");
            if (shortBiome.length() > 14) shortBiome = shortBiome.substring(0, 14) + "…";
            g.text(font, Component.translatable("screen.earth_geography.radar.biome_hint", shortBiome),
                    left + 12, top + panelH - 18, 0xFF6B5439, false);

            super.extractRenderState(g, mouseX, mouseY, delta);

            // Hover detail box
            if (hovered != null) {
                int bx = Math.min(width - 148, mouseX + 8);
                int by = Math.max(8, mouseY - 38);
                g.fill(bx, by, bx + 142, by + 38, 0xEE1F1A14);
                g.outline(bx, by, 142, 38, hovered.colorArgb());
                g.text(font, Component.literal(hovered.label()), bx + 5, by + 4, 0xFFFFE082, false);
                g.text(font, Component.translatable("screen.earth_geography.radar.coords", hovered.x(), hovered.y(), hovered.z()), bx + 5, by + 15, 0xFFEAE0C7, false);
                g.text(font, Component.translatable("screen.earth_geography.radar.family", hovered.family(), hovered.reserve()), bx + 5, by + 26, 0xFFA5D6A7, false);
            }
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }

    /**
     * Multi-page interactive Field Geology & Climate Handbook screen.
     */
    public static final class FieldHandbookScreen extends Screen {
        private final GeoNetworking.FieldHandbookPayload data;
        private int page = 0;

        public FieldHandbookScreen(GeoNetworking.FieldHandbookPayload data) {
            super(Component.translatable("screen.earth_geography.field_handbook.title"));
            this.data = data;
        }

        @Override
        protected void init() {
            int panelW = 290;
            int panelH = 196;
            int left = (width - panelW) / 2;
            int top = (height - panelH) / 2;
            addRenderableWidget(Button.builder(Component.translatable("screen.earth_geography.handbook.tab_profile"), b -> page = 0)
                    .bounds(left + 12, top + panelH - 26, 72, 18)
                    .build());
            addRenderableWidget(Button.builder(Component.translatable("screen.earth_geography.handbook.tab_guide"), b -> page = 1)
                    .bounds(left + 90, top + panelH - 26, 72, 18)
                    .build());
            addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
                    .bounds(left + panelW - 72, top + panelH - 26, 60, 18)
                    .build());
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            g.fill(0, 0, width, height, 0x99000000);
            int panelW = 290;
            int panelH = 196;
            int left = (width - panelW) / 2;
            int top = (height - panelH) / 2;

            g.fill(left - 2, top - 2, left + panelW + 2, top + panelH + 2, 0xFF4A3722);
            g.fill(left, top, left + panelW, top + panelH, 0xFFD9C9A6);
            g.fill(left + 3, top + 3, left + panelW - 3, top + panelH - 3, 0xFFF0E7D2);

            g.text(font, title, left + 12, top + 10, 0xFF3A2916, false);
            g.fill(left + 10, top + 23, left + panelW - 10, top + 24, 0xFF9C8460);

            int y = top + 32;
            if (page == 0) {
                g.text(font, Component.translatable("screen.earth_geography.handbook.profile_title"), left + 12, y, 0xFF5D4023, false);
                y += 16;
                g.text(font, Component.literal(String.format("坐标: (%d, %d, %d) · 群系: %s",
                        data.x(), data.y(), data.z(), data.biomeName())), left + 14, y, 0xFF2E2216, false);
                y += 14;
                g.text(font, Component.translatable("screen.earth_geography.handbook.climate_prefix").append(Component.translatable(data.climateKey()))
                        .append(String.format(" · 湿度 %d%%", data.humidityPct())), left + 14, y, 0xFF2E2216, false);
                y += 14;
                g.text(font, Component.literal(String.format("环境温度: %.1f °C (%.1f K) · 气压 %.1f kPa",
                        data.tempCelsius(), data.tempCelsius() + 273.15F, data.pressureKpa())), left + 14, y, 0xFF2E2216, false);
                y += 14;
                g.text(font, Component.translatable("screen.earth_geography.handbook.lithology_prefix").append(Component.translatable(data.lithologyKey())),
                        left + 14, y, 0xFF2E2216, false);
                y += 18;
                g.text(font, Component.translatable("screen.earth_geography.handbook.nearby_deposits", data.nearbyDeposits()),
                        left + 12, y, 0xFF5D4023, false);
                y += 14;
                g.text(font, Component.literal(data.nearestSummary()), left + 14, y, 0xFF355E3B, false);
            } else {
                g.text(font, Component.translatable("screen.earth_geography.handbook.guide_title"), left + 12, y, 0xFF5D4023, false);
                y += 16;
                g.text(font, Component.translatable("screen.earth_geography.handbook.step1"), left + 14, y, 0xFF2E2216, false);
                y += 14;
                g.text(font, Component.translatable("screen.earth_geography.handbook.step2"), left + 14, y, 0xFF2E2216, false);
                y += 14;
                g.text(font, Component.translatable("screen.earth_geography.handbook.step3"), left + 14, y, 0xFF2E2216, false);
                y += 14;
                g.text(font, Component.translatable("screen.earth_geography.handbook.step4"), left + 14, y, 0xFF2E2216, false);
                y += 14;
                g.text(font, Component.translatable("screen.earth_geography.handbook.step5"), left + 14, y, 0xFF2E2216, false);
                y += 16;
                g.text(font, Component.translatable("screen.earth_geography.handbook.tip"), left + 14, y, 0xFF6B5439, false);
            }
            super.extractRenderState(g, mouseX, mouseY, delta);
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }
}
