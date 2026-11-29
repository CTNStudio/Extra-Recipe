package org.ctnstudio.extrarecipe.data.recipe;

import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import com.blackmoss.lazycat.recipe.LazyCatRecipeProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import org.ctnstudio.extrarecipe.ExtraRecipe;
import org.jspecify.annotations.NonNull;

import java.util.concurrent.CompletableFuture;

public final class AppliedEnergistics2RecipeProvider extends LazyCatRecipeProvider {
    public AppliedEnergistics2RecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
        super(registries, output, "ae2_" + ExtraRecipe.MODID);
    }

    @Override
    protected void addRecipes() {
        shaped(AEBlocks.FLAWLESS_BUDDING_QUARTZ)
                .pattern("CBC",
                        "BFB",
                        "CBC")
                .define('B', AEBlocks.SMALL_QUARTZ_BUD)
                .define('F', AEBlocks.FLAWED_BUDDING_QUARTZ)
                .define('C', AEItems.CERTUS_QUARTZ_CRYSTAL_CHARGED)
                .category(RecipeCategory.BUILDING_BLOCKS)
                .save();
        stonecutting(AEBlocks.LARGE_QUARTZ_BUD, AEItems.CERTUS_QUARTZ_CRYSTAL)
                .save();
        stonecutting(AEBlocks.MEDIUM_QUARTZ_BUD, AEBlocks.LARGE_QUARTZ_BUD)
                .save();
        stonecutting(AEBlocks.SMALL_QUARTZ_BUD, AEBlocks.MEDIUM_QUARTZ_BUD)
                .inputs(AEBlocks.LARGE_QUARTZ_BUD, AEItems.CERTUS_QUARTZ_CRYSTAL)
                .save();
        stonecutting(AEItems.CERTUS_QUARTZ_CRYSTAL_CHARGED, AEBlocks.QUARTZ_CLUSTER)
                .count(3)
                .save();
    }

    public static final class Runner extends RecipeProvider.Runner {
        public Runner(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
            super(output, registries);
        }

        @Override
        protected @NonNull RecipeProvider createRecipeProvider(HolderLookup.@NonNull Provider registries, @NonNull RecipeOutput output) {
            return new AppliedEnergistics2RecipeProvider(registries, output);
        }

        @Override
        public @NonNull String getName() {
            return "Extra Recipe Applied Energistics 2 Recipes by Lazy Cat";
        }
    }
}
