package com.scarasol.zombiekit.compat.jei;

import com.scarasol.zombiekit.ZombieKitMod;
import com.scarasol.zombiekit.init.ZombieKitItems;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.placement.HorizontalAlignment;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

final class SaltpeterCauldronRecipeCategory extends AbstractRecipeCategory<SaltpeterCauldronRecipeCategory.Recipe> {
    static final RecipeType<Recipe> TYPE = RecipeType.create(ZombieKitMod.MODID, "saltpeter_cauldron", Recipe.class);
    private static final String KEY = "jei.zombiekit.saltpeter_cauldron";

    enum Recipe {
        BOILING
    }

    SaltpeterCauldronRecipeCategory(IGuiHelper guiHelper) {
        super(TYPE, Component.translatable(KEY), guiHelper.createDrawableItemLike(Items.CAULDRON), 164, 52);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Recipe recipe, IFocusGroup focuses) {
        builder.addInputSlot(8, 11).setStandardSlotBackground().addItemLike(Items.WATER_BUCKET);
        builder.addInputSlot(32, 11).setStandardSlotBackground().addItemLike(ZombieKitItems.SALTPETER_SOIL.get());
        builder.addSlot(RecipeIngredientRole.RENDER_ONLY, 83, 11).setStandardSlotBackground()
                .addRichTooltipCallback((slot, tooltip) -> tooltip.add(Component.translatable(KEY + ".fill")))
                .addItemLike(Items.CAULDRON);
        builder.addSlot(RecipeIngredientRole.RENDER_ONLY, 83, 32).setStandardSlotBackground()
                .addItemStacks(List.of(new ItemStack(Items.CAMPFIRE), new ItemStack(Items.SOUL_CAMPFIRE)))
                .addRichTooltipCallback((slot, tooltip) -> tooltip.add(Component.translatable(KEY + ".heat")));
        builder.addOutputSlot(140, 11).setOutputSlotBackground()
                .addItemStack(new ItemStack(ZombieKitItems.SALTPETER.get()))
                .addRichTooltipCallback((slot, tooltip) -> tooltip.add(Component.translatable(KEY + ".yield")));
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, Recipe recipe, IFocusGroup focuses) {
        builder.addRecipeArrow().setPosition(53, 10);
        builder.addRecipeArrow().setPosition(107, 10);
        builder.addText(Component.literal("1-3"), 24, 10)
                .setPosition(136, 32)
                .setTextAlignment(HorizontalAlignment.CENTER)
                .setColor(0xFF404040);
    }

    @Override
    public ResourceLocation getRegistryName(Recipe recipe) {
        return TYPE.getUid();
    }
}
