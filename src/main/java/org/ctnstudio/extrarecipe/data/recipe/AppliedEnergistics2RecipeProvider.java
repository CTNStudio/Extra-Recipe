package org.ctnstudio.extrarecipe.data.recipe;

import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import com.blackmoss.lazycat.recipe.LazyCatRecipeProvider;
import net.minecraft.advancements.Advancement;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.world.item.crafting.Recipe;
import org.ctnstudio.extrarecipe.ExtraRecipe;

public final class AppliedEnergistics2RecipeProvider extends LazyCatRecipeProvider {
    public AppliedEnergistics2RecipeProvider(BootstrapContext<Recipe<?>> recipeOutput, BootstrapContext<Advancement> advancementOutput) {
        super(recipeOutput, advancementOutput, "ae2_" + ExtraRecipe.MODID);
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
}
