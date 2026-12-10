package com.scarasol.zombiekit.test;

import com.scarasol.zombiekit.init.ZombieKitItems;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;

@GameTestHolder("zombiekit")
@PrefixGameTestTemplate(false)
public class MaterialRecipeTests {
    @GameTest(template = "shelter/touring_car")
    public static void alcoholCanBeCraftedFromStackedIngredients(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        NonNullList<ItemStack> inputs = NonNullList.withSize(9, ItemStack.EMPTY);
        inputs.set(0, new ItemStack(Items.WHEAT, 64));
        inputs.set(2, new ItemStack(Items.GLASS_BOTTLE, 64));
        inputs.set(3, new ItemStack(Items.SUGAR, 64));
        inputs.set(5, new ItemStack(Items.WHEAT, 64));
        inputs.set(7, new ItemStack(Items.GLASS_BOTTLE, 64));
        CraftingContainer grid = new TransientCraftingContainer(null, 3, 3, inputs);

        CraftingRecipe recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow();
        ItemStack alcohol = recipe.assemble(grid, level.registryAccess());
        test.assertTrue(alcohol.is(ZombieKitItems.ALCOHOL.get()) && alcohol.getCount() == 2,
                "Two wheat, one sugar and two bottles should make two alcohol using stackable ingredients");
        test.assertTrue(recipe.getRemainingItems(grid).stream().allMatch(ItemStack::isEmpty),
                "Alcohol crafting should use the bottles and leave no containers in the grid");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void adhesiveAndCircuitBoardProduction(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        RecipeManager recipes = level.getRecipeManager();
        NonNullList<ItemStack> adhesiveInputs = NonNullList.withSize(4, ItemStack.EMPTY);
        adhesiveInputs.set(0, new ItemStack(ZombieKitItems.LATEX.get()));
        adhesiveInputs.set(3, new ItemStack(Items.WHEAT));
        CraftingContainer adhesiveWithoutTube = new TransientCraftingContainer(null, 2, 2, adhesiveInputs);
        test.assertTrue(recipes.getRecipeFor(RecipeType.CRAFTING, adhesiveWithoutTube, level).isEmpty(),
                "Adhesive should require plastic for the tubes");
        adhesiveInputs.set(1, new ItemStack(ZombieKitItems.PLASTICS.get()));
        CraftingContainer adhesiveGrid = new TransientCraftingContainer(null, 2, 2, adhesiveInputs);
        CraftingRecipe adhesiveRecipe = recipes.getRecipeFor(RecipeType.CRAFTING, adhesiveGrid, level).orElseThrow();
        ItemStack adhesive = adhesiveRecipe.assemble(adhesiveGrid, level.registryAccess());
        test.assertTrue(adhesive.is(ZombieKitItems.ADHESIVE.get()) && adhesive.getCount() == 2,
                "Latex, wheat and one plastic should make two adhesive");
        ItemStack bottle = adhesiveRecipe.getRemainingItems(adhesiveGrid).get(0);
        test.assertTrue(bottle.is(Items.GLASS_BOTTLE) && bottle.getCount() == 1,
                "Using latex to craft adhesive should return a glass bottle");

        NonNullList<ItemStack> boardInputs = NonNullList.withSize(9, ItemStack.EMPTY);
        boardInputs.set(0, new ItemStack(Items.COPPER_INGOT));
        boardInputs.set(1, new ItemStack(Items.REDSTONE));
        boardInputs.set(2, new ItemStack(ZombieKitItems.PLASTICS.get()));
        boardInputs.set(4, new ItemStack(ZombieKitItems.HYDROGEN_NITRATE.get()));
        CraftingContainer incompleteBoardGrid = new TransientCraftingContainer(null, 3, 3, boardInputs);
        test.assertTrue(recipes.getRecipeFor(RecipeType.CRAFTING, incompleteBoardGrid, level).isEmpty(),
                "One plastic should not be enough for a circuit board");
        boardInputs.set(3, new ItemStack(ZombieKitItems.PLASTICS.get()));
        CraftingContainer boardGrid = new TransientCraftingContainer(null, 3, 3, boardInputs);
        CraftingRecipe boardRecipe = recipes.getRecipeFor(RecipeType.CRAFTING, boardGrid, level).orElseThrow();
        ItemStack boards = boardRecipe.assemble(boardGrid, level.registryAccess());
        test.assertTrue(boards.is(ZombieKitItems.CIRCUIT_BOARD.get()) && boards.getCount() == 2,
                "Copper, redstone, nitric acid and two plastics should make two circuit boards");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void electronicsUseCircuitBoards(GameTestHelper test) {
        RecipeManager recipes = test.getLevel().getRecipeManager();
        List<RegistryObject<Item>> devices = List.of(
                ZombieKitItems.GENERATOR, ZombieKitItems.CHARGER, ZombieKitItems.UV_LAMP,
                ZombieKitItems.VACUUM_PACKAGING_MACHINE, ZombieKitItems.HELMET_FLASHLIGHT,
                ZombieKitItems.POCKET_RADIO, ZombieKitItems.ULTRA_WIDEBAND_RADAR, ZombieKitItems.NIGHT_OPTIC,
                ZombieKitItems.THERMAL_OPTIC, ZombieKitItems.DRONE_COMPONENTS, ZombieKitItems.CHAINSAW,
                ZombieKitItems.EXO_HELMET, ZombieKitItems.EXO_CHESTPLATE);
        ItemStack board = ZombieKitItems.CIRCUIT_BOARD.get().getDefaultInstance();
        for (RegistryObject<Item> device : devices) {
            long boardCount = recipes.byKey(device.getId()).orElseThrow().getIngredients().stream()
                    .filter(ingredient -> ingredient.test(board)).count();
            test.assertTrue(boardCount == 1, device.getId() + " should require one circuit board");
        }
        test.assertTrue(recipes.byKey(ZombieKitItems.BATTERY.getId()).orElseThrow().getIngredients().stream()
                        .noneMatch(ingredient -> ingredient.test(board)),
                "The battery should not require a circuit board");
        test.succeed();
    }
}
