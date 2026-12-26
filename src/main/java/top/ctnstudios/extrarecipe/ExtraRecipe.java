package top.ctnstudios.extrarecipe;

import net.minecraft.resources.Identifier;

public final class ExtraRecipe {
    public static final String MODID = "extrarecipe";

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }
}
