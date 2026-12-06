package com.scarasol.zombiekit.init;

import com.scarasol.zombiekit.ZombieKitMod;
import com.scarasol.zombiekit.recipe.ElectrolysisRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ZombieKitRecipes {
    public static final DeferredRegister<RecipeType<?>> TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, ZombieKitMod.MODID);
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, ZombieKitMod.MODID);

    public static final RegistryObject<RecipeType<ElectrolysisRecipe>> ELECTROLYSIS =
            TYPES.register("electrolysis", () -> RecipeType.simple(new ResourceLocation(ZombieKitMod.MODID, "electrolysis")));
    public static final RegistryObject<RecipeSerializer<ElectrolysisRecipe>> ELECTROLYSIS_SERIALIZER =
            SERIALIZERS.register("electrolysis", ElectrolysisRecipe.Serializer::new);
}
