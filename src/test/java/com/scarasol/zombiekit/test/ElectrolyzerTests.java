package com.scarasol.zombiekit.test;

import com.scarasol.zombiekit.block.ElectrolyzerBlock;
import com.scarasol.zombiekit.block.entity.ElectrolyzerBlockEntity;
import com.scarasol.zombiekit.block.entity.GeneratorBlockEntity;
import com.scarasol.zombiekit.config.CommonConfig;
import com.scarasol.zombiekit.init.ZombieKitBlocks;
import com.scarasol.zombiekit.init.ZombieKitItems;
import com.scarasol.zombiekit.inventory.GeneratorMenu;
import com.scarasol.zombiekit.recipe.ElectrolysisRecipe;
import com.scarasol.zombiekit.recipe.ElectrolysisRecipes;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

import java.util.List;

import static com.scarasol.zombiekit.block.entity.ElectrolyzerBlockEntity.getOutputSlot;

@GameTestHolder("zombiekit")
@PrefixGameTestTemplate(false)
public class ElectrolyzerTests {
    @GameTest(template = "shelter/touring_car", timeoutTicks = 80)
    public static void electrolysisOccupiesTwoCells(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        BlockPos primary = test.absolutePos(new BlockPos(2, 1, 2));
        Block block = ZombieKitBlocks.ELECTROLYZER.get();
        BlockState state = block.defaultBlockState();
        BlockPos secondary = primary.east();
        level.setBlockAndUpdate(primary, state);
        block.setPlacedBy(level, primary, state, null, new ItemStack(block));
        test.assertTrue(level.getBlockState(secondary).is(block)
                && level.getBlockState(secondary).getValue(ElectrolyzerBlock.SECONDARY), "Secondary cell missing");
        test.assertTrue(level.getBlockEntity(secondary) == null, "Duplicate block entity");
        level.destroyBlock(secondary, true);
        test.assertTrue(level.getBlockState(primary).isAir() && level.getBlockState(secondary).isAir(), "Half left behind");
        test.assertItemEntityCountIs(block.asItem(), new BlockPos(3, 1, 2), 3, 1);
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car", timeoutTicks = 400)
    public static void electrolysisPausesAndResumesWithoutLosingProgress(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        BlockPos pos = test.absolutePos(new BlockPos(2, 1, 2));
        Block block = ZombieKitBlocks.ELECTROLYZER.get();
        BlockState state = block.defaultBlockState().setValue(ElectrolyzerBlock.FACING, Direction.WEST);
        level.setBlockAndUpdate(pos, state);
        block.setPlacedBy(level, pos, state, null, new ItemStack(block));
        ElectrolyzerBlockEntity furnace = (ElectrolyzerBlockEntity) level.getBlockEntity(pos);
        IEnergyStorage power = furnace.getCapability(ForgeCapabilities.ENERGY).orElseThrow(IllegalStateException::new);
        int cost = CommonConfig.ELECTROLYSIS_POWER.get();
        test.assertTrue(furnace.getItems().insertItem(0,
                new ItemStack(Items.DEEPSLATE_IRON_ORE), false).isEmpty(), "Tagged ore should be accepted");
        test.assertTrue(power.receiveEnergy(cost, false) == cost, "Expected to be able to run for one tick");
        ElectrolyzerBlockEntity.serverTick(level, pos, furnace.getBlockState(), furnace);
        test.assertTrue(furnace.isRunning() && furnace.getProgress(0) == 1 && furnace.getDuration(0) == 100,
                "Expected one powered tick of a five-second batch");
        ElectrolyzerBlockEntity.serverTick(level, pos, furnace.getBlockState(), furnace);
        test.assertTrue(!furnace.isRunning() && furnace.getProgress(0) == 1, "Missing power should pause progress");

        int remaining = furnace.getDuration(0) - furnace.getProgress(0);
        for (int tick = 0; tick < remaining; tick++) {
            power.receiveEnergy(cost, false);
            ElectrolyzerBlockEntity.serverTick(level, pos, furnace.getBlockState(), furnace);
        }
        test.assertTrue(furnace.getItems().getStackInSlot(0).isEmpty()
                && furnace.getItems().getStackInSlot(getOutputSlot(0, 0)).is(Items.IRON_INGOT)
                && furnace.getItems().getStackInSlot(getOutputSlot(0, 0)).getCount() == 3,
                "Expected three ingots from one deepslate iron ore");
        test.assertTrue(furnace.getEnergy() == 0, "Batch must use the configured FE/t");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void electrolysisLanesRunAndPauseIndependently(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        BlockPos pos = test.absolutePos(new BlockPos(2, 1, 2));
        Block block = ZombieKitBlocks.ELECTROLYZER.get();
        BlockState state = block.defaultBlockState();
        level.setBlockAndUpdate(pos, state);
        block.setPlacedBy(level, pos, state, null, new ItemStack(block));

        ElectrolyzerBlockEntity furnace = (ElectrolyzerBlockEntity) level.getBlockEntity(pos);
        IEnergyStorage power = furnace.getCapability(ForgeCapabilities.ENERGY).orElseThrow(IllegalStateException::new);
        int cost = CommonConfig.ELECTROLYSIS_POWER.get();
        List<Item> inputs = List.of(Items.RAW_IRON, Items.RAW_COPPER, Items.RAW_GOLD);
        for (int lane = 0; lane < inputs.size(); lane++)
            furnace.getItems().setStackInSlot(lane, new ItemStack(inputs.get(lane)));

        for (int tick = 0; tick < inputs.size(); tick++) {
            power.receiveEnergy(cost, false);
            ElectrolyzerBlockEntity.serverTick(level, pos, furnace.getBlockState(), furnace);
        }
        for (int lane = 0; lane < inputs.size(); lane++)
            test.assertTrue(furnace.getProgress(lane) == 1, "Limited power must be shared between active lanes");

        for (int tick = 1; tick < 25; tick++) {
            test.assertTrue(power.receiveEnergy(cost * inputs.size(), false) == cost * inputs.size(),
                    "The furnace must accept enough power to sustain all lanes");
            ElectrolyzerBlockEntity.serverTick(level, pos, furnace.getBlockState(), furnace);
        }
        test.assertTrue(furnace.getPowerUsage() == cost * inputs.size() && furnace.getEnergy() == 0,
                "Each active lane must consume its own power");

        for (int column = 0; column < ElectrolysisRecipe.MAX_RESULTS; column++)
            furnace.getItems().setStackInSlot(getOutputSlot(1, column), new ItemStack(Items.COPPER_INGOT, 64));
        for (int tick = 25; tick < 100; tick++) {
            power.receiveEnergy(cost * 2, false);
            ElectrolyzerBlockEntity.serverTick(level, pos, furnace.getBlockState(), furnace);
        }
        ItemStack iron = furnace.getItems().getStackInSlot(getOutputSlot(0, 0));
        ItemStack gold = furnace.getItems().getStackInSlot(getOutputSlot(2, 0));
        test.assertTrue(iron.is(Items.IRON_INGOT) && iron.getCount() == 3 && gold.is(Items.GOLD_INGOT) && gold.getCount() == 3,
                "A blocked copper lane must not stop iron and gold from finishing together");
        test.assertTrue(furnace.getProgress(1) == 25 && furnace.getEnergy() == 0 && furnace.getPowerUsage() == cost * 2,
                "The blocked lane must retain progress and consume no power");

        CompoundTag saved = furnace.saveWithoutMetadata();
        furnace.load(saved);
        test.assertTrue(furnace.getProgress(0) == 0 && furnace.getProgress(1) == 25 && furnace.getProgress(2) == 0
                        && furnace.getItems().getStackInSlot(getOutputSlot(2, 0)).is(Items.GOLD_INGOT),
                "Each lane's items and progress must survive a save and reload");

        IItemHandler drain = furnace.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.DOWN)
                .orElseThrow(IllegalStateException::new);
        test.assertTrue(drain.extractItem(ElectrolysisRecipe.MAX_RESULTS, 64, false).getCount() == 64,
                "The second lane must be exposed underneath");
        for (int tick = 25; tick < 100; tick++) {
            power.receiveEnergy(cost, false);
            ElectrolyzerBlockEntity.serverTick(level, pos, furnace.getBlockState(), furnace);
        }
        ItemStack copper = furnace.getItems().getStackInSlot(getOutputSlot(1, 0));
        test.assertTrue(copper.is(Items.COPPER_INGOT) && copper.getCount() == 3, "The copper lane must resume where it paused");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void electrolysisStacksTripleYieldAcrossOutputs(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        BlockPos pos = test.absolutePos(new BlockPos(2, 1, 2));
        Block block = ZombieKitBlocks.ELECTROLYZER.get();
        BlockState state = block.defaultBlockState();
        level.setBlockAndUpdate(pos, state);
        block.setPlacedBy(level, pos, state, null, new ItemStack(block));
        ElectrolyzerBlockEntity furnace = (ElectrolyzerBlockEntity) level.getBlockEntity(pos);

        furnace.getItems().setStackInSlot(0, new ItemStack(Items.RAW_IRON, 64));
        IEnergyStorage power = furnace.getCapability(ForgeCapabilities.ENERGY).orElseThrow(IllegalStateException::new);
        int cost = CommonConfig.ELECTROLYSIS_POWER.get();
        for (int tick = 0; tick < 64 * 100; tick++) {
            power.receiveEnergy(cost, false);
            ElectrolyzerBlockEntity.serverTick(level, pos, furnace.getBlockState(), furnace);
        }
        test.assertTrue(furnace.getItems().getStackInSlot(0).isEmpty(), "A full stack of ore must finish without extraction");
        for (int column = 0; column < ElectrolysisRecipe.MAX_RESULTS; column++) {
            ItemStack stack = furnace.getItems().getStackInSlot(getOutputSlot(0, column));
            test.assertTrue(stack.is(Items.IRON_INGOT) && stack.getCount() == 64,
                    "The 192 new ingots must fill all three output slots in the lane");
        }
        test.assertTrue(furnace.getItems().getStackInSlot(getOutputSlot(1, 0)).isEmpty(), "Output must stay in the same lane");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void electrolysisWaitsForEveryResultToFit(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        BlockPos pos = test.absolutePos(new BlockPos(2, 1, 2));
        Block block = ZombieKitBlocks.ELECTROLYZER.get();
        BlockState state = block.defaultBlockState();
        level.setBlockAndUpdate(pos, state);
        block.setPlacedBy(level, pos, state, null, new ItemStack(block));
        ElectrolyzerBlockEntity furnace = (ElectrolyzerBlockEntity) level.getBlockEntity(pos);

        ElectrolysisRecipe recipe = ElectrolysisRecipes.getRecipes(level).stream()
                .filter(entry -> entry.id().getPath().equals("electrolysis/test_multi_result"))
                .findFirst().orElseThrow(IllegalStateException::new);
        ElectrolysisRecipe.Serializer serializer = new ElectrolysisRecipe.Serializer();
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            serializer.toNetwork(buffer, recipe);
            ElectrolysisRecipe decoded = serializer.fromNetwork(recipe.id(), buffer);
            test.assertTrue(decoded.results().size() == 3 && buffer.readableBytes() == 0
                            && ItemStack.matches(decoded.results().get(0), new ItemStack(Items.REDSTONE, 2))
                            && ItemStack.matches(decoded.results().get(1), new ItemStack(Items.GLOWSTONE_DUST))
                            && ItemStack.matches(decoded.results().get(2), new ItemStack(Items.QUARTZ)),
                    "All results must reach the client in recipe order");
        } finally {
            buffer.release();
        }

        furnace.getItems().setStackInSlot(0, new ItemStack(Items.DEAD_BUSH));
        int redstone = getOutputSlot(0, 0);
        int glowstone = getOutputSlot(0, 1);
        int quartz = getOutputSlot(0, 2);
        furnace.getItems().setStackInSlot(redstone, new ItemStack(Items.REDSTONE, 62));
        furnace.getItems().setStackInSlot(glowstone, new ItemStack(Items.GLOWSTONE_DUST, 63));
        furnace.getItems().setStackInSlot(quartz, new ItemStack(Items.QUARTZ, 64));
        IEnergyStorage power = furnace.getCapability(ForgeCapabilities.ENERGY).orElseThrow(IllegalStateException::new);
        int cost = CommonConfig.ELECTROLYSIS_POWER.get();
        power.receiveEnergy(cost, false);
        for (int tick = 0; tick < recipe.ticks(); tick++)
            ElectrolyzerBlockEntity.serverTick(level, pos, furnace.getBlockState(), furnace);
        test.assertTrue(furnace.getItems().getStackInSlot(0).is(Items.DEAD_BUSH) && furnace.getEnergy() == cost
                        && furnace.getProgress(0) == 0 && furnace.getItems().getStackInSlot(redstone).getCount() == 62
                        && furnace.getItems().getStackInSlot(glowstone).getCount() == 63,
                "A blocked byproduct must prevent any output, input consumption or power use");

        furnace.getItems().extractItem(quartz, 1, false);
        for (int tick = 0; tick < recipe.ticks(); tick++) {
            power.receiveEnergy(cost, false);
            ElectrolyzerBlockEntity.serverTick(level, pos, furnace.getBlockState(), furnace);
        }
        test.assertTrue(furnace.getItems().getStackInSlot(0).isEmpty() && furnace.getItems().getStackInSlot(redstone).getCount() == 64
                        && furnace.getItems().getStackInSlot(glowstone).getCount() == 64
                        && furnace.getItems().getStackInSlot(quartz).getCount() == 64,
                "All three outputs must be produced together once there is room");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car", timeoutTicks = 720)
    public static void electrolysisHoppersDrainOnlyOutput(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        BlockPos pos = test.absolutePos(new BlockPos(2, 2, 2));
        BlockPos outputHopperPos = pos.below();
        BlockPos chestPos = outputHopperPos.east();
        BlockPos lockPos = outputHopperPos.west();
        Block block = ZombieKitBlocks.ELECTROLYZER.get();
        BlockState state = block.defaultBlockState();
        level.setBlockAndUpdate(lockPos, Blocks.REDSTONE_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(chestPos, Blocks.CHEST.defaultBlockState());
        level.setBlockAndUpdate(outputHopperPos, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(pos, state);
        block.setPlacedBy(level, pos, state, null, new ItemStack(block));
        level.setBlockAndUpdate(pos.above(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));

        ElectrolyzerBlockEntity furnace = (ElectrolyzerBlockEntity) level.getBlockEntity(pos);
        HopperBlockEntity inputHopper = (HopperBlockEntity) level.getBlockEntity(pos.above());
        ChestBlockEntity chest = (ChestBlockEntity) level.getBlockEntity(chestPos);
        IEnergyStorage power = furnace.getCapability(ForgeCapabilities.ENERGY).orElseThrow(IllegalStateException::new);
        int cost = CommonConfig.ELECTROLYSIS_POWER.get();
        for (int tick = 0; tick < 400; tick++)
            power.receiveEnergy(cost, false);
        inputHopper.setItem(0, new ItemStack(Items.RAW_IRON, 2));
        inputHopper.setItem(1, new ItemStack(Items.RAW_COPPER));
        inputHopper.setItem(2, new ItemStack(Items.RAW_GOLD));
        furnace.getItems().setStackInSlot(getOutputSlot(0, 0), new ItemStack(Items.IRON_INGOT, 63));
        furnace.getItems().setStackInSlot(getOutputSlot(0, 1), new ItemStack(Items.WOODEN_SWORD));
        furnace.getItems().setStackInSlot(getOutputSlot(0, 2), new ItemStack(Items.WOODEN_SWORD));

        test.runAtTickTime(40, () -> {
            test.assertTrue(inputHopper.isEmpty()
                            && furnace.getItems().getStackInSlot(0).getCount() == 2
                            && furnace.getItems().getStackInSlot(1).is(Items.RAW_COPPER)
                            && furnace.getItems().getStackInSlot(2).is(Items.RAW_GOLD),
                    "The top hopper must fill all three lanes with matching raw minerals");
            test.assertTrue(furnace.getProgress(0) == 0 && furnace.getProgress(1) > 0 && furnace.getProgress(2) > 0,
                    "Only the lane whose output does not fit should wait");
            level.setBlockAndUpdate(lockPos, Blocks.AIR.defaultBlockState());
        });

        test.succeedWhen(() -> {
            test.assertTrue(chest.countItem(Items.IRON_INGOT) == 69 && chest.countItem(Items.COPPER_INGOT) == 3
                            && chest.countItem(Items.GOLD_INGOT) == 3 && chest.countItem(Items.WOODEN_SWORD) == 2
                            && chest.countItem(Items.RAW_IRON) == 0
                            && chest.countItem(Items.RAW_COPPER) == 0 && chest.countItem(Items.RAW_GOLD) == 0,
                    "The bottom hopper must deliver every ingot and no raw minerals to the chest");
            for (int slot = 0; slot < ElectrolyzerBlockEntity.SLOT_COUNT; slot++)
                test.assertTrue(furnace.getItems().getStackInSlot(slot).isEmpty(), "All lanes must finish and drain");
        });
    }

    @GameTest(template = "shelter/touring_car")
    public static void electrolysisRecipesLoad(GameTestHelper test) {
        List<ElectrolysisRecipe> recipes = ElectrolysisRecipes.getRecipes(test.getLevel());
        ElectrolysisRecipe nitrate = recipes.stream()
                .filter(recipe -> recipe.ingredient().test(new ItemStack(ZombieKitItems.SALTPETER_SOIL.get())))
                .findFirst().orElseThrow(() -> new IllegalStateException("Missing saltpeter soil recipe"));
        test.assertTrue(nitrate.inputCount() == 4 && nitrate.results().size() == 1
                && ItemStack.matches(nitrate.results().get(0), new ItemStack(ZombieKitItems.SALTPETER.get(), 12))
                && nitrate.ticks() == 100, "Unexpected saltpeter batch");
        for (Item input : List.of(Items.RAW_IRON, Items.RAW_COPPER, Items.RAW_GOLD,
                Items.IRON_ORE, Items.COPPER_ORE, Items.GOLD_ORE)) {
            long matches = recipes.stream().filter(recipe -> recipe.matchesInput(new ItemStack(input))
                    && recipe.id().getPath().startsWith("electrolysis/blasting/minecraft/")
                    && recipe.ticks() == 100 && recipe.results().size() == 1 && recipe.results().get(0).getCount() == 3).count();
            test.assertTrue(matches == 1, "Expected one derived recipe for " + input);
        }
        test.assertTrue(recipes.stream().noneMatch(recipe -> recipe.matchesInput(new ItemStack(Items.COAL))),
                "Coal tar must not be inherited");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void electrolysisFiltersAndOverridesBlastingRecipes(GameTestHelper test) {
        ElectrolysisRecipe explicit = new ElectrolysisRecipe(new ResourceLocation("zombiekit", "test_explicit"),
                Ingredient.of(Items.RAW_IRON), 2, List.of(new ItemStack(Items.IRON_INGOT)), 100);
        ItemStack result = new ItemStack(Items.IRON_INGOT, 2);
        BlastingRecipe mixed = new BlastingRecipe(new ResourceLocation("testpack", "mixed"), "",
                CookingBookCategory.BLOCKS, Ingredient.of(Items.RAW_IRON, Items.IRON_ORE, Items.STICK),
                result, 0, 20);
        BlastingRecipe nonIngot = new BlastingRecipe(new ResourceLocation("testpack", "non_ingot"), "",
                CookingBookCategory.MISC, Ingredient.of(Items.COPPER_ORE), new ItemStack(Items.DIAMOND), 0, 20);
        BlastingRecipe brick = new BlastingRecipe(new ResourceLocation("testpack", "brick"), "",
                CookingBookCategory.MISC, Ingredient.of(Items.GOLD_ORE), new ItemStack(Items.BRICK), 0, 20);
        BlastingRecipe oversized = new BlastingRecipe(new ResourceLocation("testpack", "oversized"), "",
                CookingBookCategory.MISC, Ingredient.of(Items.RAW_GOLD), new ItemStack(Items.GOLD_INGOT, 22), 0, 20);
        RecipeManager manager = new RecipeManager();
        manager.replaceRecipes(List.of(explicit, mixed, nonIngot, brick, oversized));
        List<ElectrolysisRecipe> recipes = ElectrolysisRecipes.collect(manager, test.getLevel().registryAccess());
        test.assertTrue(recipes.size() == 2 && recipes.get(0) == explicit, "Only the explicit and eligible recipes should load");
        ElectrolysisRecipe derived = recipes.get(1);
        test.assertTrue(derived.matchesInput(new ItemStack(Items.IRON_ORE)) && derived.results().get(0).getCount() == 6
                        && derived.ticks() == 100 && result.getCount() == 2,
                "Deriving a recipe must triple its result without changing the blasting recipe");
        test.assertTrue(!derived.matchesInput(new ItemStack(Items.RAW_IRON))
                        && !derived.matchesInput(new ItemStack(Items.STICK)),
                "A derived recipe must omit overridden and non-mineral inputs");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car", timeoutTicks = 300)
    public static void generatorCanPowerElectrolysisWirelessly(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        BlockPos furnacePos = test.absolutePos(new BlockPos(2, 1, 2));
        BlockPos generatorPos = furnacePos.above(3);
        Block block = ZombieKitBlocks.ELECTROLYZER.get();
        BlockState state = block.defaultBlockState();
        level.setBlockAndUpdate(furnacePos, state);
        block.setPlacedBy(level, furnacePos, state, null, new ItemStack(block));
        level.setBlockAndUpdate(generatorPos, ZombieKitBlocks.GENERATOR.get().defaultBlockState());

        ElectrolyzerBlockEntity furnace = (ElectrolyzerBlockEntity) level.getBlockEntity(furnacePos);
        GeneratorBlockEntity generator = (GeneratorBlockEntity) level.getBlockEntity(generatorPos);
        furnace.getItems().setStackInSlot(0, new ItemStack(Items.RAW_COPPER));
        generator.getFuelSlot().insertItem(0, new ItemStack(ZombieKitItems.ALCOHOL.get()), false);
        generator.toggle();

        test.succeedWhen(() -> test.assertTrue(
                furnace.getItems().getStackInSlot(getOutputSlot(0, 0)).is(Items.COPPER_INGOT)
                        && furnace.getItems().getStackInSlot(getOutputSlot(0, 0)).getCount() == 3,
                "The wireless generator must complete a full electrolysis batch"));
    }

    @GameTest(template = "shelter/touring_car")
    public static void generatorReturnsBottlesWhenFuelStarts(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        BlockPos pos = test.absolutePos(new BlockPos(2, 1, 2));
        level.setBlockAndUpdate(pos, ZombieKitBlocks.GENERATOR.get().defaultBlockState());
        GeneratorBlockEntity generator = (GeneratorBlockEntity) level.getBlockEntity(pos);
        ItemStackHandler oldFuel = new ItemStackHandler(1);
        oldFuel.setStackInSlot(0, new ItemStack(ZombieKitItems.ALCOHOL.get(), 2));
        CompoundTag save = generator.saveWithoutMetadata();
        save.put("Fuel", oldFuel.serializeNBT());
        save.putBoolean("Enabled", true);
        save.putInt("BurnTime", 1);
        generator.load(save);
        ItemStackHandler slots = generator.getFuelSlot();
        test.assertTrue(slots.getSlots() == 2 && slots.getStackInSlot(1).isEmpty(), "Missing return slot after migration");
        slots.setStackInSlot(1, new ItemStack(Items.GLASS_BOTTLE, 64));
        GeneratorBlockEntity.serverTick(level, pos, level.getBlockState(pos), generator);
        test.assertTrue(generator.getBurnTime() == 0 && generator.getGeneration() > 0, "Finish burning the current fuel");
        GeneratorBlockEntity.serverTick(level, pos, level.getBlockState(pos), generator);
        test.assertTrue(generator.getGeneration() == 0 && slots.getStackInSlot(0).getCount() == 2, "Full output must preserve fuel");
        Player player = test.makeMockSurvivalPlayer();
        GeneratorMenu menu = new GeneratorMenu(0, player.getInventory(), generator);
        test.assertTrue(!menu.getSlot(1).mayPlace(new ItemStack(Items.GLASS_BOTTLE))
                && menu.quickMoveStack(player, 1).getCount() == 64 && slots.getStackInSlot(1).isEmpty(), "Output is take-only");
        GeneratorBlockEntity.serverTick(level, pos, level.getBlockState(pos), generator);
        generator.load(generator.saveWithoutMetadata());
        test.assertTrue(slots.getStackInSlot(1).is(Items.GLASS_BOTTLE) && slots.getStackInSlot(1).getCount() == 1
                && slots.getStackInSlot(0).getCount() == 1 && generator.getBurnTime() > 0, "One bottle per new fuel, saved across reload");
        test.succeed();
    }
}
