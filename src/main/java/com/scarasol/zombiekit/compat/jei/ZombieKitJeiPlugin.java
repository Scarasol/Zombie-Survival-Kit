package com.scarasol.zombiekit.compat.jei;

import com.scarasol.zombiekit.ZombieKitMod;
import com.scarasol.zombiekit.block.entity.ElectrolyzerBlockEntity;
import com.scarasol.zombiekit.client.screen.ElectrolyzerScreen;
import com.scarasol.zombiekit.init.ZombieKitItems;
import com.scarasol.zombiekit.inventory.ElectrolyzerMenu;
import com.scarasol.zombiekit.recipe.ElectrolysisRecipes;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;

import java.util.List;

@JeiPlugin
public class ZombieKitJeiPlugin implements IModPlugin {
    private static final ResourceLocation ID = new ResourceLocation(ZombieKitMod.MODID, "jei");

    @Override
    public ResourceLocation getPluginUid() {
        return ID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(
                new ElectrolysisRecipeCategory(registration.getJeiHelpers().getGuiHelper()),
                new SaltpeterCauldronRecipeCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(SaltpeterCauldronRecipeCategory.TYPE,
                List.of(SaltpeterCauldronRecipeCategory.Recipe.BOILING));
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            registration.addRecipes(ElectrolysisRecipeCategory.TYPE,
                    ElectrolysisRecipes.getRecipes(level));
        }
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalysts(ElectrolysisRecipeCategory.TYPE, ZombieKitItems.ELECTROLYZER.get());
        registration.addRecipeCatalysts(SaltpeterCauldronRecipeCategory.TYPE, Items.CAULDRON);
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        for (int lane = 0; lane < ElectrolyzerBlockEntity.LANE_COUNT; lane++)
            registration.addRecipeClickArea(ElectrolyzerScreen.class,
                    ElectrolyzerScreen.ARROW_X, ElectrolyzerMenu.getLaneY(lane),
                    ElectrolyzerScreen.ARROW_WIDTH, ElectrolyzerScreen.ARROW_HEIGHT,
                    ElectrolysisRecipeCategory.TYPE);
    }
}
