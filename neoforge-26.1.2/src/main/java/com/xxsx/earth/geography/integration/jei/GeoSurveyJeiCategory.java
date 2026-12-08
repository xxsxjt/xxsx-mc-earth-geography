package com.xxsx.earth.geography.integration.jei;

import com.xxsx.earth.geography.EarthGeography;
import com.xxsx.earth.geography.GeoSurveyRecipeCatalog.SurveyRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class GeoSurveyJeiCategory implements IRecipeCategory<SurveyRecipe> {
    public static final IRecipeType<SurveyRecipe> TYPE =
            IRecipeType.create(EarthGeography.MODID, "survey_drafting", SurveyRecipe.class);

    private final IDrawableStatic background;
    private final IDrawable icon;

    public GeoSurveyJeiCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(172, 60);
        this.icon = guiHelper.createDrawableItemLike(EarthGeography.SURVEY_TABLE.get());
    }

    private static ItemStack stackFor(String id) {
        Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
        return (item == null || item == Items.AIR) ? ItemStack.EMPTY : new ItemStack(item, 1);
    }

    @Override
    public IRecipeType<SurveyRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.earth_geography.category.survey");
    }

    @Override
    public int getWidth() {
        return background.getWidth();
    }

    @Override
    public int getHeight() {
        return background.getHeight();
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, SurveyRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 10, 18)
                .add(stackFor(recipe.inputA()))
                .setStandardSlotBackground();
        builder.addSlot(RecipeIngredientRole.INPUT, 34, 18)
                .add(stackFor(recipe.inputB()))
                .setStandardSlotBackground();
        builder.addSlot(RecipeIngredientRole.CRAFTING_STATION, 76, 18)
                .add(stackFor(recipe.stationId()))
                .setStandardSlotBackground();
        builder.addSlot(RecipeIngredientRole.OUTPUT, 134, 18)
                .add(stackFor(recipe.outputId()))
                .setOutputSlotBackground();
    }

    @Override
    public void draw(SurveyRecipe recipe, IRecipeSlotsView slots, GuiGraphicsExtractor g, double mouseX, double mouseY) {
        var font = Minecraft.getInstance().font;
        g.text(font, recipe.note(), 4, 3, 0xFFD9C07A);
        g.text(font, "->", 108, 23, 0xFF88D99B);
    }
}
