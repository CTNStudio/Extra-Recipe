package org.ctnstudio.extrarecipe.data.recipe;

import com.blackmoss.lazycat.recipe.LazyCatRecipeProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.Tags;
import org.ctnstudio.extrarecipe.ExtraRecipe;
import org.jspecify.annotations.NonNull;

import java.util.concurrent.CompletableFuture;

public final class MinecraftRecipeProvider extends LazyCatRecipeProvider {
    public MinecraftRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
        super(registries, output, "minecraft_" + ExtraRecipe.MODID);
    }

    @Override
    protected void addRecipes() {
        blasting();
        campfireCooking();
        smelting();
        smithing();
        stonecutting();
        shaped();
        shapeless();
    }

    private void blasting() {
        blasting(Items.BELL, Items.GOLD_INGOT)
                .count(7)
                .exp(9)
                .time(900)
                .save();
        blasting(Items.CAULDRON, Items.IRON_INGOT)
                .count(5)
                .idForm(Items.CAULDRON)
                .exp(9)
                .time(900)
                .save();

        blasting(Items.ANVIL, Items.CHIPPED_ANVIL)
                .save();
        blasting(Items.CHIPPED_ANVIL, Items.DAMAGED_ANVIL)
                .save();
        blasting(Items.DAMAGED_ANVIL, Items.IRON_INGOT)
                .count(12)
                .idForm(Items.DAMAGED_ANVIL)
                .save();
    }

    private void campfireCooking() {
        campfireCooking(Items.SHULKER_SHELL, Items.POPPED_CHORUS_FRUIT).save();
        campfireCooking(Items.WATER_BUCKET, Items.BUCKET).save();
        campfireCooking(Items.POWDER_SNOW_BUCKET, Items.WATER_BUCKET).save();
    }

    private void smelting() {
        smelting(Items.DIAMOND, Items.JUKEBOX).save();
        smelting(Items.REDSTONE, Items.NOTE_BLOCK).save();

        smelting(Items.POPPED_CHORUS_FRUIT, Items.SHULKER_SHELL).save();
        smelting(Items.BUCKET, Items.WATER_BUCKET).save();
        smelting(Items.WATER_BUCKET, Items.POWDER_SNOW_BUCKET).save();

        smelting(Items.CHIPPED_ANVIL, Items.ANVIL)
                .category(RecipeCategory.BUILDING_BLOCKS)
                .save();
        smelting(Items.DAMAGED_ANVIL, Items.CHIPPED_ANVIL)
                .category(RecipeCategory.BUILDING_BLOCKS)
                .save();
        smelting(Items.IRON_INGOT, Items.DAMAGED_ANVIL)
                .category(RecipeCategory.BUILDING_BLOCKS)
                .count(12)
                .save();
    }

    private void smithing() {
        smithing(Items.PETRIFIED_OAK_SLAB)
                .base(Items.OAK_SLAB)
                .addition(Tags.Items.STONES)
                .save();
    }

    private void stonecutting() {
        stonecutting(Items.CHIPPED_ANVIL, Items.ANVIL).save();
        stonecutting(Items.DAMAGED_ANVIL, Items.ANVIL)
                .input(Items.CHIPPED_ANVIL)
                .save();

        stonecutting(Items.PACKED_ICE, Items.BLUE_ICE)
                .count(9)
                .save();
        stonecutting(Items.ICE, Items.PACKED_ICE)
                .count(9)
                .save();
    }

    private void shaped() {
        // BUILDING_BLOCKS
        shaped(Items.ANVIL)
                .pattern("III")
                .pattern("IAI")
                .pattern("III")
                .define('I', Items.IRON_INGOT)
                .define('A', Items.CHIPPED_ANVIL)
                .category(RecipeCategory.BUILDING_BLOCKS)
                .idForm(Items.CHIPPED_ANVIL)
                .save();
        shaped(Items.CHIPPED_ANVIL)
                .pattern("III")
                .pattern("IAI")
                .pattern("III")
                .define('I', Items.IRON_INGOT)
                .define('A', Items.DAMAGED_ANVIL)
                .category(RecipeCategory.BUILDING_BLOCKS)
                .idForm(Items.DAMAGED_ANVIL)
                .save();
        shaped(Items.BROWN_MUSHROOM_BLOCK)
                .pattern("BB")
                .pattern("BB")
                .define('B', Items.BROWN_MUSHROOM)
                .category(RecipeCategory.BUILDING_BLOCKS)
                .save();
        shaped(Items.RED_MUSHROOM_BLOCK)
                .pattern("RR")
                .pattern("RR")
                .define('R', Items.RED_MUSHROOM)
                .category(RecipeCategory.BUILDING_BLOCKS)
                .save();
        shaped(Items.BELL)
                .pattern("SRS")
                .pattern("SGS")
                .define('S', Items.STONE_SLAB)
                .define('R', Tags.Items.RODS_WOODEN)
                .define('G', Items.GOLD_BLOCK)
                .category(RecipeCategory.BUILDING_BLOCKS)
                .save();

        tree(Items.ACACIA_LEAVES, Items.ACACIA_SAPLING)
                .category(RecipeCategory.BUILDING_BLOCKS)
                .save();
        tree(Items.BIRCH_LEAVES, Items.BIRCH_SAPLING)
                .category(RecipeCategory.BUILDING_BLOCKS)
                .save();
        tree(Items.CHERRY_LEAVES, Items.CHERRY_SAPLING)
                .category(RecipeCategory.BUILDING_BLOCKS)
                .save();
        tree(Items.DARK_OAK_LEAVES, Items.DARK_OAK_SAPLING)
                .category(RecipeCategory.BUILDING_BLOCKS)
                .save();
        tree(Items.JUNGLE_LEAVES, Items.JUNGLE_SAPLING)
                .category(RecipeCategory.BUILDING_BLOCKS)
                .save();
        tree(Items.MANGROVE_LEAVES, Items.MANGROVE_PROPAGULE)
                .category(RecipeCategory.BUILDING_BLOCKS)
                .save();
        tree(Items.OAK_LEAVES, Items.OAK_SAPLING)
                .category(RecipeCategory.BUILDING_BLOCKS)
                .save();
        tree(Items.PALE_OAK_LEAVES, Items.PALE_OAK_SAPLING)
                .category(RecipeCategory.BUILDING_BLOCKS)
                .save();
        tree(Items.SPRUCE_LEAVES, Items.SPRUCE_SAPLING)
                .category(RecipeCategory.BUILDING_BLOCKS)
                .save();

        oneForm(Items.FERN, Items.LARGE_FERN)
                .count(2)
                .category(RecipeCategory.BUILDING_BLOCKS)
                .save();
        oneForm(Items.IRON_INGOT, Items.FLINT_AND_STEEL)
                .category(RecipeCategory.BUILDING_BLOCKS)
                .save();

        shaped(Items.LARGE_FERN)
                .pattern("F")
                .pattern("F")
                .define('F', Items.FERN)
                .category(RecipeCategory.BUILDING_BLOCKS)
                .save();
        shaped(Items.TALL_GRASS)
                .pattern("G")
                .pattern("G")
                .define('G', Items.SHORT_GRASS)
                .category(RecipeCategory.BUILDING_BLOCKS)
                .save();
        shaped(Items.SNOW)
                .pattern("SS")
                .define('S', Items.SNOWBALL)
                .category(RecipeCategory.BUILDING_BLOCKS)
                .save();
        shaped(Items.TRAPPED_CHEST)
                .pattern("PPP")
                .pattern("PTP")
                .pattern("PPP")
                .define('P', ItemTags.PLANKS)
                .define('T', Items.TRIPWIRE_HOOK)
                .category(RecipeCategory.BUILDING_BLOCKS)
                .save();
        shaped(Items.CHEST)
                .pattern("LLL")
                .pattern("L L")
                .pattern("LLL")
                .define('L', ItemTags.LOGS)
                .count(2)
                .category(RecipeCategory.BUILDING_BLOCKS)
                .save();
        shaped(Items.SPONGE)
                .pattern("YPY")
                .pattern("FCF")
                .pattern("YPY")
                .define('Y', Tags.Items.DYES_YELLOW)
                .define('P', Items.PRISMARINE_SHARD)
                .define('F', Items.PUFFERFISH)
                .define('C', Items.PRISMARINE_CRYSTALS)
                .category(RecipeCategory.BUILDING_BLOCKS)
                .save();
        shaped(Items.COBWEB)
                .pattern("S S")
                .pattern(" S ")
                .pattern("S S")
                .define('S', Tags.Items.STRINGS)
                .category(RecipeCategory.BUILDING_BLOCKS)
                .save();

        // COMBAT
        compression9(Items.CHAINMAIL_HELMET, Items.IRON_CHAIN)
                .category(RecipeCategory.COMBAT)
                .save();
        compression9(Items.CHAINMAIL_CHESTPLATE, Items.IRON_CHESTPLATE)
                .category(RecipeCategory.COMBAT)
                .save();
        compression9(Items.CHAINMAIL_LEGGINGS, Items.IRON_LEGGINGS)
                .category(RecipeCategory.COMBAT)
                .save();
        compression9(Items.CHAINMAIL_BOOTS, Items.IRON_BOOTS)
                .category(RecipeCategory.COMBAT)
                .save();

        armor(Items.IRON_NUGGET,
                Items.CHAINMAIL_HELMET,
                Items.CHAINMAIL_CHESTPLATE,
                Items.CHAINMAIL_LEGGINGS,
                Items.CHAINMAIL_BOOTS)
                .save();

        shaped(Items.ELYTRA)
                .pattern("ESE")
                .pattern("PeP")
                .pattern("P P")
                .define('E', Items.ENDER_EYE)
                .define('S', Items.SHULKER_SHELL)
                .define('P', Items.PHANTOM_MEMBRANE)
                .define('e', Items.ELYTRA)
                .category(RecipeCategory.COMBAT)
                .count(2)
                .save();

        shaped(Items.TOTEM_OF_UNDYING)
                .pattern("121")
                .pattern("313")
                .pattern(" 1 ")
                .define('1', Items.GOLD_INGOT)
                .define('2', Items.NETHER_STAR)
                .define('3', Items.EMERALD)
                .category(RecipeCategory.COMBAT)
                .save();

        shaped(Items.IRON_HORSE_ARMOR)
                .pattern("I I")
                .pattern("ILI")
                .pattern("I I")
                .define('I', Tags.Items.GEMS_DIAMOND)
                .define('L', Tags.Items.LEATHERS)
                .save();

        shaped(Items.GOLDEN_HORSE_ARMOR)
                .pattern("I I")
                .pattern("ILI")
                .pattern("I I")
                .define('I', Tags.Items.INGOTS_GOLD)
                .define('L', Tags.Items.LEATHERS)
                .save();
        shaped(Items.DIAMOND_HORSE_ARMOR)
                .pattern("I I")
                .pattern("ILI")
                .pattern("I I")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('L', Tags.Items.LEATHERS)
                .save();

        // FOOD
        shaped(Items.ENCHANTED_GOLDEN_APPLE)
                .pattern("GGG")
                .pattern("GAG")
                .pattern("GGG")
                .define('G', Items.GOLD_INGOT)
                .define('A', Items.APPLE)
                .category(RecipeCategory.FOOD)
                .save();

        // REDSTONE
        shaped(Items.PISTON)
                .pattern("PPP")
                .pattern("SRS")
                .pattern("SIS")
                .define('P', ItemTags.PLANKS)
                .define('S', ItemTags.STONE_CRAFTING_MATERIALS)
                .define('R', Items.REDSTONE)
                .define('I', Items.IRON_INGOT)
                .category(RecipeCategory.REDSTONE)
                .save();
        shaped(Items.LEVER)
                .pattern("S")
                .pattern("R")
                .define('S', ItemTags.STONE_CRAFTING_MATERIALS)
                .define('R', Tags.Items.RODS_WOODEN)
                .category(RecipeCategory.REDSTONE)
                .save();
        shaped(Items.REDSTONE_TORCH)
                .pattern("S")
                .pattern("R")
                .define('S', Tags.Items.RODS_WOODEN)
                .define('R', Items.REDSTONE)
                .category(RecipeCategory.REDSTONE)
                .save();

        shaped(Items.DISPENSER)
                .pattern(" RS")
                .pattern("RDS")
                .pattern(" RS")
                .define('R', Tags.Items.RODS_WOODEN)
                .define('S', Tags.Items.STRINGS)
                .define('D', Items.DROPPER)
                .category(RecipeCategory.REDSTONE)
                .idForm("bulk")
                .save();
        shaped(Items.DISPENSER)
                .pattern("SR ")
                .pattern("SDR")
                .pattern("SR ")
                .define('R', Tags.Items.RODS_WOODEN)
                .define('S', Tags.Items.STRINGS)
                .define('D', Items.DROPPER)
                .category(RecipeCategory.REDSTONE)
                .save();

        shaped(Items.REPEATER)
                .pattern("R R")
                .pattern("rRr")
                .pattern("SSS")
                .define('R', Tags.Items.DUSTS_REDSTONE)
                .define('r', Tags.Items.RODS_WOODEN)
                .define('S', ItemTags.STONE_CRAFTING_MATERIALS)
                .category(RecipeCategory.REDSTONE)
                .save();
        shaped(Items.HOPPER)
                .pattern("ILI")
                .pattern("ILI")
                .pattern(" L ")
                .define('I', Items.IRON_INGOT)
                .define('L', ItemTags.LOGS)
                .category(RecipeCategory.REDSTONE)
                .save();

        // TRANSPORTATION
        minecart(Items.FURNACE_MINECART, Items.FURNACE);
        minecart(Items.CHEST_MINECART, Items.CHEST);
        minecart(Items.HOPPER_MINECART, Items.HOPPER);
        minecart(Items.TNT_MINECART, Items.TNT);

        // TOOL
        shaped(Items.FISHING_ROD)
                .pattern("S  ")
                .pattern("RS ")
                .pattern("R S")
                .define('S', Tags.Items.STRINGS)
                .define('R', Tags.Items.RODS_WOODEN)
                .category(RecipeCategory.TOOLS)
                .save();
        shaped(Items.BOW)
                .pattern("RS ")
                .pattern("R S")
                .pattern("RS ")
                .define('S', Tags.Items.STRINGS)
                .define('R', Tags.Items.RODS_WOODEN)
                .category(RecipeCategory.TOOLS)
                .save();

        // MISC
        shaped(Items.SHULKER_BOX)
                .pattern("SCS")
                .define('S', Items.SHULKER_SHELL)
                .define('C', Tags.Items.CHESTS)
                .save();

        shaped(Items.PHANTOM_MEMBRANE)
                .pattern(" L ")
                .pattern("LPL")
                .pattern(" L ")
                .define('L', Tags.Items.LEATHERS)
                .define('P', Items.PHANTOM_MEMBRANE)
                .count(5)
                .save();

        shaped(Items.PRISMARINE_CRYSTALS)
                .pattern(" Q ")
                .pattern("QGQ")
                .pattern(" Q ")
                .define('Q', Items.QUARTZ)
                .define('G', Items.GLOWSTONE_DUST)
                .count(4)
                .save();

        shaped(Items.RABBIT_FOOT)
                .pattern("R R")
                .pattern(" R ")
                .define('R', Items.RABBIT_HIDE)
                .save();

        shaped(Items.SADDLE)
                .pattern(" L ")
                .pattern("LIL")
                .define('L', Tags.Items.LEATHERS)
                .define('I', Items.TRIPWIRE_HOOK)
                .save();
    }

    private void shapeless() {
        // COMBAT
        shapeless(Items.SPECTRAL_ARROW)
                .requires(Items.ARROW, 4)
                .requires(Items.GLOWSTONE)
                .category(RecipeCategory.COMBAT)
                .count(8)
                .save();

        // TOOLS
        shapeless(Items.MELON_SLICE)
                .requires(Items.MELON)
                .category(RecipeCategory.FOOD)
                .count(9)
                .save();
        shapeless(Items.POISONOUS_POTATO)
                .requires(Items.POTATO)
                .requires(Items.BONE_MEAL)
                .category(RecipeCategory.FOOD)
                .save();

        // REDSTONE
        shapeless(Items.DISPENSER)
                .requires(Items.DROPPER)
                .requires(Items.BOW)
                .category(RecipeCategory.REDSTONE)
                .idForm("back_bulk")
                .save();

        // MISC
        shapeless(Items.SLIME_BALL)
                .requires(Items.MILK_BUCKET)
                .requires(Tags.Items.DYES_LIME, 2)
                .count(3)
                .save();
        shapeless(Items.SNOWBALL)
                .requires(Items.SNOW_BLOCK)
                .count(4)
                .save();

        shapeless(Items.HONEY_BOTTLE)
                .requires(Items.HONEYCOMB)
                .requires(Items.GLASS_BOTTLE)
                .requires(Items.GLASS_BOTTLE)
                .count(2)
                .save();
        shapeless(Items.HONEYCOMB)
                .requires(Items.HONEY_BLOCK)
                .count(4)
                .save();


        shapeless(Items.CHARCOAL)
                .requires(Items.COAL)
                .requires(Items.COAL)
                .requires(Items.CHARCOAL)
                .count(3)
                .save();
        shapeless(Items.COAL)
                .requires(Items.CHARCOAL)
                .requires(Items.CHARCOAL)
                .requires(Items.COAL)
                .count(3)
                .save();

        shapeless(Items.CLAY_BALL)
                .requires(Items.CLAY)
                .count(4)
                .save();
        shapeless(Items.FLINT)
                .requires(Items.FLINT_AND_STEEL)
                .save();
        shapeless(Items.FLINT)
                .requires(Items.GRAVEL, 3)
                .idForm("gravel")
                .save();
        shapeless(Items.GRAVEL)
                .requires(Items.FLINT)
                .requires(Items.SAND)
                .save();

        shapeless(Items.GLOWSTONE_DUST)
                .requires(Items.GLOWSTONE)
                .count(4)
                .save();
        shapeless(Items.GRAY_DYE)
                .requires(Items.GUNPOWDER)
                .save();

        shapeless(Items.SHORT_GRASS)
                .requires(Items.TALL_GRASS)
                .count(2)
                .save();
        shapeless(Items.MAGMA_CREAM)
                .requires(Items.MAGMA_BLOCK)
                .count(4)
                .save();

        shapeless(Items.NETHER_WART)
                .requires(Items.NETHER_WART_BLOCK)
                .count(9)
                .save();


        shapeless(Items.PRISMARINE_SHARD)
                .requires(Items.QUARTZ)
                .requires(Items.PRISMARINE_SHARD)
                .requires(Items.LAPIS_LAZULI)
                .count(3)
                .save();

        shapeless(Items.RABBIT_HIDE)
                .requires(Tags.Items.LEATHERS)
                .count(4)
                .save();

        shapeless(Items.RED_DYE)
                .requires(Items.NETHER_WART)
                .idForm(Items.NETHER_WART)
                .save();
        shapeless(Items.RED_DYE)
                .requires(Items.SPIDER_EYE)
                .idForm(Items.SPIDER_EYE)
                .save();
        shapeless(Items.RED_DYE)
                .requires(Items.SWEET_BERRIES)
                .idForm(Items.SWEET_BERRIES)
                .save();
    }

    public static final class Runner extends RecipeProvider.Runner {
        public Runner(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
            super(output, registries);
        }

        @Override
        protected @NonNull RecipeProvider createRecipeProvider(HolderLookup.@NonNull Provider registries, @NonNull RecipeOutput output) {
            return new MinecraftRecipeProvider(registries, output);
        }

        @Override
        public @NonNull String getName() {
            return "Extra Recipe Minecraft Recipes by Lazy Cat";
        }
    }
}
