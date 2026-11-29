package org.ctnstudio.extrarecipe;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.Identifier;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@EventBusSubscriber(modid = ExtraRecipe.MODID)
@Mod(ExtraRecipe.MODID)
public class ExtraRecipe {
    public static final String MODID = "extrarecipe";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static Identifier identifier(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }

//    @SubscribeEvent
//    public static void onGatherData(GatherDataEvent.Client event) {
//        event.createProvider(EnUsProvider::new);
//        event.createProvider(ZhCnProvider::new);
//
//        event.createProvider(ModRecipeProvider.Runner::new);
//
//        event.createProvider(ModItemTagsProvider::new);
//        event.createProvider(ModBlockTagsProvider::new);
//
//        event.createProvider(ModModelProvider::new);
//    }
}
