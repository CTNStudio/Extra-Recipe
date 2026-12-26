package org.ctnstudio.extrarecipe;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;
import org.ctnstudio.extrarecipe.data.recipe.AppliedEnergistics2RecipeProvider;
import org.ctnstudio.extrarecipe.data.recipe.MinecraftRecipeProvider;

@EventBusSubscriber(modid = ExtraRecipe.MODID)
@Mod(ExtraRecipe.MODID)
public class ExtraRecipe {
    public static final String MODID = "extrarecipe";

    @SubscribeEvent
    public static void gatherRegistryEntries(GatherDataRegistryEntriesEvent event) {
        event.gatherFor("minecraft_" + ExtraRecipe.MODID).recipe(MinecraftRecipeProvider::new);
        event.gatherFor("ae2_" + ExtraRecipe.MODID).recipe(AppliedEnergistics2RecipeProvider::new);
    }
}
