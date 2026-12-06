package dev.turtywurty.industria.datagen;

import dev.turtywurty.gasapi.api.GasVariant;
import dev.turtywurty.industria.Industria;
import dev.turtywurty.industria.blockentity.ChemicalReactorBlockEntity.OperatingRange;
import dev.turtywurty.industria.blockentity.ChemicalReactorBlockEntity.ReactorConditions;
import dev.turtywurty.industria.blockentity.util.fluid.FluidStack;
import dev.turtywurty.industria.blockentity.util.gas.GasStack;
import dev.turtywurty.industria.blockentity.util.slurry.SlurryStack;
import dev.turtywurty.industria.datagen.builder.*;
import dev.turtywurty.industria.init.*;
import dev.turtywurty.industria.init.list.TagList;
import dev.turtywurty.industria.metal.MetalDefinition;
import dev.turtywurty.industria.metal.MetalForm;
import dev.turtywurty.industria.metal.MetalRegistry;
import dev.turtywurty.industria.molding.MoldPattern;
import dev.turtywurty.industria.molding.MoldPatterns;
import dev.turtywurty.industria.recipe.AgitatorRecipe;
import dev.turtywurty.industria.recipe.CastingRecipe;
import dev.turtywurty.industria.recipe.ClayMoldSmeltingRecipe;
import dev.turtywurty.industria.util.AgitatorPortType;
import dev.turtywurty.industria.util.FluidAmounts;
import dev.turtywurty.industria.util.IndustriaIngredient;
import dev.turtywurty.industria.util.OutputItemStack;
import dev.turtywurty.slurryapi.api.SlurryVariant;
import dev.turtywurty.turtymultiloader.datagen.convention.ConventionTags;
import dev.turtywurty.turtymultiloader.transfer.resource.ResourceTypes;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;

public final class IndustriaRecipes {
    private IndustriaRecipes() {
    }

