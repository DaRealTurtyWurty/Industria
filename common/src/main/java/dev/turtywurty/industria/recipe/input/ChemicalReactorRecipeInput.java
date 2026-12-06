package dev.turtywurty.industria.recipe.input;

import dev.turtywurty.industria.blockentity.util.fluid.FluidStack;
import dev.turtywurty.industria.blockentity.util.gas.GasStack;
import dev.turtywurty.industria.blockentity.util.slurry.SlurryStack;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;

import java.util.List;

public record ChemicalReactorRecipeInput(
    List<ItemStack> itemInputs,
    List<FluidStack> fluidInputs,
    List<GasStack> gasInputs,
    List<SlurryStack> slurryInputs
) implements RecipeInput {
    @Override
    public ItemStack getItem(int index) {
        return this.itemInputs.get(index);
    }

    @Override
    public int size() {
        return this.itemInputs.size();
    }

    @Override
    public boolean isEmpty() {
        return this.itemInputs.stream().allMatch(ItemStack::isEmpty)
            && this.fluidInputs.stream().allMatch(FluidStack::isEmpty)
            && this.gasInputs.stream().allMatch(GasStack::isEmpty)
            && this.slurryInputs.stream().allMatch(SlurryStack::isEmpty);
    }
}
