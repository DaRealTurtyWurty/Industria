package dev.turtywurty.industria.datagen.builder;

import dev.turtywurty.industria.blockentity.ChemicalReactorBlockEntity.ReactorConditions;
import dev.turtywurty.industria.blockentity.util.fluid.FluidStack;
import dev.turtywurty.industria.blockentity.util.gas.GasStack;
import dev.turtywurty.industria.blockentity.util.slurry.SlurryStack;
import dev.turtywurty.industria.recipe.ChemicalReactorRecipe;
import dev.turtywurty.industria.util.IndustriaIngredient;
import dev.turtywurty.industria.util.OutputItemStack;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ChemicalReactorRecipeBuilder {
    private final List<IndustriaIngredient> itemInputs = new ArrayList<>();
    private final List<FluidStack> fluidInputs = new ArrayList<>();
    private final List<GasStack> gasInputs = new ArrayList<>();
    private final List<SlurryStack> slurryInputs = new ArrayList<>();
    private final List<OutputItemStack> itemOutputs = new ArrayList<>();
    private final List<FluidStack> fluidOutputs = new ArrayList<>();
    private final List<GasStack> gasOutputs = new ArrayList<>();
    private final List<SlurryStack> slurryOutputs = new ArrayList<>();
    private final int processingTime;
    private ReactorConditions conditions = ReactorConditions.DEFAULT;

    public ChemicalReactorRecipeBuilder(int processingTime) {
        if (processingTime <= 0)
            throw new IllegalArgumentException("Processing time must be greater than zero");

        this.processingTime = processingTime;
    }

    public ChemicalReactorRecipeBuilder input(IndustriaIngredient input) {
        this.itemInputs.add(input);
        return this;
    }

    public ChemicalReactorRecipeBuilder input(FluidStack input) {
        this.fluidInputs.add(input);
        return this;
    }

    public ChemicalReactorRecipeBuilder input(GasStack input) {
        this.gasInputs.add(input);
        return this;
    }

    public ChemicalReactorRecipeBuilder input(SlurryStack input) {
        this.slurryInputs.add(input);
        return this;
    }

    public ChemicalReactorRecipeBuilder output(OutputItemStack output) {
        this.itemOutputs.add(output);
        return this;
    }

    public ChemicalReactorRecipeBuilder output(FluidStack output) {
        this.fluidOutputs.add(output);
        return this;
    }

    public ChemicalReactorRecipeBuilder output(GasStack output) {
        this.gasOutputs.add(output);
        return this;
    }

    public ChemicalReactorRecipeBuilder output(SlurryStack output) {
        this.slurryOutputs.add(output);
        return this;
    }

    public ChemicalReactorRecipeBuilder conditions(ReactorConditions conditions) {
        this.conditions = Objects.requireNonNull(conditions);
        return this;
    }

    public void offerTo(RecipeOutput exporter, ResourceKey<Recipe<?>> recipeKey) {
        var recipe = new ChemicalReactorRecipe(
            List.copyOf(this.itemInputs), List.copyOf(this.fluidInputs),
            List.copyOf(this.gasInputs), List.copyOf(this.slurryInputs),
            List.copyOf(this.itemOutputs), List.copyOf(this.fluidOutputs),
            List.copyOf(this.gasOutputs), List.copyOf(this.slurryOutputs),
            this.processingTime, this.conditions);
        recipe.validateOutputCapacity()
            .getOrThrow(error -> new IllegalArgumentException(recipeKey.identifier() + ": " + error));
        exporter.accept(recipeKey, recipe, null);
    }
}