    public static void generate(BootstrapContext<Recipe<?>> wrapperLookup, BootstrapContext<Advancement> exporter) {
        new RecipeProvider(wrapperLookup, exporter) {
            @Override
            public void buildRecipes() {
                output.accept(ResourceKey.create(Registries.RECIPE, Industria.id("clay_mold_to_ceramic_mold")),
                    new ClayMoldSmeltingRecipe(new Recipe.CommonInfo(true),
                        new AbstractCookingRecipe.CookingBookInfo(CookingBookCategory.MISC, "industria:ceramic_molds"),
                        Ingredient.of(ModItems.CLAY_MOLD.get()),
                        new ItemStackTemplate(ModItems.CERAMIC_MOLD.get()),
                        0.1f, 200),
                    null);

                HolderGetter<Item> itemLookup = wrapperLookup.lookup(Registries.ITEM);

                shaped(RecipeCategory.MISC, ModBlocks.ALLOY_FURNACE.get())
                    .pattern("AAA")
                    .pattern("ABA")
                    .pattern("AAA")
                    .define('A', ConventionalItemTags.STORAGE_BLOCKS_COPPER)
                    .define('B', ConventionalItemTags.STORAGE_BLOCKS_IRON)
                    .unlockedBy(hasTag(ConventionalItemTags.STORAGE_BLOCKS_COPPER),
                        has(ConventionalItemTags.STORAGE_BLOCKS_COPPER))
                    .unlockedBy(hasTag(ConventionalItemTags.STORAGE_BLOCKS_IRON),
                        has(ConventionalItemTags.STORAGE_BLOCKS_IRON))
                    .save(output);

                shaped(RecipeCategory.MISC, ModBlocks.THERMAL_GENERATOR.get())
                    .pattern("ABA")
                    .pattern("CDC")
                    .pattern("AEA")
                    .define('A', ConventionalItemTags.STORAGE_BLOCKS_IRON)
                    .define('B', ConventionalItemTags.FURNACES)
                    .define('C', ConventionalItemTags.STORAGE_BLOCKS_REDSTONE)
                    .define('D', ConventionalItemTags.STORAGE_BLOCKS_COAL)
                    .define('E', Blocks.IRON_BARS)
                    .unlockedBy(hasTag(ConventionalItemTags.STORAGE_BLOCKS_IRON),
                        has(ConventionalItemTags.STORAGE_BLOCKS_IRON))
                    .unlockedBy(hasTag(ConventionalItemTags.FURNACES),
                        has(ConventionalItemTags.FURNACES))
                    .unlockedBy(hasTag(ConventionalItemTags.STORAGE_BLOCKS_REDSTONE),
                        has(ConventionalItemTags.STORAGE_BLOCKS_REDSTONE))
                    .unlockedBy(hasTag(ConventionalItemTags.STORAGE_BLOCKS_COAL),
                        has(ConventionalItemTags.STORAGE_BLOCKS_COAL))
                    .unlockedBy(getHasName(Blocks.IRON_BARS), has(Blocks.IRON_BARS))
                    .save(output);

                offerAlloySmelting(output, RecipeCategory.MISC,
                    new IndustriaIngredient(itemLookup.getOrThrow(ConventionalItemTags.IRON_INGOTS), 1),
                    new IndustriaIngredient(itemLookup.getOrThrow(ItemTags.COALS), 4),
                    new ItemStackTemplate(ModItems.STEEL_INGOT.get()),
                    400);

                offerCrusher(output, RecipeCategory.MISC,
                    new IndustriaIngredient(itemLookup.getOrThrow(TagList.Items.CRUSHABLE_STONE), 1),
                    new OutputItemStack(Items.GRAVEL, 1, 1),
                    new OutputItemStack(Items.GRAVEL, 1, 0.25F),
                    100,
                    "stone");

                offerCrusher(output, RecipeCategory.MISC,
                    new IndustriaIngredient(1, Items.GRAVEL),
                    new OutputItemStack(Items.SAND, 1, 1),
                    new OutputItemStack(Items.FLINT, 1, 0.1F),
                    100,
                    "gravel");

                offerCrusher(output, RecipeCategory.MISC,
                    new IndustriaIngredient(1, Items.SAND),
                    new OutputItemStack(Items.GUNPOWDER, 1, 0.35F),
                    OutputItemStack.EMPTY,
                    100,
                    "sand");

                offerOreCrushing(output, List.of(Items.COAL_ORE, Items.DEEPSLATE_COAL_ORE), Items.COAL);

                offerOreCrushing(output,
                    List.of(Items.IRON_ORE, Items.DEEPSLATE_IRON_ORE, Items.RAW_IRON),
                    ModItems.CRUSHED_IRON.get());

                offerOreCrushing(output,
                    List.of(Items.COPPER_ORE, Items.DEEPSLATE_COPPER_ORE, Items.RAW_COPPER),
                    ModItems.CRUSHED_COPPER.get());

                offerOreCrushing(output,
                    List.of(ModBlocks.BAUXITE_ORE.get(), ModItems.BAUXITE.get()),
                    ModItems.CRUSHED_BAUXITE.get());

                offerOreCrushing(output,
                    List.of(ModBlocks.ARGENTITE_ORE.get(), ModBlocks.DEEPSLATE_ARGENTITE_ORE.get(),
                        ModItems.ARGENTITE.get()),
                    ModItems.CRUSHED_ARGENTITE.get());

                offerOreCrushing(output,
                    List.of(ModBlocks.GALENA_ORE.get(), ModBlocks.DEEPSLATE_GALENA_ORE.get(), ModItems.GALENA.get()),
                    ModItems.CRUSHED_GALENA.get());

                offerOreCrushing(output,
                    List.of(ModBlocks.ILMENITE_ORE.get(), ModBlocks.DEEPSLATE_ILMENITE_ORE.get(),
                        ModItems.ILMENITE.get()),
                    ModItems.CRUSHED_ILMENITE.get());

                offerOreCrushing(output,
                    List.of(ModBlocks.SPHALERITE_ORE.get(), ModBlocks.DEEPSLATE_SPHALERITE_ORE.get(),
                        ModItems.SPHALERITE.get()),
                    ModItems.CRUSHED_SPHALERITE.get());

                offerOreCrushing(output,
                    List.of(ModBlocks.COBALTITE_ORE.get(), ModBlocks.DEEPSLATE_COBALTITE_ORE.get(),
                        ModItems.COBALTITE.get()),
                    ModItems.CRUSHED_COBALTITE.get());

                offerOreCrushing(output,
                    List.of(ModBlocks.PENTLANDITE_ORE.get(), ModBlocks.DEEPSLATE_PENTLANDITE_ORE.get(),
                        ModItems.PENTLANDITE.get()),
                    ModItems.CRUSHED_PENTLANDITE.get());

                offerOreCrushing(output,
                    List.of(ModBlocks.NETHER_PYRITE_ORE.get(), ModBlocks.END_PYRITE_ORE.get(), ModItems.PYRITE.get()),
                    ModItems.CRUSHED_SULFUR.get());

                offerOreCrushing(output,
                    List.of(Items.REDSTONE_ORE, Items.DEEPSLATE_REDSTONE_ORE),
                    new OutputItemStack(Items.REDSTONE, UniformInt.of(2, 5), 1),
                    new OutputItemStack(Items.REDSTONE, 1, 0.15F),
                    100);

                offerOreCrushing(output,
                    List.of(Items.LAPIS_ORE, Items.DEEPSLATE_LAPIS_ORE),
                    new OutputItemStack(Items.LAPIS_LAZULI, UniformInt.of(1, 4), 1),
                    new OutputItemStack(Items.LAPIS_LAZULI, UniformInt.of(1, 2), 0.15F),
                    100);

                offerOreCrushing(output, List.of(Items.DIAMOND_ORE, Items.DEEPSLATE_DIAMOND_ORE), Items.DIAMOND);

                offerOreCrushing(output, List.of(Items.EMERALD_ORE, Items.DEEPSLATE_EMERALD_ORE), Items.EMERALD);

                offerOreCrushing(output,
                    List.of(Items.NETHER_QUARTZ_ORE, ModBlocks.QUARTZ_ORE.get(),
                        ModBlocks.DEEPSLATE_QUARTZ_ORE.get(), Items.QUARTZ),
                    new OutputItemStack(ModItems.CRUSHED_QUARTZ.get(), 1, 1),
                    new OutputItemStack(ModItems.CRUSHED_QUARTZ.get(), UniformInt.of(1, 3), 0.15F),
                    100);

                offerOreCrushing(output,
                    List.of(Items.GOLD_ORE, Items.DEEPSLATE_GOLD_ORE, Items.RAW_GOLD),
                    ModItems.CRUSHED_GOLD.get());

                offerOreCrushing(output, List.of(Items.NETHER_GOLD_ORE),
                    new OutputItemStack(Items.GOLD_NUGGET, UniformInt.of(2, 6), 1),
                    new OutputItemStack(Items.GOLD_NUGGET, UniformInt.of(1, 3), 0.15F),
                    100);

                shaped(RecipeCategory.MISC, ModBlocks.CABLE.get(), 8)
                    .pattern("III")
                    .pattern("IRI")
                    .pattern("III")
                    .define('I', ConventionalItemTags.IRON_INGOTS)
                    .define('R', ConventionalItemTags.REDSTONE_DUSTS)
                    .unlockedBy(hasTag(ConventionalItemTags.IRON_INGOTS), has(ConventionalItemTags.IRON_INGOTS))
                    .unlockedBy(hasTag(ConventionalItemTags.REDSTONE_DUSTS), has(ConventionalItemTags.REDSTONE_DUSTS))
                    .save(output);

                shaped(RecipeCategory.MISC, ModBlocks.GAS_PIPE.get(), 8)
                    .pattern("III")
                    .pattern("IGI")
                    .pattern("III")
                    .define('I', ConventionalItemTags.IRON_INGOTS)
                    .define('G', Items.GLASS_BOTTLE)
                    .unlockedBy(hasTag(ConventionalItemTags.IRON_INGOTS), has(ConventionalItemTags.IRON_INGOTS))
                    .unlockedBy(getHasName(Items.GLASS_BOTTLE), has(Items.GLASS_BOTTLE))
                    .save(output);

                shaped(RecipeCategory.MISC, ModBlocks.FLUID_PIPE.get(), 8)
                    .pattern("CCC")
                    .pattern(" G ")
                    .pattern("CCC")
                    .define('C', ConventionalItemTags.COPPER_INGOTS)
                    .define('G', ConventionalItemTags.GLASS)
                    .unlockedBy(hasTag(ConventionalItemTags.COPPER_INGOTS), has(ConventionalItemTags.COPPER_INGOTS))
                    .unlockedBy(hasTag(ConventionalItemTags.GLASS), has(ConventionalItemTags.GLASS))
                    .save(output);

                shaped(RecipeCategory.MISC, ModBlocks.FLUID_TANK.get())
                    .pattern("IGI")
                    .pattern("GBG")
                    .pattern("IGI")
                    .define('I', ConventionalItemTags.IRON_INGOTS)
                    .define('G', ConventionalItemTags.GLASS)
                    .define('B', Items.BUCKET)
                    .unlockedBy(hasTag(ConventionalItemTags.IRON_INGOTS), has(ConventionalItemTags.IRON_INGOTS))
                    .unlockedBy(hasTag(ConventionalItemTags.GLASS), has(ConventionalItemTags.GLASS))
                    .unlockedBy(getHasName(Items.BUCKET), has(Items.BUCKET))
                    .save(output);

                shaped(RecipeCategory.MISC, ModBlocks.FLUID_PUMP.get())
                    .pattern("IMI")
                    .pattern("PBP")
                    .pattern("IRI")
                    .define('I', ConventionalItemTags.IRON_INGOTS)
                    .define('M', ModItems.ELECTRIC_MOTOR.get())
                    .define('P', ModBlocks.FLUID_PIPE.get())
                    .define('B', Items.BUCKET)
                    .define('R', ConventionalItemTags.REDSTONE_DUSTS)
                    .unlockedBy(hasTag(ConventionalItemTags.IRON_INGOTS), has(ConventionalItemTags.IRON_INGOTS))
                    .unlockedBy(getHasName(ModItems.ELECTRIC_MOTOR.get()), has(ModItems.ELECTRIC_MOTOR.get()))
                    .unlockedBy(getHasName(ModBlocks.FLUID_PIPE.get()), has(ModBlocks.FLUID_PIPE.get()))
                    .unlockedBy(getHasName(Items.BUCKET), has(Items.BUCKET))
                    .unlockedBy(hasTag(ConventionalItemTags.REDSTONE_DUSTS), has(ConventionalItemTags.REDSTONE_DUSTS))
                    .save(output);

                shaped(RecipeCategory.MISC, ModBlocks.CONVEYOR.get(), 8)
                    .pattern("III")
                    .pattern("RRR")
                    .pattern("III")
                    .define('I', ConventionalItemTags.IRON_INGOTS)
                    .define('R', ModItems.RUBBER.get())
                    .unlockedBy(hasTag(ConventionalItemTags.IRON_INGOTS), has(ConventionalItemTags.IRON_INGOTS))
                    .unlockedBy(getHasName(ModItems.RUBBER.get()), has(ModItems.RUBBER.get()))
                    .save(output);

                shaped(RecipeCategory.MISC, ModBlocks.SPLITTER_CONVEYOR.get(), 8)
                    .pattern("CCC")
                    .pattern("CQC")
                    .pattern("CCC")
                    .define('C', ModBlocks.CONVEYOR.get())
                    .define('Q', ConventionalItemTags.QUARTZ_GEMS)
                    .unlockedBy(hasTag(ConventionalItemTags.QUARTZ_GEMS), has(ConventionalItemTags.QUARTZ_GEMS))
                    .unlockedBy(getHasName(ModBlocks.CONVEYOR.get()), has(ModBlocks.CONVEYOR.get()))
                    .save(output);

                shaped(RecipeCategory.MISC, ModBlocks.MERGER_CONVEYOR.get(), 8)
                    .pattern("CCC")
                    .pattern("CLC")
                    .pattern("CCC")
                    .define('C', ModBlocks.CONVEYOR.get())
                    .define('L', ConventionalItemTags.LAPIS_GEMS)
                    .unlockedBy(hasTag(ConventionalItemTags.LAPIS_GEMS), has(ConventionalItemTags.LAPIS_GEMS))
                    .unlockedBy(getHasName(ModBlocks.CONVEYOR.get()), has(ModBlocks.CONVEYOR.get()))
                    .save(output);

                shaped(RecipeCategory.MISC, ModBlocks.ALTERNATOR_CONVEYOR.get(), 8)
                    .pattern("CCC")
                    .pattern("CRC")
                    .pattern("CCC")
                    .define('C', ModBlocks.CONVEYOR.get())
                    .define('R', Items.LEVER)
                    .unlockedBy(getHasName(Items.LEVER), has(Items.LEVER))
                    .unlockedBy(getHasName(ModBlocks.CONVEYOR.get()), has(ModBlocks.CONVEYOR.get()))
                    .save(output);

                shaped(RecipeCategory.MISC, ModBlocks.FEEDER_CONVEYOR.get(), 8)
                    .pattern("CCC")
                    .pattern("CRC")
                    .pattern("CCC")
                    .define('C', ModBlocks.CONVEYOR.get())
                    .define('R', ConventionalItemTags.REDSTONE_DUSTS)
                    .unlockedBy(hasTag(ConventionalItemTags.REDSTONE_DUSTS), has(ConventionalItemTags.REDSTONE_DUSTS))
                    .unlockedBy(getHasName(ModBlocks.CONVEYOR.get()), has(ModBlocks.CONVEYOR.get()))
                    .save(output);

                shaped(RecipeCategory.MISC, ModBlocks.HATCH_CONVEYOR.get(), 8)
                    .pattern("CCC")
                    .pattern("CHC")
                    .pattern("CCC")
                    .define('C', ModBlocks.CONVEYOR.get())
                    .define('H', Items.HOPPER)
                    .unlockedBy(getHasName(Items.HOPPER), has(Items.HOPPER))
                    .unlockedBy(getHasName(ModBlocks.CONVEYOR.get()), has(ModBlocks.CONVEYOR.get()))
                    .save(output);

                shaped(RecipeCategory.MISC, ModBlocks.SIDE_INJECTOR_CONVEYOR.get(), 8)
                    .pattern("CCC")
                    .pattern("CPC")
                    .pattern("CCC")
                    .define('C', ModBlocks.CONVEYOR.get())
                    .define('P', Items.PISTON)
                    .unlockedBy(getHasName(Items.PISTON), has(Items.PISTON))
                    .unlockedBy(getHasName(ModBlocks.CONVEYOR.get()), has(ModBlocks.CONVEYOR.get()))
                    .save(output);

                shaped(RecipeCategory.MISC, ModBlocks.LADDER_CONVEYOR.get(), 8)
                    .pattern("CCC")
                    .pattern("CLC")
                    .pattern("CCC")
                    .define('C', ModBlocks.CONVEYOR.get())
                    .define('L', Items.LADDER)
                    .unlockedBy(getHasName(Items.LADDER), has(Items.LADDER))
                    .unlockedBy(getHasName(ModBlocks.CONVEYOR.get()), has(ModBlocks.CONVEYOR.get()))
                    .save(output);

                shaped(RecipeCategory.MISC, ModBlocks.DISTILLATION_TOWER.get())
                    .pattern("IGI")
                    .pattern("TMT")
                    .pattern("IPI")
                    .define('I', ConventionalItemTags.IRON_INGOTS)
                    .define('G', Blocks.GLASS)
                    .define('T', ModBlocks.FLUID_TANK.get())
                    .define('M', ModBlocks.MOTOR.get())
                    .define('P', ModBlocks.FLUID_PIPE.get())
                    .unlockedBy(hasTag(ConventionalItemTags.IRON_INGOTS), has(ConventionalItemTags.IRON_INGOTS))
                    .unlockedBy(getHasName(Blocks.GLASS), has(Blocks.GLASS))
                    .unlockedBy(getHasName(ModBlocks.FLUID_TANK.get()), has(ModBlocks.FLUID_TANK.get()))
                    .unlockedBy(getHasName(ModBlocks.MOTOR.get()), has(ModBlocks.MOTOR.get()))
                    .unlockedBy(getHasName(ModBlocks.FLUID_PIPE.get()), has(ModBlocks.FLUID_PIPE.get()))
                    .save(output);

                shaped(RecipeCategory.MISC, ModBlocks.FILTER_CONVEYOR.get(), 8)
                    .pattern("CCC")
                    .pattern("CPC")
                    .pattern("CCC")
                    .define('C', ModBlocks.CONVEYOR.get())
                    .define('P', Items.PAPER)
                    .unlockedBy(getHasName(Items.PAPER), has(Items.PAPER))
                    .unlockedBy(getHasName(ModBlocks.CONVEYOR.get()), has(ModBlocks.CONVEYOR.get()))
                    .save(output);

                shaped(RecipeCategory.MISC, ModBlocks.MAGNETIC_CONVEYOR.get(), 8)
                    .pattern("CCC")
                    .pattern("CPC")
                    .pattern("CCC")
                    .define('C', ModBlocks.CONVEYOR.get())
                    .define('P', Items.COMPASS)
                    .unlockedBy(getHasName(Items.COMPASS), has(Items.COMPASS))
                    .unlockedBy(getHasName(ModBlocks.CONVEYOR.get()), has(ModBlocks.CONVEYOR.get()))
                    .save(output);

                shaped(RecipeCategory.MISC, ModBlocks.DETECTOR_CONVEYOR.get(), 8)
                    .pattern("CCC")
                    .pattern("CDC")
                    .pattern("CCC")
                    .define('C', ModBlocks.CONVEYOR.get())
                    .define('D', Items.COMPARATOR)
                    .unlockedBy(getHasName(Items.COMPARATOR), has(Items.COMPARATOR))
                    .unlockedBy(getHasName(ModBlocks.CONVEYOR.get()), has(ModBlocks.CONVEYOR.get()))
                    .save(output);

                shaped(RecipeCategory.MISC, ModBlocks.DROP_CHUTE_CONVEYOR.get(), 8)
                    .pattern("CCC")
                    .pattern("CDC")
                    .pattern("CCC")
                    .define('C', ModBlocks.CONVEYOR.get())
                    .define('D', Items.DROPPER)
                    .unlockedBy(getHasName(Items.DROPPER), has(Items.DROPPER))
                    .unlockedBy(getHasName(ModBlocks.CONVEYOR.get()), has(ModBlocks.CONVEYOR.get()))
                    .save(output);

                shaped(RecipeCategory.MISC, ModBlocks.COUNT_CONVEYOR.get(), 8)
                    .pattern("CCC")
                    .pattern("CDC")
                    .pattern("CCC")
                    .define('C', ModBlocks.CONVEYOR.get())
                    .define('D', Items.COMPARATOR)
                    .unlockedBy(getHasName(Items.COMPARATOR), has(Items.COMPARATOR))
                    .unlockedBy(getHasName(ModBlocks.CONVEYOR.get()), has(ModBlocks.CONVEYOR.get()))
                    .save(output);

                shaped(RecipeCategory.MISC, ModBlocks.DELAY_CONVEYOR.get(), 8)
                    .pattern("CCC")
                    .pattern("CRC")
                    .pattern("CCC")
                    .define('C', ModBlocks.CONVEYOR.get())
                    .define('R', Items.REPEATER)
                    .unlockedBy(getHasName(Items.REPEATER), has(Items.REPEATER))
                    .unlockedBy(getHasName(ModBlocks.CONVEYOR.get()), has(ModBlocks.CONVEYOR.get()))
                    .save(output);

                shaped(RecipeCategory.MISC, ModBlocks.CONTAINMENT_CONVEYOR.get(), 8)
                    .pattern("CCC")
                    .pattern("CMC")
                    .pattern("CCC")
                    .define('C', ModBlocks.CONVEYOR.get())
                    .define('M', ModItems.EMPTY_MOB_JAR.get())
                    .unlockedBy(getHasName(ModItems.EMPTY_MOB_JAR.get()), has(ModItems.EMPTY_MOB_JAR.get()))
                    .unlockedBy(getHasName(ModBlocks.CONVEYOR.get()), has(ModBlocks.CONVEYOR.get()))
                    .save(output);

                metalStorageRecipes(RecipeCategory.MISC, ModItems.ALUMINIUM_INGOT.get(), RecipeCategory.BUILDING_BLOCKS,
                    ModBlocks.ALUMINIUM_BLOCK.get());
                metalStorageRecipes(RecipeCategory.MISC, ModItems.TIN_INGOT.get(), RecipeCategory.BUILDING_BLOCKS,
                    ModBlocks.TIN_BLOCK.get());
                metalStorageRecipes(RecipeCategory.MISC, ModItems.ZINC_INGOT.get(), RecipeCategory.BUILDING_BLOCKS,
                    ModBlocks.ZINC_BLOCK.get());

                metalStorageRecipes(RecipeCategory.MISC, ModItems.ALUMINIUM_NUGGET.get(), RecipeCategory.MISC,
                    ModItems.ALUMINIUM_INGOT.get(), "aluminium_nugget_to_ingot", null, "aluminium_ingot_to_nugget",
                    null);
                metalStorageRecipes(RecipeCategory.MISC, ModItems.TIN_NUGGET.get(), RecipeCategory.MISC,
                    ModItems.TIN_INGOT.get(), "tin_nugget_to_ingot", null, "tin_ingot_to_nugget", null);
                metalStorageRecipes(RecipeCategory.MISC, ModItems.ZINC_NUGGET.get(), RecipeCategory.MISC,
                    ModItems.ZINC_INGOT.get(), "zinc_nugget_to_ingot", null, "zinc_ingot_to_nugget", null);

                metalStorageRecipes(RecipeCategory.MISC, ModItems.BAUXITE.get(), RecipeCategory.BUILDING_BLOCKS,
                    ModBlocks.RAW_BAUXITE_BLOCK.get());
                metalStorageRecipes(RecipeCategory.MISC, ModItems.CASSITERITE.get(), RecipeCategory.BUILDING_BLOCKS,
                    ModBlocks.RAW_CASSITERITE_BLOCK.get());
                metalStorageRecipes(RecipeCategory.MISC, ModItems.SPHALERITE.get(), RecipeCategory.BUILDING_BLOCKS,
                    ModBlocks.RAW_SPHALERITE_BLOCK.get());

                List<ItemLike> aluminiumOres = List.of(ModBlocks.BAUXITE_ORE.get(), ModItems.BAUXITE.get());
                List<ItemLike> tinOres = List.of(ModBlocks.CASSITERITE_ORE.get(),
                    ModBlocks.DEEPSLATE_CASSITERITE_ORE.get(), ModItems.CASSITERITE.get());
                List<ItemLike> zincOres = List.of(ModBlocks.SPHALERITE_ORE.get(),
                    ModBlocks.DEEPSLATE_SPHALERITE_ORE.get(), ModItems.SPHALERITE.get());

                metalOreCooking(SmeltingRecipe::new, "smelting", aluminiumOres, RecipeCategory.MISC,
                    CookingBookCategory.MISC, ModItems.ALUMINIUM_INGOT.get(), 0.7F, 200, "aluminium_ingot");
                metalOreCooking(SmeltingRecipe::new, "smelting", tinOres, RecipeCategory.MISC, CookingBookCategory.MISC,
                    ModItems.TIN_INGOT.get(), 0.7F, 200, "tin_ingot");
                metalOreCooking(SmeltingRecipe::new, "smelting", zincOres, RecipeCategory.MISC,
                    CookingBookCategory.MISC, ModItems.ZINC_INGOT.get(), 0.7F, 200, "zinc_ingot");

                metalOreCooking(BlastingRecipe::new, "blasting", aluminiumOres, RecipeCategory.MISC,
                    CookingBookCategory.MISC, ModItems.ALUMINIUM_INGOT.get(), 0.7F, 100, "aluminium_ingot");
                metalOreCooking(BlastingRecipe::new, "blasting", tinOres, RecipeCategory.MISC, CookingBookCategory.MISC,
                    ModItems.TIN_INGOT.get(), 0.7F, 100, "tin_ingot");
                metalOreCooking(BlastingRecipe::new, "blasting", zincOres, RecipeCategory.MISC,
                    CookingBookCategory.MISC, ModItems.ZINC_INGOT.get(), 0.7F, 100, "zinc_ingot");

                // Bronze
                metalStorageRecipes(RecipeCategory.MISC, ModItems.BRONZE_INGOT.get(), RecipeCategory.BUILDING_BLOCKS,
                    ModBlocks.BRONZE_BLOCK.get());
                metalStorageRecipes(RecipeCategory.MISC, ModItems.BRONZE_NUGGET.get(), RecipeCategory.MISC,
                    ModItems.BRONZE_INGOT.get(),
                    "bronze_nugget_to_ingot", null, "bronze_ingot_to_nugget", null);
                offerAlloySmelting(output, RecipeCategory.MISC,
                    new IndustriaIngredient(3, Items.COPPER_INGOT),
                    new IndustriaIngredient(1, ModItems.TIN_INGOT.get()),
                    new ItemStackTemplate(ModItems.BRONZE_INGOT.get(), 4),
                    400);

                offerCrusher(output, RecipeCategory.MISC,
                    new IndustriaIngredient(1, ModItems.ALUMINIUM_INGOT.get()),
                    new OutputItemStack(ModItems.ALUMINIUM_POWDER.get(), 1, 1),
                    OutputItemStack.EMPTY,
                    100, "aluminium_ingot_to_powder");

                offerMixer(output, RecipeCategory.MISC, List.of(
                    new IndustriaIngredient(4, ModItems.BAUXITE.get()),
                    new IndustriaIngredient(1, ModItems.SODIUM_HYDROXIDE.get())),
                    new FluidStack(ResourceTypes.FLUID.of(BuiltInRegistries.FLUID.wrapAsHolder(Fluids.WATER)),
                        FluidAmounts.BUCKET),
                    170, 180,
                    OutputItemStack.EMPTY,
                    new SlurryStack(SlurryVariant.of(ModSlurries.BAUXITE_SLURRY.holder()), FluidAmounts.BUCKET),
                    200, "bauxite_to_bauxite_slurry");

                offerDigester(output,
                    new SlurryStack(SlurryVariant.of(ModSlurries.BAUXITE_SLURRY.holder()), FluidAmounts.BUCKET),
                    new FluidStack(ResourceTypes.FLUID.of(ModFluids.DIRTY_SODIUM_ALUMINATE.still().holder()),
                        FluidAmounts.BOTTLE),
                    200, "bauxite_to_dirty_sodium_aluminate");

                offerClarifier(output,
                    new FluidStack(ResourceTypes.FLUID.of(ModFluids.DIRTY_SODIUM_ALUMINATE.still().holder()),
                        FluidAmounts.BUCKET),
                    new FluidStack(ResourceTypes.FLUID.of(ModFluids.SODIUM_ALUMINATE.still().holder()),
                        FluidAmounts.BOTTLE),
                    new OutputItemStack(ModItems.RED_MUD.get(), UniformInt.of(1, 3), 1),
                    500, "dirty_sodium_aluminate_to_sodium_aluminate");

                offerCrystallizerRecipe(output,
                    new FluidStack(ResourceTypes.FLUID.of(BuiltInRegistries.FLUID.wrapAsHolder(Fluids.WATER)),
                        FluidAmounts.BUCKET * 5),
                    new FluidStack(ResourceTypes.FLUID.of(ModFluids.SODIUM_ALUMINATE.still().holder()),
                        FluidAmounts.BUCKET),
                    new IndustriaIngredient(1, ModItems.ALUMINIUM_HYDROXIDE.get()),
                    new OutputItemStack(ModItems.ALUMINIUM_HYDROXIDE.get(), 8, 1),
                    new OutputItemStack(ModItems.SODIUM_CARBONATE.get(), UniformInt.of(8, 16), 0.75F),
                    false, 5, 1000, "aluminium_hydroxide");

                offerRotaryKilnRecipe(output,
                    new IndustriaIngredient(1, ModItems.ALUMINIUM_HYDROXIDE.get()),
                    new OutputItemStack(ModItems.ALUMINA.get(), 1, 1),
                    1200);

                offerElectrolyzerRecipe(output,
                    new IndustriaIngredient(3, ModItems.ALUMINA.get()),
                    new IndustriaIngredient(1, ModItems.CARBON_ROD.get()),
                    new IndustriaIngredient(1, Items.COAL),
                    new IndustriaIngredient(9, ModItems.CRYOLITE.get()),
                    new FluidStack(ResourceTypes.FLUID.of(ModFluids.MOLTEN_CRYOLITE.still().holder()),
                        FluidAmounts.BUCKET),
                    new FluidStack(ResourceTypes.FLUID.of(ModFluids.MOLTEN_ALUMINIUM.still().holder()),
                        FluidAmounts.BUCKET * 2),
                    new GasStack(GasVariant.of(ModGases.CARBON_DIOXIDE.holder()), FluidAmounts.NUGGET),
                    2_000, 10_000, 1_000);

                offerOreCrushing(output,
                    List.of(ModBlocks.CASSITERITE_ORE.get(), ModBlocks.DEEPSLATE_CASSITERITE_ORE.get(),
                        ModItems.CASSITERITE.get()),
                    ModItems.CRUSHED_CASSITERITE.get());

                offerShakingTableRecipe(output,
                    new IndustriaIngredient(1, ModItems.CRUSHED_CASSITERITE.get()),
                    new OutputItemStack(ModItems.CASSITERITE_CONCENTRATE.get(), 1, 1),
                    new SlurryStack(SlurryVariant.of(ModSlurries.CLAY_SLURRY.holder()), FluidAmounts.BUCKET / 2),
                    200, 4, RecipeCategory.MISC);

                offerCentrifugalConcentratorRecipe(output,
                    new IndustriaIngredient(1, ModItems.CASSITERITE_CONCENTRATE.get()),
                    new OutputItemStack(ModItems.CASSITERITE_CONCENTRATE.get(), 1, 1),
                    new SlurryStack(SlurryVariant.of(ModSlurries.CLAY_SLURRY.holder()), FluidAmounts.BUCKET / 4),
                    200, 500, RecipeCategory.MISC);

                offerAgitatorRecipe(output,
                    List.of(
                        new AgitatorRecipe.AgitatorInput(AgitatorPortType.GAS, IndustriaIngredient.EMPTY,
                            FluidStack.EMPTY,
                            new GasStack(GasVariant.of(ModGases.CARBON_MONOXIDE.holder()), FluidAmounts.BOTTLE),
                            SlurryStack.EMPTY),
                        new AgitatorRecipe.AgitatorInput(AgitatorPortType.FLUID, IndustriaIngredient.EMPTY,
                            new FluidStack(ResourceTypes.FLUID.of(ModFluids.METHANOL.still().holder()),
                                FluidAmounts.BOTTLE),
                            GasStack.EMPTY, SlurryStack.EMPTY),
                        new AgitatorRecipe.AgitatorInput(AgitatorPortType.ITEM, IndustriaIngredient.EMPTY,
                            FluidStack.EMPTY, GasStack.EMPTY, SlurryStack.EMPTY)),
                    List.of(
                        new AgitatorRecipe.AgitatorOutput(AgitatorPortType.FLUID, OutputItemStack.EMPTY,
                            new FluidStack(ResourceTypes.FLUID.of(ModFluids.DILUTED_FORMIC_ACID.still().holder()),
                                FluidAmounts.BOTTLE),
                            GasStack.EMPTY, SlurryStack.EMPTY),
                        new AgitatorRecipe.AgitatorOutput(AgitatorPortType.GAS, OutputItemStack.EMPTY,
                            FluidStack.EMPTY,
                            new GasStack(GasVariant.of(ModGases.HYDROGEN.holder()), FluidAmounts.BOTTLE),
                            SlurryStack.EMPTY)),
                    200, 1_000, "carbon_monoxide_and_methanol");

                offerDistillationTower(output,
                    new FluidStack(ResourceTypes.FLUID.of(ModFluids.DILUTED_FORMIC_ACID.still().holder()),
                        FluidAmounts.BUCKET),
                    new FluidStack(ResourceTypes.FLUID.of(ModFluids.FORMIC_ACID.still().holder()),
                        FluidAmounts.BOTTLE * 3),
                    new FluidStack(ResourceTypes.FLUID.of(BuiltInRegistries.FLUID.wrapAsHolder(Fluids.WATER)),
                        FluidAmounts.BOTTLE),
                    240,
                    40,
                    "diluted_formic_acid");

                offerMetalRecipes(output);

                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.UNFIRED_FIREBRICK.get(), 4)
                    .pattern("CNC")
                    .pattern("NSN")
                    .pattern("CNC")
                    .define('C', Items.CLAY_BALL)
                    .define('N', Items.NETHER_BRICK)
                    .define('S', ConventionalItemTags.SANDS)
                    .unlockedBy(getHasName(Items.CLAY_BALL), has(Items.CLAY_BALL))
                    .unlockedBy(getHasName(Items.NETHER_BRICK), has(Items.NETHER_BRICK))
                    .unlockedBy(hasTag(ConventionalItemTags.SANDS), has(ConventionalItemTags.SANDS))
                    .save(output);

                offerAlloySmelting(output, RecipeCategory.BUILDING_BLOCKS,
                    new IndustriaIngredient(1, ModItems.BRONZE_NUGGET.get()),
                    new IndustriaIngredient(1, ModBlocks.UNFIRED_FIREBRICK.get().asItem()),
                    new ItemStackTemplate(ModBlocks.FIREBRICK.get().asItem()),
                    200);

                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SMELTERY_GLASS.get(), 4)
                    .pattern("BGB")
                    .pattern("GQG")
                    .pattern("BGB")
                    .define('B', ModItems.BRONZE_NUGGET.get())
                    .define('G', ConventionalItemTags.GLASS)
                    .define('Q', ConventionalItemTags.QUARTZ_GEMS)
                    .unlockedBy(getHasName(ModItems.BRONZE_NUGGET.get()), has(ModItems.BRONZE_NUGGET.get()))
                    .unlockedBy(hasTag(ConventionalItemTags.GLASS), has(ConventionalItemTags.GLASS))
                    .unlockedBy(hasTag(ConventionalItemTags.QUARTZ_GEMS), has(ConventionalItemTags.QUARTZ_GEMS))
                    .save(output);

                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SMELTERY_HEARTH.get(), 4)
                    .pattern("BIB")
                    .pattern("I I")
                    .pattern("BIB")
                    .define('B', ModItems.BRONZE_NUGGET.get())
                    .define('I', ConventionalItemTags.IRON_INGOTS)
                    .unlockedBy(getHasName(ModItems.BRONZE_NUGGET.get()), has(ModItems.BRONZE_NUGGET.get()))
                    .unlockedBy(hasTag(ConventionalItemTags.IRON_INGOTS), has(ConventionalItemTags.IRON_INGOTS))
                    .save(output);

                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.SMELTERY_CONTROLLER.get())
                    .pattern("BIB")
                    .pattern("IRI")
                    .pattern("FIF")
                    .define('B', ModItems.BRONZE_NUGGET.get())
                    .define('F', ModBlocks.FIREBRICK.get())
                    .define('I', ConventionalItemTags.IRON_INGOTS)
                    .define('R', ConventionalItemTags.REDSTONE_DUSTS)
                    .unlockedBy(getHasName(ModItems.BRONZE_NUGGET.get()), has(ModItems.BRONZE_NUGGET.get()))
                    .unlockedBy(getHasName(ModBlocks.FIREBRICK.get()), has(ModBlocks.FIREBRICK.get()))
                    .unlockedBy(hasTag(ConventionalItemTags.IRON_INGOTS), has(ConventionalItemTags.IRON_INGOTS))
                    .unlockedBy(hasTag(ConventionalItemTags.REDSTONE_DUSTS), has(ConventionalItemTags.REDSTONE_DUSTS))
                    .save(output);

                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.FUELBOX.get())
                    .pattern("BIB")
                    .pattern("IUI")
                    .pattern("FTF")
                    .define('B', ModItems.BRONZE_NUGGET.get())
                    .define('F', ModBlocks.FIREBRICK.get())
                    .define('I', ConventionalItemTags.IRON_INGOTS)
                    .define('U', ConventionalItemTags.FURNACES)
                    .define('T', Items.IRON_TRAPDOOR)
                    .unlockedBy(getHasName(ModItems.BRONZE_NUGGET.get()), has(ModItems.BRONZE_NUGGET.get()))
                    .unlockedBy(getHasName(ModBlocks.FIREBRICK.get()), has(ModBlocks.FIREBRICK.get()))
                    .unlockedBy(hasTag(ConventionalItemTags.IRON_INGOTS), has(ConventionalItemTags.IRON_INGOTS))
                    .unlockedBy(hasTag(ConventionalItemTags.FURNACES), has(ConventionalItemTags.FURNACES))
                    .unlockedBy(getHasName(Items.IRON_TRAPDOOR), has(Items.IRON_TRAPDOOR))
                    .save(output);

                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CHARGING_HATCH.get())
                    .pattern("BIB")
                    .pattern("ITI")
                    .pattern(" F ")
                    .define('B', ModItems.BRONZE_NUGGET.get())
                    .define('I', ConventionalItemTags.IRON_INGOTS)
                    .define('T', Items.IRON_TRAPDOOR)
                    .define('F', ModBlocks.FIREBRICK.get())
                    .unlockedBy(getHasName(ModItems.BRONZE_NUGGET.get()), has(ModItems.BRONZE_NUGGET.get()))
                    .unlockedBy(getHasName(ModBlocks.FIREBRICK.get()), has(ModBlocks.FIREBRICK.get()))
                    .unlockedBy(hasTag(ConventionalItemTags.IRON_INGOTS), has(ConventionalItemTags.IRON_INGOTS))
                    .unlockedBy(getHasName(Items.IRON_TRAPDOOR), has(Items.IRON_TRAPDOOR))
                    .save(output);

                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CHIMNEY.get())
                    .pattern("F F")
                    .pattern("FBF")
                    .define('F', ModBlocks.FIREBRICK.get())
                    .define('B', ModItems.BRONZE_NUGGET.get())
                    .unlockedBy(getHasName(ModBlocks.FIREBRICK.get()), has(ModBlocks.FIREBRICK.get()))
                    .unlockedBy(getHasName(ModItems.BRONZE_NUGGET.get()), has(ModItems.BRONZE_NUGGET.get()))
                    .save(output);

                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.TAPPING_OUTLET.get())
                    .pattern("  B")
                    .pattern("BB ")
                    .define('B', ModItems.BRONZE_NUGGET.get())
                    .unlockedBy(getHasName(ModItems.BRONZE_NUGGET.get()), has(ModItems.BRONZE_NUGGET.get()))
                    .save(output);

                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.MOLDING_TABLE.get())
                    .pattern("PPP")
                    .pattern("BCB")
                    .pattern("L L")
                    .define('P', Items.OAK_PLANKS)
                    .define('B', ModItems.BRONZE_NUGGET.get())
                    .define('C', ConventionalItemTags.CRAFTING_TABLES)
                    .define('L', ItemTags.LOGS)
                    .unlockedBy(getHasName(Items.OAK_PLANKS), has(Items.OAK_PLANKS))
                    .unlockedBy(getHasName(ModItems.BRONZE_NUGGET.get()), has(ModItems.BRONZE_NUGGET.get()))
                    .unlockedBy(hasTag(ConventionalItemTags.CRAFTING_TABLES), has(ConventionalItemTags.CRAFTING_TABLES))
                    .unlockedBy(hasTag(ItemTags.LOGS), has(ItemTags.LOGS))
                    .save(output);

                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CASTING_TABLE.get())
                    .pattern("BFB")
                    .pattern("F F")
                    .pattern("F F")
                    .define('F', ModBlocks.FIREBRICK.get())
                    .define('B', ModItems.BRONZE_NUGGET.get())
                    .unlockedBy(getHasName(ModBlocks.FIREBRICK.get()), has(ModBlocks.FIREBRICK.get()))
                    .unlockedBy(getHasName(ModItems.BRONZE_NUGGET.get()), has(ModItems.BRONZE_NUGGET.get()))
                    .save(output);

                shaped(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CASTING_BASIN.get())
                    .pattern("F F")
                    .pattern("F F")
                    .pattern("BFB")
                    .define('F', ModBlocks.FIREBRICK.get())
                    .define('B', ModItems.BRONZE_NUGGET.get())
                    .unlockedBy(getHasName(ModBlocks.FIREBRICK.get()), has(ModBlocks.FIREBRICK.get()))
                    .unlockedBy(getHasName(ModItems.BRONZE_NUGGET.get()), has(ModItems.BRONZE_NUGGET.get()))
                    .save(output);

                shaped(RecipeCategory.TOOLS, ModItems.BLANK_SAND_CAST.get(), 4)
                    .pattern("S S")
                    .pattern(" P ")
                    .pattern("S S")
                    .define('S', Items.SAND)
                    .define('P', Items.PAPER)
                    .unlockedBy(getHasName(Items.SAND), has(Items.SAND))
                    .unlockedBy(getHasName(Items.PAPER), has(Items.PAPER))
                    .save(output);

                shaped(RecipeCategory.TOOLS, ModItems.BLANK_RED_SAND_CAST.get(), 4)
                    .pattern("S S")
                    .pattern(" P ")
                    .pattern("S S")
                    .define('S', Items.RED_SAND)
                    .define('P', Items.PAPER)
                    .unlockedBy(getHasName(Items.RED_SAND), has(Items.RED_SAND))
                    .unlockedBy(getHasName(Items.PAPER), has(Items.PAPER))
                    .save(output);

                shaped(RecipeCategory.TOOLS, ModItems.BLANK_CLAY_CAST.get(), 4)
                    .pattern("C C")
                    .pattern(" P ")
                    .pattern("C C")
                    .define('C', Items.CLAY)
                    .define('P', Items.PAPER)
                    .unlockedBy(getHasName(Items.CLAY), has(Items.CLAY))
                    .unlockedBy(getHasName(Items.PAPER), has(Items.PAPER))
                    .save(output);

                offerWireDrawplateRecipe(output,
                    new IndustriaIngredient(1, ModItems.COPPER_ROD.get()),
                    new OutputItemStack(ModItems.COPPER_WIRE.get(), 1, 1),
                    50, "copper_rod_to_wire");

                shaped(RecipeCategory.MISC, ModItems.COPPER_COIL.get())
                    .pattern(" W ")
                    .pattern("WNW")
                    .pattern(" W ")
                    .define('W', ModItems.COPPER_WIRE.get())
                    .define('N', Items.IRON_NUGGET)
                    .unlockedBy(getHasName(ModItems.COPPER_WIRE.get()), has(ModItems.COPPER_WIRE.get()))
                    .unlockedBy(getHasName(Items.IRON_NUGGET), has(Items.IRON_NUGGET))
                    .save(output);

                shaped(RecipeCategory.MISC, ModItems.ELECTRIC_MOTOR.get())
                    .pattern("ICI")
                    .pattern("RBR")
                    .pattern(" I ")
                    .define('I', ConventionalItemTags.IRON_INGOTS)
                    .define('C', ModItems.COPPER_COIL.get())
                    .define('R', ConventionalItemTags.REDSTONE_DUSTS)
                    .define('B', ModItems.BRONZE_BALL_BEARING.get())
                    .unlockedBy(getHasName(ModItems.COPPER_COIL.get()), has(ModItems.COPPER_COIL.get()))
                    .unlockedBy(hasTag(ConventionalItemTags.IRON_INGOTS), has(ConventionalItemTags.IRON_INGOTS))
                    .unlockedBy(hasTag(ConventionalItemTags.REDSTONE_DUSTS), has(ConventionalItemTags.REDSTONE_DUSTS))
                    .unlockedBy(getHasName(ModItems.BRONZE_BALL_BEARING.get()), has(ModItems.BRONZE_BALL_BEARING.get()))
                    .save(output);

                shaped(RecipeCategory.MISC, ModBlocks.BASIC_BATTERY.get())
                    .pattern("IRI")
                    .pattern("CMC")
                    .pattern("IRI")
                    .define('I', ConventionalItemTags.IRON_INGOTS)
                    .define('C', ModItems.COPPER_COIL.get())
                    .define('R', ConventionalItemTags.REDSTONE_DUSTS)
                    .define('M', ConventionalItemTags.COPPER_INGOTS)
                    .unlockedBy(hasTag(ConventionalItemTags.IRON_INGOTS), has(ConventionalItemTags.IRON_INGOTS))
                    .unlockedBy(getHasName(ModItems.COPPER_COIL.get()), has(ModItems.COPPER_COIL.get()))
                    .unlockedBy(hasTag(ConventionalItemTags.REDSTONE_DUSTS), has(ConventionalItemTags.REDSTONE_DUSTS))
                    .unlockedBy(hasTag(ConventionalItemTags.COPPER_INGOTS), has(ConventionalItemTags.COPPER_INGOTS))
                    .save(output);

                shaped(RecipeCategory.MISC, ModBlocks.ELECTRIC_FURNACE.get())
                    .pattern("III")
                    .pattern("CFC")
                    .pattern("IRI")
                    .define('I', ConventionalItemTags.IRON_INGOTS)
                    .define('C', ModItems.COPPER_COIL.get())
                    .define('F', ConventionalItemTags.FURNACES)
                    .define('R', ConventionalItemTags.REDSTONE_DUSTS)
                    .unlockedBy(hasTag(ConventionalItemTags.IRON_INGOTS), has(ConventionalItemTags.IRON_INGOTS))
                    .unlockedBy(getHasName(ModItems.COPPER_COIL.get()), has(ModItems.COPPER_COIL.get()))
                    .unlockedBy(hasTag(ConventionalItemTags.FURNACES), has(ConventionalItemTags.FURNACES))
                    .unlockedBy(hasTag(ConventionalItemTags.REDSTONE_DUSTS), has(ConventionalItemTags.REDSTONE_DUSTS))
                    .save(output);

                shaped(RecipeCategory.MISC, ModBlocks.WATER_WHEEL.get())
                    .pattern("PLP")
                    .pattern("PIP")
                    .pattern("PLP")
                    .define('P', ItemTags.PLANKS)
                    .define('L', ItemTags.LOGS)
                    .define('I', ConventionalItemTags.IRON_INGOTS)
                    .unlockedBy(hasTag(ItemTags.PLANKS), has(ItemTags.PLANKS))
                    .unlockedBy(hasTag(ItemTags.LOGS), has(ItemTags.LOGS))
                    .unlockedBy(hasTag(ConventionalItemTags.IRON_INGOTS), has(ConventionalItemTags.IRON_INGOTS))
                    .save(output);

                shaped(RecipeCategory.MISC, ModBlocks.KINETIC_DYNAMO.get())
                    .pattern("ICI")
                    .pattern("RBR")
                    .pattern("ICI")
                    .define('I', ConventionalItemTags.IRON_INGOTS)
                    .define('C', ModItems.COPPER_COIL.get())
                    .define('R', ConventionalItemTags.REDSTONE_DUSTS)
                    .define('B', ModItems.BRONZE_BALL_BEARING.get())
                    .unlockedBy(getHasName(ModItems.COPPER_COIL.get()), has(ModItems.COPPER_COIL.get()))
                    .unlockedBy(hasTag(ConventionalItemTags.IRON_INGOTS), has(ConventionalItemTags.IRON_INGOTS))
                    .unlockedBy(hasTag(ConventionalItemTags.REDSTONE_DUSTS), has(ConventionalItemTags.REDSTONE_DUSTS))
                    .unlockedBy(getHasName(ModItems.BRONZE_BALL_BEARING.get()), has(ModItems.BRONZE_BALL_BEARING.get()))
                    .save(output);

                shaped(RecipeCategory.MISC, ModBlocks.COMBUSTION_GENERATOR.get())
                    .pattern("IFI")
                    .pattern("CDC")
                    .pattern("IGI")
                    .define('I', ConventionalItemTags.IRON_INGOTS)
                    .define('F', ConventionalItemTags.FURNACES)
                    .define('C', ConventionalItemTags.COPPER_INGOTS)
                    .define('D', ModBlocks.KINETIC_DYNAMO.get())
                    .define('G', ModItems.BRONZE_GEAR.get())
                    .unlockedBy(getHasName(ModBlocks.KINETIC_DYNAMO.get()), has(ModBlocks.KINETIC_DYNAMO.get()))
                    .unlockedBy(hasTag(ConventionalItemTags.IRON_INGOTS), has(ConventionalItemTags.IRON_INGOTS))
                    .unlockedBy(hasTag(ConventionalItemTags.FURNACES), has(ConventionalItemTags.FURNACES))
                    .unlockedBy(hasTag(ConventionalItemTags.COPPER_INGOTS), has(ConventionalItemTags.COPPER_INGOTS))
                    .unlockedBy(getHasName(ModItems.BRONZE_GEAR.get()), has(ModItems.BRONZE_GEAR.get()))
                    .save(output);

                shaped(RecipeCategory.MISC, ModBlocks.CRUSHER.get())
                    .pattern("IGI")
                    .pattern("PMP")
                    .pattern("IRI")
                    .define('I', ConventionalItemTags.IRON_INGOTS)
                    .define('G', ModItems.BRONZE_GEAR.get())
                    .define('P', Blocks.PISTON)
                    .define('M', ModItems.ELECTRIC_MOTOR.get())
                    .define('R', ConventionalItemTags.REDSTONE_DUSTS)
                    .unlockedBy(getHasName(ModItems.BRONZE_GEAR.get()), has(ModItems.BRONZE_GEAR.get()))
                    .unlockedBy(hasTag(ConventionalItemTags.IRON_INGOTS), has(ConventionalItemTags.IRON_INGOTS))
                    .unlockedBy(getHasName(Blocks.PISTON), has(Blocks.PISTON))
                    .unlockedBy(getHasName(ModItems.ELECTRIC_MOTOR.get()), has(ModItems.ELECTRIC_MOTOR.get()))
                    .unlockedBy(hasTag(ConventionalItemTags.REDSTONE_DUSTS), has(ConventionalItemTags.REDSTONE_DUSTS))
                    .save(output);

                shaped(RecipeCategory.MISC, ModBlocks.MECHANICAL_SHAFT.get(), 4)
                    .pattern("SSS")
                    .define('S', ModItems.STEEL_INGOT.get())
                    .unlockedBy(getHasName(ModItems.STEEL_INGOT.get()), has(ModItems.STEEL_INGOT.get()))
                    .save(output);

                offerCokeOvenRecipe(output,
                    new IndustriaIngredient(itemLookup.getOrThrow(ItemTags.COALS), 1),
                    new ItemStackTemplate(ModItems.COAL_COKE.get()),
                    new FluidStack(
                        ResourceTypes.FLUID.of(BuiltInRegistries.FLUID.wrapAsHolder(ModFluids.COAL_TAR.still().get())),
                        FluidAmounts.INGOT),
                    300, 1000, "coal_to_coal_coke");

                offerCokeOvenRecipe(output,
                    new IndustriaIngredient(itemLookup.getOrThrow(ConventionalItemTags.STORAGE_BLOCKS_COAL), 1),
                    new ItemStackTemplate(ModBlocks.COAL_COKE_BLOCK.get().asItem()),
                    new FluidStack(
                        ResourceTypes.FLUID.of(BuiltInRegistries.FLUID.wrapAsHolder(ModFluids.COAL_TAR.still().get())),
                        FluidAmounts.BUCKET),
                    2500, 1000, "coal_block_to_coal_coke_block");

                offerBlastFurnaceRecipe(output,
                    new IndustriaIngredient(4, ModItems.CRUSHED_IRON.get()),
                    new IndustriaIngredient(1, Items.CALCITE),
                    new FluidStack(
                        ResourceTypes.FLUID
                            .of(BuiltInRegistries.FLUID.wrapAsHolder(ModFluids.MOLTEN_IRON.still().get())),
                        FluidAmounts.INGOT * 6),
                    new ItemStackTemplate(ModItems.SLAG.get()),
                    400, "crushed_iron_to_molten_iron");

                offerChemicalReactorRecipe(output, new ChemicalReactorRecipeBuilder(200)
                    .conditions(new ReactorConditions(
                        new OperatingRange(OptionalDouble.of(40), OptionalDouble.of(50)),
                        new OperatingRange(OptionalDouble.of(5), OptionalDouble.empty())))
                    .input(new IndustriaIngredient(2, ModItems.SODIUM_HYDROXIDE.get()))
                    .input(new GasStack(GasVariant.of(ModGases.CARBON_DIOXIDE.holder()), FluidAmounts.BOTTLE))
                    .output(new OutputItemStack(ModItems.SODIUM_CARBONATE.get(), 1, 1))
                    .output(new FluidStack(ResourceTypes.FLUID.of(BuiltInRegistries.FLUID.wrapAsHolder(Fluids.WATER)),
                        FluidAmounts.BOTTLE)),
                    "sodium_carbonate");
            }

            private void metalStorageRecipes(
                RecipeCategory unpackedCategory,
                ItemLike unpacked,
                RecipeCategory packedCategory,
                ItemLike packed
            ) {
                metalStorageRecipes(unpackedCategory, unpacked, packedCategory, packed,
                    getSimpleRecipeName(packed), null, getSimpleRecipeName(unpacked), null);
            }

            private void metalStorageRecipes(
                RecipeCategory unpackedCategory,
                ItemLike unpacked,
                RecipeCategory packedCategory,
                ItemLike packed,
                String packingId,
                @Nullable String packingGroup,
                String unpackingId,
                @Nullable String unpackingGroup
            ) {
                shapeless(unpackedCategory, unpacked, 9)
                    .requires(packed)
                    .group(unpackingGroup)
                    .unlockedBy(getHasName(packed), has(packed))
                    .save(output, ResourceKey.create(Registries.RECIPE, Industria.id(unpackingId)));
                shaped(packedCategory, packed)
                    .define('#', unpacked)
                    .pattern("###").pattern("###").pattern("###")
                    .group(packingGroup)
                    .unlockedBy(getHasName(unpacked), has(unpacked))
                    .save(output, ResourceKey.create(Registries.RECIPE, Industria.id(packingId)));
            }

            private <T extends AbstractCookingRecipe> void metalOreCooking(
                AbstractCookingRecipe.Factory<T> factory,
                String method,
                List<ItemLike> ores,
                RecipeCategory category,
                CookingBookCategory bookCategory,
                ItemLike result,
                float experience,
                int cookingTime,
                String group
            ) {
                for (ItemLike ore : ores) {
                    SimpleCookingRecipeBuilder.generic(Ingredient.of(ore), category, bookCategory,
                        result, experience, cookingTime, factory)
                        .group(group)
                        .unlockedBy(getHasName(ore), has(ore))
                        .save(output, ResourceKey.create(Registries.RECIPE,
                            Industria.id(getItemName(result) + "_from_" + method + "_" + getItemName(ore))));
                }
            }
        }.buildRecipes();
    }

    private static void offerMetalRecipes(RecipeOutput exporter) {
        offerGoldMoldRecipes(exporter);

        for (MetalDefinition metal : MetalRegistry.getAll()) {
            String fluidName = getRecipeName(metal.moltenFluid().still().get());
            int preferredTemperature = Math.round(metal.meltingTemperature() + 50);

            for (MetalForm form : MetalForm.values()) {
                metal.getItem(form).ifPresent(item -> {
                    long amount = switch (form) {
                        case NUGGET -> FluidAmounts.NUGGET;
                        case ROD -> FluidAmounts.INGOT / 2;
                        case WIRE -> FluidAmounts.INGOT / 4;
                        case INGOT, PLATE, POWDER, CRUSHED -> FluidAmounts.INGOT;
                        case COIL -> FluidAmounts.INGOT;
                        case BALL_BEARING -> FluidAmounts.INGOT / 8;
                        case GEAR -> FluidAmounts.INGOT * 3 / 2;
                        case MACHINE_FRAME -> FluidAmounts.INGOT * 4;
                    };

                    var fluid = new FluidStack(
                        ResourceTypes.FLUID.of(metal.moltenFluid().still().holder()), amount);
                    String itemName = getSimpleRecipeName(item);

                    offerSmelteryRecipe(exporter, new IndustriaIngredient(1, item), fluid,
                        preferredTemperature, 2.0f, 200, itemName + "_to_" + fluidName);

                    Identifier moldId = switch (form) {
                        case INGOT -> MoldPatterns.INGOT.id();
                        case ROD -> MoldPatterns.ROD.id();
                        case BALL_BEARING -> MoldPatterns.BALL_BEARING.id();
                        case GEAR -> MoldPatterns.GEAR.id();
                        case PLATE -> MoldPatterns.PLATE.id();
                        default -> null;
                    };

                    if (moldId != null) {
                        offerCastingRecipe(exporter, CastingRecipe.BlockType.TABLE, fluid,
                            new OutputItemStack(item, 1, 1), 100,
                            fluidName + "_to_" + itemName, moldId);
                    }
                });
            }

            if (metal.storageBlock() != null) {
                Item blockItem = metal.storageBlock().get().asItem();
                String blockName = getSimpleRecipeName(blockItem);
                var fluid = new FluidStack(
                    ResourceTypes.FLUID.of(metal.moltenFluid().still().holder()), FluidAmounts.BLOCK);

                offerSmelteryRecipe(exporter, new IndustriaIngredient(1, blockItem), fluid,
                    preferredTemperature, 2.0f, 200, blockName + "_to_" + fluidName);
                offerCastingRecipe(exporter, CastingRecipe.BlockType.BASIN, fluid,
                    new OutputItemStack(blockItem, 1, 1), 100,
                    fluidName + "_to_" + blockName);
            }
        }
    }

    private static void offerGoldMoldRecipes(RecipeOutput exporter) {
        Map<MetalForm, MoldPattern> patterns = Map.of(
            MetalForm.INGOT, MoldPatterns.INGOT,
            MetalForm.ROD, MoldPatterns.ROD,
            MetalForm.PLATE, MoldPatterns.PLATE,
            MetalForm.GEAR, MoldPatterns.GEAR,
            MetalForm.BALL_BEARING, MoldPatterns.BALL_BEARING);
        patterns.forEach((form, pattern) -> {
            List<Item> templates = MetalRegistry.getAll().stream()
                .map(metal -> metal.getItem(form)).flatMap(Optional::stream).distinct().toList();
            if (templates.isEmpty())
                return;

            new CastingRecipeBuilder(CastingRecipe.BlockType.TABLE,
                new FluidStack(ResourceTypes.FLUID.of(ModFluids.MOLTEN_GOLD.still().holder()), FluidAmounts.INGOT * 2),
                new OutputItemStack(ModItems.GOLD_MOLD.get(), 1, 1), 100)
                .goldMold(Ingredient.of(templates.stream()), pattern.id())
                .offerTo(exporter, ResourceKey.create(Registries.RECIPE,
                    Industria.id("casting_table_gold_" + pattern.id().getPath() + "_mold")));
        });
    }

    private static void offerAlloySmelting(
        RecipeOutput exporter,
        RecipeCategory category,
        IndustriaIngredient inputA,
        IndustriaIngredient inputB,
        ItemStackTemplate output,
        int smeltTime
    ) {
        offerAlloySmelting(exporter, category, inputA, inputB, output, smeltTime,
            getSimpleRecipeName(output.item().value()));
    }

    private static void offerAlloySmelting(
        RecipeOutput exporter,
        RecipeCategory category,
        IndustriaIngredient inputA,
        IndustriaIngredient inputB,
        ItemStackTemplate output,
        int smeltTime,
        String name
    ) {
        new AlloyFurnaceRecipeBuilder(inputA, inputB, output, smeltTime, category).save(exporter,
            ResourceKey.create(Registries.RECIPE, Industria.id("alloy_" + name)));
    }

    private static void offerOreCrushing(
        RecipeOutput exporter,
        List<? extends ItemLike> inputs,
        ItemLike crushedOutput
    ) {
        offerOreCrushing(exporter, inputs,
            new OutputItemStack(crushedOutput.asItem(), 1, 1),
            new OutputItemStack(crushedOutput.asItem(), 1, 0.15F), 100);
    }

    private static void offerOreCrushing(
        RecipeOutput exporter,
        List<? extends ItemLike> inputs,
        OutputItemStack outputA,
        OutputItemStack outputB,
        int processTime
    ) {
        for (ItemLike input : inputs) {
            offerCrusher(exporter, RecipeCategory.MISC,
                new IndustriaIngredient(1, input.asItem()),
                outputA, outputB, processTime, getSimpleRecipeName(input));
        }
    }

    private static void offerCrusher(
        RecipeOutput exporter,
        RecipeCategory category,
        IndustriaIngredient input,
        OutputItemStack outputA,
        OutputItemStack outputB,
        int processTime,
        String name
    ) {
        new CrusherRecipeBuilder(input, outputA, outputB, processTime, category).save(exporter,
            ResourceKey.create(Registries.RECIPE, Industria.id("crusher_" + name)));
    }

    private static void offerMixer(
        RecipeOutput exporter,
        RecipeCategory category,
        List<IndustriaIngredient> inputs,
        @Nullable FluidStack inputFluid,
        int minTemperature,
        int maxTemperature,
        OutputItemStack output,
        @Nullable SlurryStack outputSlurry,
        int processTime,
        String name
    ) {
        new MixerRecipeBuilder(inputs, inputFluid, minTemperature, maxTemperature, output, outputSlurry, processTime,
            category).save(exporter, ResourceKey.create(Registries.RECIPE, Industria.id("mixer_" + name)));
    }

    private static void offerDigester(
        RecipeOutput exporter,
        SlurryStack inputSlurry,
        FluidStack outputFluid,
        int processTime,
        String name
    ) {
        new DigesterRecipeBuilder(inputSlurry, outputFluid, processTime).offerTo(exporter,
            ResourceKey.create(Registries.RECIPE, Industria.id("digester_" + name)));
    }

    private static void offerClarifier(
        RecipeOutput exporter,
        FluidStack inputFluid,
        FluidStack outputFluid,
        OutputItemStack outputItem,
        int processTime,
        String name
    ) {
        new ClarifierRecipeBuilder(inputFluid, outputFluid, outputItem, processTime).offerTo(exporter,
            ResourceKey.create(Registries.RECIPE, Industria.id("clarifier_" + name)));
    }

    private static void offerCrystallizerRecipe(
        RecipeOutput exporter,
        FluidStack waterFluid,
        FluidStack crystalFluid,
        IndustriaIngredient catalyst,
        OutputItemStack output,
        OutputItemStack byproduct,
        boolean requiresCatalyst,
        int catalystUses,
        int processTime,
        String name
    ) {
        new CrystallizerRecipeBuilder(waterFluid, crystalFluid, catalyst, output, byproduct, requiresCatalyst,
            catalystUses, processTime)
            .offerTo(exporter, ResourceKey.create(Registries.RECIPE, Industria.id("crystallizer_" + name)));
    }

    private static void offerRotaryKilnRecipe(
        RecipeOutput exporter,
        IndustriaIngredient input,
        OutputItemStack output,
        int requiredTemperature
    ) {
        new RotaryKilnRecipeBuilder(input, output, requiredTemperature).offerTo(exporter,
            ResourceKey.create(Registries.RECIPE, Industria.id("rotary_kiln_" + getSimpleRecipeName(output.item()))));
    }

    private static void offerElectrolyzerRecipe(
        RecipeOutput exporter,
        IndustriaIngredient input,
        IndustriaIngredient anode,
        IndustriaIngredient cathode,
        IndustriaIngredient electrolyteItem,
        FluidStack electrolyteFluid,
        FluidStack outputFluid,
        GasStack outputGas,
        int processTime,
        int energyCost,
        int temperature
    ) {
        new ElectrolyzerRecipeBuilder(input, anode, cathode, electrolyteItem, electrolyteFluid, outputFluid, outputGas,
            processTime, energyCost, temperature)
            .offerTo(exporter, ResourceKey.create(Registries.RECIPE,
                Industria.id("electrolyzer_" + getRecipeName(outputFluid.variant().value()))));
    }

    private static void offerShakingTableRecipe(
        RecipeOutput exporter,
        IndustriaIngredient input,
        OutputItemStack output,
        @Nullable SlurryStack outputSlurry,
        int processTime,
        int frequency,
        RecipeCategory category
    ) {
        new ShakingTableRecipeBuilder(input, output, outputSlurry, processTime, frequency, category)
            .save(exporter, ResourceKey.create(Registries.RECIPE,
                Industria.id("shaking_table_" + getSimpleRecipeName(output.item()))));
    }

    private static void offerCentrifugalConcentratorRecipe(
        RecipeOutput exporter,
        IndustriaIngredient input,
        OutputItemStack output,
        @Nullable SlurryStack outputSlurry,
        int processTime,
        int rpm,
        RecipeCategory category
    ) {
        new CentrifugalConcentratorRecipeBuilder(input, output, outputSlurry, processTime, rpm, category)
            .save(exporter, ResourceKey.create(Registries.RECIPE,
                Industria.id("centrifugal_concentrator_" + getSimpleRecipeName(output.item()))));
    }

    private static void offerAgitatorRecipe(
        RecipeOutput exporter,
        List<AgitatorRecipe.AgitatorInput> inputs,
        List<AgitatorRecipe.AgitatorOutput> outputs,
        int processTime,
        int energyCost,
        String name
    ) {
        new AgitatorRecipeBuilder(inputs, outputs, processTime, energyCost)
            .offerTo(exporter, ResourceKey.create(Registries.RECIPE, Industria.id("agitator_" + name)));
    }

    private static void offerChemicalReactorRecipe(
        RecipeOutput exporter,
        ChemicalReactorRecipeBuilder builder,
        String name
    ) {
        builder.offerTo(exporter, ResourceKey.create(Registries.RECIPE, Industria.id("chemical_reactor_" + name)));
    }

    private static void offerDistillationTower(
        RecipeOutput exporter,
        FluidStack inputFluid,
        FluidStack primaryOutputFluid,
        FluidStack secondaryOutputFluid,
        int processTime,
        int energyCost,
        String name
    ) {
        new DistillationTowerRecipeBuilder(inputFluid, primaryOutputFluid, secondaryOutputFluid, processTime,
            energyCost)
            .offerTo(exporter, ResourceKey.create(Registries.RECIPE, Industria.id("distillation_tower_" + name)));
    }

    private static void offerSmelteryRecipe(
        RecipeOutput exporter,
        IndustriaIngredient input,
        FluidStack output,
        int preferredTemperature,
        float maxSpeedMultiplier,
        int processTime,
        String name
    ) {
        new SmelteryRecipeBuilder(input, output, preferredTemperature, maxSpeedMultiplier, processTime)
            .offerTo(exporter, ResourceKey.create(Registries.RECIPE, Industria.id("smeltery_" + name)));
    }

    private static void offerCastingRecipe(
        RecipeOutput exporter,
        CastingRecipe.BlockType blockType,
        FluidStack inputFluid,
        OutputItemStack output,
        int coolingTime,
        String name
    ) {
        offerCastingRecipe(exporter, blockType, inputFluid, output, coolingTime, name, null);
    }

    private static void offerCastingRecipe(
        RecipeOutput exporter,
        CastingRecipe.BlockType blockType,
        FluidStack inputFluid,
        OutputItemStack output,
        int coolingTime,
        String name,
        @Nullable Identifier moldId
    ) {
        var builder = new CastingRecipeBuilder(blockType, inputFluid, output, coolingTime);
        if (moldId != null) {
            builder.mold(moldId);
        }

        builder.offerTo(exporter, ResourceKey.create(Registries.RECIPE,
            Industria.id("casting_" + blockType.getSerializedName() + "_" + name)));
    }

    private static void offerWireDrawplateRecipe(
        RecipeOutput exporter,
        IndustriaIngredient input,
        OutputItemStack output,
        int duration,
        String name
    ) {
        new WireDrawplateRecipeBuilder(input, output, duration)
            .offerTo(exporter, ResourceKey.create(Registries.RECIPE, Industria.id("wire_drawplate_" + name)));
    }

    private static void offerCokeOvenRecipe(
        RecipeOutput exporter,
        IndustriaIngredient input,
        ItemStackTemplate outputItem,
        FluidStack outputFluid,
        int processTime,
        int requiredTemperature,
        String name
    ) {
        new CokeOvenRecipeBuilder(input, outputItem, outputFluid, processTime, requiredTemperature)
            .offerTo(exporter, ResourceKey.create(Registries.RECIPE, Industria.id("coke_oven_" + name)));
    }

    private static void offerBlastFurnaceRecipe(
        RecipeOutput exporter,
        IndustriaIngredient input,
        IndustriaIngredient flux,
        FluidStack output,
        ItemStackTemplate byproduct,
        int processTime,
        String name
    ) {
        new BlastFurnaceRecipeBuilder(input, flux, output, byproduct, processTime)
            .offerTo(exporter, ResourceKey.create(Registries.RECIPE, Industria.id("blast_furnace_" + name)));
    }

    public static String getRecipeName(Fluid fluid) {
        return BuiltInRegistries.FLUID.getKey(fluid).getPath();
    }

    private static String getSimpleRecipeName(ItemLike item) {
        return BuiltInRegistries.ITEM.getKey(item.asItem()).getPath();
    }

    public static @NotNull String hasTag(@NotNull TagKey<Item> tag) {
        return "has_" + tag.location().toString();
    }

    private static final class ConventionalItemTags {
        private static final TagKey<Item> COPPER_RAW_MATERIALS = ConventionTags.item("raw_materials/copper").key();
        private static final TagKey<Item> GOLD_ORES = ConventionTags.item("ores/gold").key();
        private static final TagKey<Item> IRON_INGOTS = ConventionTags.item("ingots/iron").key();
        private static final TagKey<Item> COPPER_INGOTS = ConventionTags.item("ingots/copper").key();
        private static final TagKey<Item> IRON_RAW_MATERIALS = ConventionTags.item("raw_materials/iron").key();
        private static final TagKey<Item> LAPIS_GEMS = ConventionTags.item("gems/lapis").key();
        private static final TagKey<Item> QUARTZ_GEMS = ConventionTags.item("gems/quartz").key();
        private static final TagKey<Item> QUARTZ_ORES = ConventionTags.item("ores/quartz").key();
        private static final TagKey<Item> REDSTONE_DUSTS = ConventionTags.item("dusts/redstone").key();
        private static final TagKey<Item> STORAGE_BLOCKS_COAL = ConventionTags.item("storage_blocks/coal").key();
        private static final TagKey<Item> STORAGE_BLOCKS_COPPER = ConventionTags.item("storage_blocks/copper").key();
        private static final TagKey<Item> STORAGE_BLOCKS_IRON = ConventionTags.item("storage_blocks/iron").key();
        private static final TagKey<Item> STORAGE_BLOCKS_REDSTONE = ConventionTags.item("storage_blocks/redstone")
            .key();
        private static final TagKey<Item> SANDS = ConventionTags.item("sands").key();
        private static final TagKey<Item> GLASS = ConventionTags.item("glass_blocks").key();
        private static final TagKey<Item> FURNACES = ConventionTags.item("player_workstations/furnaces").key();
        private static final TagKey<Item> CRAFTING_TABLES = ConventionTags.item("player_workstations/crafting_tables")
            .key();

        private ConventionalItemTags() {
        }
    }
}
