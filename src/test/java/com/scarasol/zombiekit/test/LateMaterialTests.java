package com.scarasol.zombiekit.test;

import com.scarasol.zombiekit.init.ZombieKitItems;
import com.scarasol.zombiekit.recipe.ElectrolysisRecipe;
import com.scarasol.zombiekit.recipe.ElectrolysisRecipes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PitcherCropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("zombiekit")
@PrefixGameTestTemplate(false)
public class LateMaterialTests {
    @GameTest(template = "shelter/touring_car", batch = "late_materials")
    public static void processedMaterials(GameTestHelper test) {
        assertBatch(test, Items.DIORITE, 8, ZombieKitItems.ALUMINUM_INGOT.get(), 100);
        assertBatch(test, Items.CHARCOAL, 4, ZombieKitItems.ACTIVATED_CARBON.get(), 100);
        test.succeed();
    }

    private static void assertBatch(GameTestHelper test, Item input, int count, Item output, int ticks) {
        ElectrolysisRecipe recipe = ElectrolysisRecipes.getRecipes(test.getLevel()).stream()
                .filter(entry -> entry.matchesInput(new ItemStack(input, count))).findFirst().orElseThrow();
        test.assertTrue(!recipe.matchesInput(new ItemStack(input, count - 1)) && recipe.ticks() == ticks
                && recipe.results().size() == 1 && ItemStack.matches(recipe.results().get(0), new ItemStack(output, 2)),
                "Incorrect batch for " + input);
    }

    @GameTest(template = "shelter/touring_car", batch = "late_materials")
    public static void equipmentUsesProcessedMaterials(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        ItemStack aluminum = ZombieKitItems.ALUMINUM_INGOT.get().getDefaultInstance();
        List<Ingredient> drone = level.getRecipeManager().byKey(ZombieKitItems.DRONE_COMPONENTS.getId()).orElseThrow().getIngredients();
        List<Ingredient> optic = level.getRecipeManager().byKey(ZombieKitItems.THERMAL_OPTIC.getId()).orElseThrow().getIngredients();
        Ingredient filter = level.getRecipeManager().byKey(ZombieKitItems.HALF_RESPIRATOR.getId()).orElseThrow().getIngredients().get(4);
        test.assertTrue(drone.get(5).test(aluminum), "Drone frame should use aluminum");
        test.assertTrue(optic.get(3).test(aluminum) && optic.get(5).test(aluminum), "Thermal optic housing should use two aluminum ingots");
        test.assertTrue(filter.test(Items.CHARCOAL.getDefaultInstance()) && filter.test(ZombieKitItems.ACTIVATED_CARBON.get().getDefaultInstance())
                && !filter.test(Items.COAL.getDefaultInstance()), "Respirator should accept charcoal or activated carbon");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car", batch = "late_materials")
    public static void extensionUsesBambooAndWearsSandpaper(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        NonNullList<ItemStack> inputs = NonNullList.withSize(9, ItemStack.EMPTY);
        inputs.set(1, new ItemStack(Items.BAMBOO));
        inputs.set(4, new ItemStack(Items.BAMBOO));
        inputs.set(5, new ItemStack(Items.COPPER_INGOT));
        inputs.set(6, new ItemStack(Items.RABBIT_HIDE));
        inputs.set(7, new ItemStack(ZombieKitItems.PRIMARY_EXTEND_WEIGHTED_GRIP.get()));
        ItemStack paper = new ItemStack(ZombieKitItems.SANDPAPER.get());
        for (int use = 1; use <= 5; use++) {
            inputs.set(3, paper);
            CraftingContainer grid = new TransientCraftingContainer(null, 3, 3, inputs);
            CraftingRecipe recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow();
            test.assertTrue(recipe.assemble(grid, level.registryAccess()).is(ZombieKitItems.IMPROVED_EXTEND_WEIGHTED_GRIP.get()),
                    "Wrong extension recipe");
            paper = recipe.getRemainingItems(grid).get(3);
            test.assertTrue(use == 5 ? paper.isEmpty() : paper.is(ZombieKitItems.SANDPAPER.get()) && paper.getDamageValue() == use,
                    "Incorrect sandpaper remainder after use " + use);
        }
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car", batch = "late_materials")
    public static void pitcherPodsOnlyMultiplyAtMaturity(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        BlockPos pos = test.absolutePos(BlockPos.ZERO);
        for (int age = 0; age <= 4; age++) {
            for (DoubleBlockHalf half : DoubleBlockHalf.values()) {
                BlockState crop = Blocks.PITCHER_CROP.defaultBlockState().setValue(PitcherCropBlock.AGE, age)
                        .setValue(PitcherCropBlock.HALF, half);
                List<ItemStack> drops = Block.getDrops(crop, level, pos, null);
                test.assertTrue(count(drops, Items.PITCHER_POD) == (half == DoubleBlockHalf.UPPER ? 0 : age == 4 ? 2 : 1)
                        && count(drops, Items.PITCHER_PLANT) == (half == DoubleBlockHalf.LOWER && age == 4 ? 1 : 0),
                        "Wrong crop drops at age " + age + " for " + half);
            }
        }
        List<ItemStack> flower = Block.getDrops(Blocks.PITCHER_PLANT.defaultBlockState(), level, pos, null);
        test.assertTrue(count(flower, Items.PITCHER_PLANT) == 1 && count(flower, Items.PITCHER_POD) == 0,
                "Decorative pitcher plants must not propagate");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car", batch = "late_materials")
    public static void agricultureCanStartPitcherFarming(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(test.absolutePos(BlockPos.ZERO)))
                .create(LootContextParamSets.CHEST);
        for (String id : List.of("minecraft:chests/village/village_plains_house", "zombiekit:chests/agriculture")) {
            LootTable table = level.getServer().getLootData().getLootTable(new ResourceLocation(id));
            int hits = 0;
            for (long seed = 1; seed <= 256; seed++) {
                int pods = count(table.getRandomItems(params, seed), Items.PITCHER_POD);
                test.assertTrue(pods <= 1, "Expected at most one starting pod from " + id);
                hits += pods;
            }
            if (id.startsWith("minecraft:"))
                test.assertTrue(hits == 0, "Vanilla village loot should be unchanged");
            else
                test.assertTrue(hits > 0 && hits < 64, "Expected occasional starting pods from " + id + ", got " + hits);
        }
        test.succeed();
    }

    private static int count(List<ItemStack> drops, Item item) {
        return drops.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }
}
