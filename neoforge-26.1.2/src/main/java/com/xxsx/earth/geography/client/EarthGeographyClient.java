package com.xxsx.earth.geography.client;

import org.anti_ad.mc.ipn.api.IPNPlayerSideOnly;

import com.xxsx.earth.geography.EarthGeography;
import com.xxsx.earth.geography.GeoMenus;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/**
 * Client-side screen registration for Earth: Geography (Vanilla+ cartography desk aesthetic).
 */
public final class EarthGeographyClient {
    private EarthGeographyClient() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(EarthGeographyClient::registerScreens);
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(EarthGeography.SURVEY_TABLE_MENU.get(), SurveyTableScreen::new);
    }

    @IPNPlayerSideOnly
    public static final class SurveyTableScreen extends AbstractContainerScreen<GeoMenus.SurveyTableMenu> {
        public SurveyTableScreen(GeoMenus.SurveyTableMenu menu, Inventory inv, Component title) {
            super(menu, inv, title);
        }

        @Override
        public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            super.extractBackground(g, mouseX, mouseY, delta);
            // Warm oak & parchment Vanilla+ drafting table frame
            g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF6B5337);
            g.fill(leftPos + 2, topPos + 2, leftPos + imageWidth - 2, topPos + imageHeight - 2, 0xFFD9CDB4);
            g.fill(leftPos + 6, topPos + 18, leftPos + imageWidth - 6, topPos + 72, 0xFFEAE1CE);
            // Slot wells (sample, paper, drafted output)
            drawSlotWell(g, leftPos + 33, topPos + 33);
            drawSlotWell(g, leftPos + 69, topPos + 33);
            drawSlotWell(g, leftPos + 127, topPos + 33);
            // Plus & arrow accents
            g.fill(leftPos + 57, topPos + 41, leftPos + 63, topPos + 43, 0xFF6B5337);
            g.fill(leftPos + 59, topPos + 39, leftPos + 61, topPos + 45, 0xFF6B5337);
            g.fill(leftPos + 96, topPos + 41, leftPos + 116, topPos + 43, 0xFF5D7652);
            g.fill(leftPos + 112, topPos + 38, leftPos + 116, topPos + 46, 0xFF5D7652);
        }

        private static void drawSlotWell(GuiGraphicsExtractor g, int x, int y) {
            g.fill(x, y, x + 18, y + 18, 0xFF7D6E55);
            g.fill(x + 1, y + 1, x + 17, y + 17, 0xFFC5B89E);
        }
    }
}
