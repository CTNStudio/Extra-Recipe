package org.ctnstudio.extrarecipe;

import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import org.ctnstudio.extrarecipe.data.recipe.AppliedEnergistics2RecipeProvider;
import org.ctnstudio.extrarecipe.data.recipe.MinecraftRecipeProvider;

@EventBusSubscriber(modid = ExtraRecipe.MODID)
@Mod(ExtraRecipe.MODID)
public class ExtraRecipe {
    public static final String MODID = "extrarecipe";

    public static Identifier identifier(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }

    @SubscribeEvent
    public static void onGatherData(GatherDataEvent.Client event) {
//        event.createProvider(EnUsProvider::new);
//        event.createProvider(ZhCnProvider::new);

        event.createProvider(MinecraftRecipeProvider.Runner::new);
        if (ModList.get().isLoaded("ae2")) {
            event.createProvider(AppliedEnergistics2RecipeProvider.Runner::new);
        }

//        event.createProvider(ModItemTagsProvider::new);
//        event.createProvider(ModBlockTagsProvider::new);

//        event.createProvider(ModModelProvider::new);
    }
}
