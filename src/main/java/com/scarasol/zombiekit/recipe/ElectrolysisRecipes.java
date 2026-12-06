package com.scarasol.zombiekit.recipe;

import com.scarasol.zombiekit.ZombieKitMod;
import com.scarasol.zombiekit.init.ZombieKitRecipes;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = ZombieKitMod.MODID)
public final class ElectrolysisRecipes {
    private static final int BLASTING_TICKS = 100;
    private static final int BLASTING_YIELD_MULTIPLIER = 3;
    private static final Map<RecipeManager, List<ElectrolysisRecipe>> SERVER_RECIPES = new WeakHashMap<>();

    private ElectrolysisRecipes() {
    }

    public static List<ElectrolysisRecipe> getRecipes(Level level) {
        RecipeManager manager = level.getRecipeManager();
        if (level.isClientSide)
            return collect(manager, level.registryAccess());
        synchronized (SERVER_RECIPES) {
            return SERVER_RECIPES.computeIfAbsent(manager, key -> collect(key, level.registryAccess()));
        }
    }

    @SubscribeEvent
    public static void onTagsUpdated(TagsUpdatedEvent event) {
        if (event.getUpdateCause() == TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD) {
            synchronized (SERVER_RECIPES) {
                SERVER_RECIPES.clear();
            }
        }
    }

    public static List<ElectrolysisRecipe> collect(RecipeManager manager, RegistryAccess registries) {
        List<ElectrolysisRecipe> explicit = manager.getAllRecipesFor(ZombieKitRecipes.ELECTROLYSIS.get()).stream()
                .sorted(Comparator.comparing(ElectrolysisRecipe::id)).toList();
        List<ElectrolysisRecipe> recipes = new ArrayList<>(explicit);
        Set<Item> derivedInputs = new HashSet<>();

        // A stable order gives the same choice on the server and in JEI when blasting recipes overlap.
        List<BlastingRecipe> blasting = manager.getAllRecipesFor(RecipeType.BLASTING).stream()
                .sorted(Comparator.comparing(BlastingRecipe::getId)).toList();
        for (BlastingRecipe recipe : blasting) {
            ItemStack result = recipe.getResultItem(registries);
            if (!result.is(Tags.Items.INGOTS) || result.is(Tags.Items.INGOTS_BRICK)
                    || result.is(Tags.Items.INGOTS_NETHER_BRICK)
                    || result.getCount() > Math.min(Item.MAX_STACK_SIZE, result.getMaxStackSize()) / BLASTING_YIELD_MULTIPLIER
                    || recipe.getIngredients().size() != 1)
                continue;
            Ingredient ingredient = recipe.getIngredients().get(0);
            if (!ingredient.isSimple())
                continue;
            ResourceLocation source = recipe.getId();
            ResourceLocation id = new ResourceLocation(ZombieKitMod.MODID,
                    "electrolysis/blasting/" + source.getNamespace() + "/" + source.getPath());
            if (manager.byKey(id).isPresent())
                continue;
            Ingredient filtered = Ingredient.of(Arrays.stream(ingredient.getItems())
                    .filter(stack -> stack.is(Tags.Items.RAW_MATERIALS) || stack.is(Tags.Items.ORES))
                    .filter(stack -> explicit.stream().noneMatch(entry -> entry.ingredient().test(stack)))
                    .filter(stack -> derivedInputs.add(stack.getItem()))
                    .map(stack -> stack.copyWithCount(1)));
            if (!filtered.isEmpty())
                recipes.add(new ElectrolysisRecipe(id, filtered, 1,
                        List.of(result.copyWithCount(result.getCount() * BLASTING_YIELD_MULTIPLIER)), BLASTING_TICKS));
        }
        return List.copyOf(recipes);
    }
}
