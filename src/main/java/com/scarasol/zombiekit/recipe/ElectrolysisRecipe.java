package com.scarasol.zombiekit.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.scarasol.zombiekit.init.ZombieKitRecipes;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

public record ElectrolysisRecipe(ResourceLocation id, Ingredient ingredient, int inputCount,
                                 List<ItemStack> results, int ticks) implements Recipe<Container> {
    public static final int MAX_RESULTS = 3;

    public ElectrolysisRecipe {
        results = List.copyOf(results);
    }

    @Override
    public boolean matches(Container input, Level level) {
        return matchesInput(input.getItem(0));
    }

    public boolean matchesInput(ItemStack stack) {
        return ingredient.test(stack) && stack.getCount() >= inputCount;
    }

    @Override
    public ItemStack assemble(Container input, RegistryAccess registries) {
        return getResultItem(registries).copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= 1 && height >= 1;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        return results.get(0);
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ZombieKitRecipes.ELECTROLYSIS_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ZombieKitRecipes.ELECTROLYSIS.get();
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    public static class Serializer implements RecipeSerializer<ElectrolysisRecipe> {
        @Override
        public ElectrolysisRecipe fromJson(ResourceLocation id, JsonObject json) {
            Ingredient ingredient = Ingredient.fromJson(GsonHelper.getNonNull(json, "ingredient"));
            int count = GsonHelper.getAsInt(json, "input_count", 1);
            int ticks = GsonHelper.getAsInt(json, "processing_time");
            JsonArray outputs = GsonHelper.getAsJsonArray(json, "results");
            if (count < 1 || count > 64 || ticks < 1 || ticks > 32767)
                throw new JsonSyntaxException("Invalid electrolysis batch size or processing time for " + id);
            if (outputs.isEmpty() || outputs.size() > MAX_RESULTS)
                throw new JsonSyntaxException("Expected 1 to " + MAX_RESULTS + " electrolysis results for " + id);
            List<ItemStack> results = new ArrayList<>(outputs.size());
            for (JsonElement output : outputs) {
                ItemStack stack = ShapedRecipe.itemStackFromJson(GsonHelper.convertToJsonObject(output, "result"));
                if (!isValidResult(stack))
                    throw new JsonSyntaxException("Invalid electrolysis result for " + id);
                results.add(stack);
            }
            return new ElectrolysisRecipe(id, ingredient, count, results, ticks);
        }

        @Override
        public ElectrolysisRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            Ingredient ingredient = Ingredient.fromNetwork(buffer);
            int count = buffer.readVarInt();
            int size = buffer.readVarInt();
            if (size < 1 || size > MAX_RESULTS)
                throw new IllegalArgumentException("Invalid electrolysis result count for " + id);
            List<ItemStack> results = new ArrayList<>(size);
            for (int index = 0; index < size; index++) {
                ItemStack stack = buffer.readItem();
                if (!isValidResult(stack))
                    throw new IllegalArgumentException("Invalid electrolysis result for " + id);
                results.add(stack);
            }
            return new ElectrolysisRecipe(id, ingredient, count, results, buffer.readVarInt());
        }

        @Override
        public void toNetwork(FriendlyByteBuf buffer, ElectrolysisRecipe recipe) {
            recipe.ingredient.toNetwork(buffer);
            buffer.writeVarInt(recipe.inputCount);
            buffer.writeVarInt(recipe.results.size());
            for (ItemStack stack : recipe.results)
                buffer.writeItem(stack);
            buffer.writeVarInt(recipe.ticks);
        }

        private static boolean isValidResult(ItemStack stack) {
            return !stack.isEmpty() && stack.getCount() <= Math.min(Item.MAX_STACK_SIZE, stack.getMaxStackSize());
        }
    }
}
