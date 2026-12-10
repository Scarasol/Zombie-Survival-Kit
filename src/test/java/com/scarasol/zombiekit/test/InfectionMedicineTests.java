package com.scarasol.zombiekit.test;

import com.mojang.authlib.GameProfile;
import com.scarasol.sona.accessor.mixin.ILivingEntityAccessor;
import com.scarasol.sona.configuration.CommonConfig;
import com.scarasol.sona.init.SonaMobEffects;
import com.scarasol.sona.manager.InfectionManager;
import com.scarasol.zombiekit.init.ZombieKitItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder("zombiekit")
@PrefixGameTestTemplate(false)
public class InfectionMedicineTests {
    @GameTest(template = "shelter/touring_car")
    public static void suppressantReducesInfectionWithoutCooldown(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        FakePlayer player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "SuppressantTest"));
        ILivingEntityAccessor infection = (ILivingEntityAccessor) player;
        Item suppressant = ZombieKitItems.INFECTION_SUPPRESSANT.get();
        ItemStack doses = new ItemStack(suppressant, 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, doses);
        InfectionManager.setInfection(infection, 20);

        test.assertTrue(suppressant.use(level, player, InteractionHand.MAIN_HAND).getResult().consumesAction()
                && player.isUsingItem(), "The suppressant should start drinking");
        player.stopUsingItem();
        suppressant.finishUsingItem(doses, level, player);
        test.assertTrue(InfectionManager.getInfection(infection) == 8 && doses.getCount() == 1
                && player.getActiveEffects().isEmpty(), "The suppressant should remove 12 infection without potion effects");

        test.assertTrue(!player.getCooldowns().isOnCooldown(suppressant)
                && suppressant.use(level, player, InteractionHand.MAIN_HAND).getResult().consumesAction()
                && player.isUsingItem(), "A second dose should be usable immediately");
        player.stopUsingItem();
        suppressant.finishUsingItem(doses, level, player);
        test.assertTrue(InfectionManager.getInfection(infection) == 0 && doses.isEmpty(),
                "A suppressant dose should not reduce infection below zero");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void suppressantDoesNotTreatSevereInfection(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        FakePlayer player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "SevereInfectionTest"));
        ILivingEntityAccessor infection = (ILivingEntityAccessor) player;
        Item suppressant = ZombieKitItems.INFECTION_SUPPRESSANT.get();
        ItemStack dose = new ItemStack(suppressant);
        player.setItemInHand(InteractionHand.MAIN_HAND, dose);
        InfectionManager.setInfection(infection, 70.5f);

        test.assertTrue(suppressant.use(level, player, InteractionHand.MAIN_HAND).getResult() == InteractionResult.FAIL
                && !player.isUsingItem(), "Infection over 70 should prevent use");

        InfectionManager.setInfection(infection, 70);
        test.assertTrue(suppressant.use(level, player, InteractionHand.MAIN_HAND).getResult().consumesAction()
                && player.isUsingItem(), "Infection at exactly 70 should still be treatable");
        InfectionManager.setInfection(infection, 70.5f);
        player.stopUsingItem();
        suppressant.finishUsingItem(dose, level, player);
        test.assertTrue(InfectionManager.getInfection(infection) == 70.5f && dose.getCount() == 1,
                "Becoming severely infected during use should prevent treatment without consuming a dose");

        InfectionManager.setInfection(infection, 70);
        suppressant.finishUsingItem(dose, level, player);
        test.assertTrue(InfectionManager.getInfection(infection) == 58 && dose.isEmpty(),
                "A dose should work again once infection has fallen to 70");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void immunoglobulinGrantsImmunityWithoutStacking(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        FakePlayer player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "ImmunoglobulinTest"));
        ILivingEntityAccessor infection = (ILivingEntityAccessor) player;
        MobEffect immunity = SonaMobEffects.IMMUNITY.get();
        Item injector = ZombieKitItems.SPECIFIC_IMMUNOGLOBULIN.get();
        ItemStack doses = new ItemStack(injector, 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, doses);
        InfectionManager.setInfection(infection, 20);

        test.assertTrue(injector.use(level, player, InteractionHand.MAIN_HAND).getResult().consumesAction()
                && player.isUsingItem(), "The injector should start use without existing immunity");
        player.stopUsingItem();
        injector.finishUsingItem(doses, level, player);
        MobEffectInstance effect = player.getEffect(immunity);
        test.assertTrue(effect != null && effect.getAmplifier() == 0 && effect.getDuration() == 600
                && doses.getCount() == 2, "The injector should grant 30 seconds of Immunity I");
        assertInjectorRefused(test, player, doses, 600, 0, 2);

        player.removeEffect(immunity);
        player.addEffect(new MobEffectInstance(immunity, 100, 0));
        injector.finishUsingItem(doses, level, player);
        effect = player.getEffect(immunity);
        test.assertTrue(effect != null && effect.getAmplifier() == 0 && effect.getDuration() == 600
                && doses.getCount() == 1, "The injector should refresh shorter Immunity I without stacking");

        player.removeEffect(immunity);
        player.addEffect(new MobEffectInstance(immunity, 100, 1));
        assertInjectorRefused(test, player, doses, 100, 1, 1);
        player.removeEffect(immunity);
        player.addEffect(new MobEffectInstance(immunity, -1, 0));
        assertInjectorRefused(test, player, doses, -1, 0, 1);
        test.assertTrue(InfectionManager.getInfection(infection) == 20, "The injector should not reduce existing infection");
        test.succeed();
    }

    private static void assertInjectorRefused(GameTestHelper test, FakePlayer player, ItemStack doses,
                                              int duration, int amplifier, int count) {
        Item injector = doses.getItem();
        ServerLevel level = test.getLevel();
        test.assertTrue(injector.use(level, player, InteractionHand.MAIN_HAND).getResult() == InteractionResult.FAIL,
                "The injector should refuse equal, stronger or infinite immunity");
        injector.finishUsingItem(doses, level, player);
        MobEffectInstance effect = player.getEffect(SonaMobEffects.IMMUNITY.get());
        test.assertTrue(effect != null && effect.getDuration() == duration && effect.getAmplifier() == amplifier
                && doses.getCount() == count, "A refused injection should not change immunity or consume a dose");
    }

    @GameTest(template = "shelter/touring_car")
    public static void infectionMedicinesRespectDisabledInfection(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        FakePlayer player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "InfectionOffTest"));
        ILivingEntityAccessor infection = (ILivingEntityAccessor) player;
        InfectionManager.setInfection(infection, 20);

        boolean infectionOpen = CommonConfig.INFECTION_OPEN.get();
        try {
            CommonConfig.INFECTION_OPEN.set(false);
            for (Item item : new Item[]{ZombieKitItems.INFECTION_SUPPRESSANT.get(), ZombieKitItems.SPECIFIC_IMMUNOGLOBULIN.get()}) {
                ItemStack dose = new ItemStack(item);
                player.setItemInHand(InteractionHand.MAIN_HAND, dose);
                test.assertTrue(item.use(level, player, InteractionHand.MAIN_HAND).getResult() == InteractionResult.FAIL,
                        "Infection medicine should refuse use when infection is disabled");
                item.finishUsingItem(dose, level, player);
                test.assertTrue(dose.getCount() == 1 && !player.getCooldowns().isOnCooldown(item)
                        && InfectionManager.getInfection(infection) == 20 && player.getActiveEffects().isEmpty(),
                        "Disabled infection should prevent consumption and medicine effects");
            }
        } finally {
            CommonConfig.INFECTION_OPEN.set(infectionOpen);
        }
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void infectionMedicineRecipesAndLoot(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        RecipeManager recipes = level.getRecipeManager();
        Item suppressant = ZombieKitItems.INFECTION_SUPPRESSANT.get();
        Item injector = ZombieKitItems.SPECIFIC_IMMUNOGLOBULIN.get();
        NonNullList<ItemStack> inputs = NonNullList.withSize(4, ItemStack.EMPTY);
        inputs.set(0, new ItemStack(Items.BLUE_ORCHID));
        inputs.set(3, new ItemStack(ZombieKitItems.ALCOHOL.get()));
        CraftingContainer grid = new TransientCraftingContainer(null, 2, 2, inputs);
        CraftingRecipe recipe = recipes.getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow();
        ItemStack crafted = recipe.assemble(grid, level.registryAccess());
        test.assertTrue(crafted.is(suppressant) && crafted.getCount() == 1,
                "A blue orchid and alcohol should make one suppressant");
        inputs.set(0, new ItemStack(Items.BROWN_MUSHROOM));
        inputs.set(1, new ItemStack(Items.SUGAR));
        CraftingContainer oldGrid = new TransientCraftingContainer(null, 2, 2, inputs);
        test.assertTrue(!recipe.matches(oldGrid, level), "The old mushroom recipe should not make suppressant");
        test.assertTrue(recipes.getAllRecipesFor(RecipeType.CRAFTING).stream()
                .noneMatch(candidate -> candidate.getResultItem(level.registryAccess()).is(injector)),
                "The specific immunoglobulin should not be craftable");

        LootTable medical = level.getServer().getLootData().getLootTable(new ResourceLocation("zombiekit", "chests/medical"));
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(test.absolutePos(BlockPos.ZERO)))
                .create(LootContextParamSets.CHEST);
        boolean foundSuppressant = false;
        boolean foundInjector = false;
        for (long seed = 1; seed <= 256; seed++) {
            int suppressants = 0;
            int injectors = 0;
            for (ItemStack stack : medical.getRandomItems(params, seed)) {
                if (stack.is(suppressant)) suppressants += stack.getCount();
                if (stack.is(injector)) injectors += stack.getCount();
            }
            test.assertTrue(suppressants <= 2 && injectors <= 1 && (suppressants == 0 || injectors == 0),
                    "Medical loot should roll the two infection medicines as alternatives");
            foundSuppressant |= suppressants > 0;
            foundInjector |= injectors > 0;
        }
        test.assertTrue(foundSuppressant && foundInjector, "Medical loot should contain both new medicines across rolls");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void agricultureLootIncludesSmallOrchidStacks(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        LootTable agriculture = level.getServer().getLootData().getLootTable(new ResourceLocation("zombiekit", "chests/agriculture"));
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(test.absolutePos(BlockPos.ZERO)))
                .create(LootContextParamSets.CHEST);
        for (long seed = 1; seed <= 64; seed++) {
            // The general flower pool produces larger stacks.
            if (agriculture.getRandomItems(params, seed).stream()
                    .anyMatch(stack -> stack.is(Items.BLUE_ORCHID) && stack.getCount() <= 2)) {
                test.succeed();
                return;
            }
        }
        test.fail("Agriculture loot did not generate a small stack of blue orchids");
    }
}
