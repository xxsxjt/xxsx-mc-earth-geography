package com.xxsx.earth.geography.integration.jei;

import com.xxsx.earth.geography.EarthGeography;
import com.xxsx.earth.geography.GeoSurveyRecipeCatalog;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

@JeiPlugin
public final class GeographyJeiPlugin implements IModPlugin {
    private static final Identifier UID = EarthGeography.id("jei_plugin");

    @Override
    public Identifier getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new GeoSurveyJeiCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(GeoSurveyJeiCategory.TYPE, GeoSurveyRecipeCatalog.all());
        registration.addItemStackInfo(
                new ItemStack(EarthGeography.SURVEY_TABLE.get()),
                Component.translatable("jei.earth_geography.info.survey_table").withStyle(ChatFormatting.GOLD)
        );
        registration.addItemStackInfo(
                new ItemStack(EarthGeography.DEPOSIT_SCANNER.get()),
                Component.translatable("jei.earth_geography.info.prospecting").withStyle(ChatFormatting.AQUA)
        );
        registration.addItemStackInfo(
                new ItemStack(EarthGeography.SURVEY_BEACON.get()),
                Component.translatable("jei.earth_geography.info.prospecting").withStyle(ChatFormatting.AQUA)
        );
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(GeoSurveyJeiCategory.TYPE, EarthGeography.SURVEY_TABLE.get());
        registration.addCraftingStation(GeoSurveyJeiCategory.TYPE, EarthGeography.CORE_SAMPLE_RACK.get());
        registration.addCraftingStation(GeoSurveyJeiCategory.TYPE, EarthGeography.SURVEY_BEACON.get());
    }
}
