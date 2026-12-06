package com.scarasol.zombiekit.compat.jei;

import com.scarasol.zombiekit.ZombieKitMod;
import com.scarasol.zombiekit.init.ZombieKitItems;
import com.scarasol.zombiekit.recipe.ElectrolysisRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.placement.HorizontalAlignment;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.network.chat.Component;

import java.math.BigDecimal;
import java.util.Arrays;

final class ElectrolysisRecipeCategory extends AbstractRecipeCategory<ElectrolysisRecipe> {
    static final RecipeType<ElectrolysisRecipe> TYPE =
            RecipeType.create(ZombieKitMod.MODID, "electrolysis", ElectrolysisRecipe.class);

    ElectrolysisRecipeCategory(IGuiHelper guiHelper) {
        super(TYPE, Component.translatable("block.zombiekit.electrolyzer"),
                guiHelper.createDrawableItemLike(ZombieKitItems.ELECTROLYZER.get()), 154, 39);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, ElectrolysisRecipe recipe, IFocusGroup focuses) {
        builder.addInputSlot(12, 5).setStandardSlotBackground().addItemStacks(
                Arrays.stream(recipe.ingredient().getItems())
                        .map(stack -> stack.copyWithCount(recipe.inputCount()))
                        .toList());
        for (int index = 0; index < recipe.results().size(); index++)
            builder.addOutputSlot(72 + index * 28, 5)
                    .setOutputSlotBackground().addItemStack(recipe.results().get(index).copy());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, ElectrolysisRecipe recipe, IFocusGroup focuses) {
        builder.addAnimatedRecipeArrow(recipe.ticks()).setPosition(42, 4);
        String seconds = BigDecimal.valueOf(recipe.ticks() / 20.0).stripTrailingZeros().toPlainString();
        builder.addText(Component.translatable("gui.jei.category.smelting.time.seconds", seconds), getWidth(), 10)
                .setPosition(0, 27)
                .setTextAlignment(HorizontalAlignment.CENTER)
                .setColor(0xFF808080);
    }
}
