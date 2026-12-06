package com.scarasol.zombiekit.test;

import com.scarasol.zombiekit.init.ZombieKitItems;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("zombiekit")
@PrefixGameTestTemplate(false)
public class PlasticRecipeTests {
    @GameTest(template = "shelter/touring_car")
    public static void phenolicPlasticProduction(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        RecipeManager recipes = level.getRecipeManager();
        SimpleContainer coal = new SimpleContainer(new ItemStack(Items.COAL));
        BlastingRecipe blasting = recipes.getRecipeFor(RecipeType.BLASTING, coal, level).orElseThrow();
        ItemStack coalTar = blasting.assemble(coal, level.registryAccess());
        test.assertTrue(coalTar.is(ZombieKitItems.COAL_TAR.get()) && coalTar.getCount() == 1,
                "Blasting coal should produce one coal tar");
        test.assertTrue(recipes.getRecipeFor(RecipeType.SMELTING, coal, level)
                        .filter(recipe -> recipe.getResultItem(level.registryAccess()).is(ZombieKitItems.COAL_TAR.get())).isEmpty(),
                "Coal tar should require a blast furnace");

        NonNullList<ItemStack> grid = NonNullList.withSize(9, ItemStack.EMPTY);
        grid.set(0, new ItemStack(Items.BIRCH_PLANKS));
        grid.set(3, new ItemStack(Items.GLASS_BOTTLE));
        CraftingContainer vinegarGrid = new TransientCraftingContainer(null, 3, 3, grid);
        CraftingRecipe vinegarRecipe = recipes.getRecipeFor(RecipeType.CRAFTING, vinegarGrid, level).orElseThrow();
        ItemStack vinegar = vinegarRecipe.assemble(vinegarGrid, level.registryAccess());
        test.assertTrue(vinegar.is(ZombieKitItems.WOOD_VINEGAR.get()) && vinegar.getCount() == 1,
                "Planks and a glass bottle should make one wood vinegar");
        test.assertTrue(vinegarRecipe.getRemainingItems(vinegarGrid).get(3).isEmpty(),
                "The empty bottle should be used to hold the vinegar");

        NonNullList<ItemStack> inputs = NonNullList.withSize(9, ItemStack.EMPTY);
        inputs.set(1, coalTar);
        inputs.set(5, vinegar);
        inputs.set(6, new ItemStack(Items.COPPER_INGOT));
        CraftingContainer plasticGrid = new TransientCraftingContainer(null, 3, 3, inputs);
        CraftingRecipe plasticRecipe = recipes.getRecipeFor(RecipeType.CRAFTING, plasticGrid, level).orElseThrow();
        ItemStack plastics = plasticRecipe.assemble(plasticGrid, level.registryAccess());
        test.assertTrue(plastics.is(ZombieKitItems.PLASTICS.get()) && plastics.getCount() == 2,
                "The new recipe should produce two plastics");
        NonNullList<ItemStack> remaining = plasticRecipe.getRemainingItems(plasticGrid);
        test.assertTrue(remaining.get(5).is(Items.GLASS_BOTTLE) && remaining.get(5).getCount() == 1
                        && remaining.stream().filter(stack -> !stack.isEmpty()).count() == 1,
                "Crafting plastics should return one empty glass bottle");
        test.assertTrue(recipes.byKey(new ResourceLocation("zombiekit", "camphor")).isEmpty(),
                "The camphor recipe should be removed");
        test.succeed();
    }
}
