package com.scarasol.zombiekit.test;

import com.mojang.authlib.GameProfile;
import com.scarasol.sona.accessor.mixin.ILivingEntityAccessor;
import com.scarasol.sona.init.SonaMobEffects;
import com.scarasol.sona.manager.InjuryManager;
import com.scarasol.zombiekit.init.ZombieKitItems;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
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
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder("zombiekit")
@PrefixGameTestTemplate(false)
public class BasicMedicineTests {
    @GameTest(template = "shelter/touring_car")
    public static void improvisedDressingTopsUpBandaging(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        FakePlayer player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "DressingTest"));
        ILivingEntityAccessor injury = (ILivingEntityAccessor) player;
        Item dressing = ZombieKitItems.IMPROVISED_DRESSING.get();
        ItemStack doses = new ItemStack(dressing, 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, doses);
        player.setHealth(12);
        InjuryManager.setInjury(injury, 65);
        InjuryManager.setBandageSafe(injury, 4);

        test.assertTrue(dressing.use(level, player, InteractionHand.MAIN_HAND).getResult().consumesAction()
                && player.isUsingItem() && player.getUseItemRemainingTicks() == 30,
                "The dressing should take 30 ticks to apply");
        player.stopUsingItem();
        dressing.finishUsingItem(doses, level, player);
        test.assertTrue(InjuryManager.getBandage(injury) == 10 && doses.getCount() == 1
                && InjuryManager.getInjury(injury) == 65 && player.getHealth() == 12 && player.getActiveEffects().isEmpty(),
                "The dressing should top up bandaging to 10 without direct healing");

        InjuryManager.setBandageSafe(injury, 20);
        test.assertTrue(dressing.use(level, player, InteractionHand.MAIN_HAND).getResult() == InteractionResult.FAIL,
                "The dressing should refuse use when bandaging is already stronger");
        dressing.finishUsingItem(doses, level, player);
        test.assertTrue(InjuryManager.getBandage(injury) == 20 && doses.getCount() == 1,
                "A dressing should not replace stronger bandaging or be consumed");

        InjuryManager.setInjury(injury, 95);
        InjuryManager.setBandageSafe(injury, 0);
        dressing.finishUsingItem(doses, level, player);
        test.assertTrue(InjuryManager.getBandage(injury) == 5 && doses.isEmpty(),
                "A dressing should respect Sona's remaining bandaging capacity");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void simpleAnalgesicOnlyProvidesShortPainRelief(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        FakePlayer player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "AnalgesicTest"));
        ILivingEntityAccessor injury = (ILivingEntityAccessor) player;
        MobEffect analgesia = SonaMobEffects.ANALGESIC.get();
        Item analgesic = ZombieKitItems.SIMPLE_ANALGESIC.get();
        ItemStack doses = new ItemStack(analgesic, 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, doses);
        player.setHealth(12);
        InjuryManager.setInjury(injury, 65);
        InjuryManager.setBandageSafe(injury, 4);

        test.assertTrue(analgesic.use(level, player, InteractionHand.MAIN_HAND).getResult().consumesAction()
                && player.isUsingItem() && player.getUseItemRemainingTicks() == 40,
                "The analgesic should take 40 ticks to drink");
        player.stopUsingItem();
        analgesic.finishUsingItem(doses, level, player);
        MobEffectInstance effect = player.getEffect(analgesia);
        test.assertTrue(effect != null && effect.getAmplifier() == 0 && effect.getDuration() == 600
                && player.getActiveEffects().size() == 1 && doses.getCount() == 1,
                "The analgesic should grant only 30 seconds of Analgesia I");
        test.assertTrue(player.getHealth() == 12 && player.getAbsorptionAmount() == 0
                && InjuryManager.getInjury(injury) == 65 && InjuryManager.getBandage(injury) == 4,
                "The analgesic should not heal, grant absorption, or change injury and bandaging");

        player.addEffect(new MobEffectInstance(analgesia, 2400, 0));
        test.assertTrue(analgesic.use(level, player, InteractionHand.MAIN_HAND).getResult() == InteractionResult.FAIL,
                "The simple analgesic should refuse use while a longer effect is active");
        analgesic.finishUsingItem(doses, level, player);
        effect = player.getEffect(analgesia);
        test.assertTrue(effect != null && effect.getDuration() == 2400 && doses.getCount() == 1,
                "The simple analgesic should not replace longer analgesia or consume a dose");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void basicMedicinesUseOverworldRecipes(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        ItemStack dressing = craft(level, Items.BLUE_WOOL, Items.STRING);
        test.assertTrue(dressing.is(ZombieKitItems.IMPROVISED_DRESSING.get()) && dressing.getCount() == 2,
                "Any wool and string should make two improvised dressings");
        ItemStack analgesic = craft(level, Items.POPPY, Items.HONEY_BOTTLE);
        test.assertTrue(analgesic.is(ZombieKitItems.SIMPLE_ANALGESIC.get()) && analgesic.getCount() == 1,
                "A poppy and honey bottle should make one simple analgesic");
        test.succeed();
    }

    @GameTest(template = "shelter/touring_car")
    public static void medicineRecipesKeepTheirCostTiers(GameTestHelper test) {
        ServerLevel level = test.getLevel();
        ShapedRecipe painkiller = level.getRecipeManager().byKey(ZombieKitItems.PAINKILLER.getId())
                .filter(ShapedRecipe.class::isInstance).map(ShapedRecipe.class::cast)
                .orElseThrow();
        ShapedRecipe medicalKit = level.getRecipeManager().byKey(ZombieKitItems.MEDICAL_KIT.getId())
                .filter(ShapedRecipe.class::isInstance).map(ShapedRecipe.class::cast)
                .orElseThrow();
        test.assertTrue(painkiller.getResultItem(level.registryAccess()).getCount() == 1
                        && countIngredient(painkiller, ZombieKitItems.PLASTICS.get().getDefaultInstance()) == 1
                        && countIngredient(painkiller, ZombieKitItems.ACTIVATED_CARBON.get().getDefaultInstance()) == 1
                        && countIngredient(painkiller, Items.CHARCOAL.getDefaultInstance()) == 0,
                "Each painkiller dose should require a plastic cap and electrolyzer-produced activated carbon");
        ItemStack painkillerStack = ZombieKitItems.PAINKILLER.get().getDefaultInstance();
        ItemStack bandageStack = ZombieKitItems.BANDAGE.get().getDefaultInstance();
        ItemStack plasticStack = ZombieKitItems.PLASTICS.get().getDefaultInstance();
        test.assertTrue(countIngredient(medicalKit, painkillerStack) == 3
                        && countIngredient(medicalKit, bandageStack) == 4
                        && countIngredient(medicalKit, plasticStack) == 1
                        && countIngredient(medicalKit, ZombieKitItems.CLOTH.get().getDefaultInstance()) == 1,
                "A medical kit should require three painkillers, four bandages, one plastic and one cloth");
        test.succeed();
    }

    private static int countIngredient(ShapedRecipe recipe, ItemStack stack) {
        return (int) recipe.getIngredients().stream().filter(ingredient -> ingredient.test(stack)).count();
    }

    private static ItemStack craft(ServerLevel level, Item first, Item second) {
        NonNullList<ItemStack> inputs = NonNullList.withSize(4, ItemStack.EMPTY);
        inputs.set(1, new ItemStack(first));
        inputs.set(2, new ItemStack(second));
        CraftingContainer grid = new TransientCraftingContainer(null, 2, 2, inputs);
        CraftingRecipe recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow();
        return recipe.assemble(grid, level.registryAccess());
    }
}
