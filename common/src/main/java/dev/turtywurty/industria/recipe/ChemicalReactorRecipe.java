package dev.turtywurty.industria.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.turtywurty.industria.Industria;
import dev.turtywurty.industria.blockentity.ChemicalReactorBlockEntity;
import dev.turtywurty.industria.blockentity.ChemicalReactorBlockEntity.StorageHolder;
import dev.turtywurty.industria.blockentity.util.fluid.FluidStack;
import dev.turtywurty.industria.blockentity.util.gas.GasStack;
import dev.turtywurty.industria.blockentity.util.slurry.SlurryStack;
import dev.turtywurty.industria.init.ModRecipeBookCategories;
import dev.turtywurty.industria.init.ModRecipeSerializers;
import dev.turtywurty.industria.init.ModRecipeTypes;
import dev.turtywurty.industria.recipe.input.ChemicalReactorRecipeInput;
import dev.turtywurty.industria.util.ExtraCodecs;
import dev.turtywurty.industria.util.ExtraStreamCodecs;
import dev.turtywurty.industria.util.IndustriaIngredient;
import dev.turtywurty.industria.util.OutputItemStack;
import dev.turtywurty.turtymultiloader.transfer.resource.ResourceVariant;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.StackedContents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.ToLongFunction;

public record ChemicalReactorRecipe(
    List<IndustriaIngredient> itemInputs,
    List<FluidStack> fluidInputs,
    List<GasStack> gasInputs,
    List<SlurryStack> slurryInputs,
    List<OutputItemStack> itemOutputs,
    List<FluidStack> fluidOutputs,
    List<GasStack> gasOutputs,
    List<SlurryStack> slurryOutputs,
    int processingTime,
    ChemicalReactorBlockEntity.ReactorConditions conditions
) implements Recipe<ChemicalReactorRecipeInput> {
    private static final MapCodec<ChemicalReactorRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        ExtraCodecs.listOf(IndustriaIngredient.CODEC).fieldOf("item_inputs")
            .forGetter(ChemicalReactorRecipe::itemInputs),
        ExtraCodecs.listOf(FluidStack.CODEC).fieldOf("fluid_inputs").forGetter(ChemicalReactorRecipe::fluidInputs),
        ExtraCodecs.listOf(GasStack.CODEC).fieldOf("gas_inputs").forGetter(ChemicalReactorRecipe::gasInputs),
        ExtraCodecs.listOf(SlurryStack.CODEC).fieldOf("slurry_inputs").forGetter(ChemicalReactorRecipe::slurryInputs),
        ExtraCodecs.listOf(OutputItemStack.CODEC).fieldOf("item_outputs").forGetter(ChemicalReactorRecipe::itemOutputs),
        ExtraCodecs.listOf(FluidStack.CODEC).fieldOf("fluid_outputs").forGetter(ChemicalReactorRecipe::fluidOutputs),
        ExtraCodecs.listOf(GasStack.CODEC).fieldOf("gas_outputs").forGetter(ChemicalReactorRecipe::gasOutputs),
        ExtraCodecs.listOf(SlurryStack.CODEC).fieldOf("slurry_outputs").forGetter(ChemicalReactorRecipe::slurryOutputs),
        Codec.INT.fieldOf("processing_time").forGetter(ChemicalReactorRecipe::processingTime),
        ChemicalReactorBlockEntity.ReactorConditions.CODEC.fieldOf("conditions")
            .forGetter(ChemicalReactorRecipe::conditions))
        .apply(instance, ChemicalReactorRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ChemicalReactorRecipe> STREAM_CODEC = StreamCodec
        .composite(
            ExtraStreamCodecs.listOf(IndustriaIngredient.STREAM_CODEC), ChemicalReactorRecipe::itemInputs,
            ExtraStreamCodecs.listOf(FluidStack.STREAM_CODEC), ChemicalReactorRecipe::fluidInputs,
            ExtraStreamCodecs.listOf(GasStack.STREAM_CODEC), ChemicalReactorRecipe::gasInputs,
            ExtraStreamCodecs.listOf(SlurryStack.STREAM_CODEC), ChemicalReactorRecipe::slurryInputs,
            ExtraStreamCodecs.listOf(OutputItemStack.STREAM_CODEC), ChemicalReactorRecipe::itemOutputs,
            ExtraStreamCodecs.listOf(FluidStack.STREAM_CODEC), ChemicalReactorRecipe::fluidOutputs,
            ExtraStreamCodecs.listOf(GasStack.STREAM_CODEC), ChemicalReactorRecipe::gasOutputs,
            ExtraStreamCodecs.listOf(SlurryStack.STREAM_CODEC), ChemicalReactorRecipe::slurryOutputs,
            ByteBufCodecs.VAR_INT, ChemicalReactorRecipe::processingTime,
            ChemicalReactorBlockEntity.ReactorConditions.STREAM_CODEC, ChemicalReactorRecipe::conditions,
            ChemicalReactorRecipe::new);

    public static final RecipeSerializer<ChemicalReactorRecipe> SERIALIZER = new RecipeSerializer<>(
        CODEC.validate(ChemicalReactorRecipe::validateOutputCapacity),
        STREAM_CODEC);

    public DataResult<ChemicalReactorRecipe> validateOutputCapacity() {
        if (!itemOutputsFit())
            return DataResult
                .error(() -> "item_outputs exceed the reactor's " + StorageHolder.OUTPUT_ITEM_SLOTS + " output slots");

        if (!tankOutputsFit(fluidOutputs, FluidStack::variant, FluidStack::amount, 2))
            return DataResult.error(() -> "fluid_outputs do not fit in the reactor's two 8-bucket fluid tanks");

        if (!tankOutputsFit(gasOutputs, GasStack::variant, GasStack::amount, 2))
            return DataResult.error(() -> "gas_outputs do not fit in the reactor's two 8-bucket gas tanks");

        if (!tankOutputsFit(slurryOutputs, SlurryStack::variant, SlurryStack::amount, 1))
            return DataResult.error(() -> "slurry_outputs do not fit in the reactor's single 8-bucket slurry tank");

        return DataResult.success(this);
    }

    private boolean itemOutputsFit() {
        Map<Item, Long> counts = new HashMap<>();
        for (OutputItemStack output : itemOutputs) {
            int count = output.count().maxInclusive();
            if (count <= 0 || output.item() == Items.AIR || output.chance().max() < 0)
                continue;

            counts.merge(output.item(), (long) count, Long::sum);
        }

        long slots = 0;
        for (Map.Entry<Item, Long> entry : counts.entrySet()) {
            Item item = entry.getKey();
            int stackLimit = Item.ABSOLUTE_MAX_STACK_SIZE;
            if (item.builtInRegistryHolder().areComponentsBound()) {
                stackLimit = Math.min(stackLimit, item.getDefaultMaxStackSize());
            }

            if (stackLimit <= 0)
                return false;

            slots += Math.ceilDiv(entry.getValue(), stackLimit);
        }

        return slots <= StorageHolder.OUTPUT_ITEM_SLOTS;
    }

    private static <T> boolean tankOutputsFit(
        List<T> outputs,
        Function<T, ResourceVariant<?>> variantOf,
        ToLongFunction<T> amountOf,
        int tankCount
    ) {
        Map<ResourceVariant<?>, Long> totals = new HashMap<>();
        long totalCapacity = tankCount * StorageHolder.OUTPUT_TANK_CAPACITY;
        for (T output : outputs) {
            long amount = amountOf.applyAsLong(output);
            if (amount == 0)
                continue;

            ResourceVariant<?> variant = variantOf.apply(output);
            long previous = totals.getOrDefault(variant, 0L);
            if (amount < 0 || variant.isBlank() || amount > totalCapacity - previous)
                return false;

            totals.put(variant, previous + amount);
        }

        long tanks = 0;
        for (long amount : totals.values()) {
            tanks += Math.ceilDiv(amount, StorageHolder.OUTPUT_TANK_CAPACITY);
        }

        return tanks <= tankCount;
    }

    @Override
    public boolean matches(ChemicalReactorRecipeInput input, Level level) {
        return hasTankInputs(fluidInputs, input.fluidInputs(), FluidStack::variant, FluidStack::amount)
            && hasTankInputs(gasInputs, input.gasInputs(), GasStack::variant, GasStack::amount)
            && hasTankInputs(slurryInputs, input.slurryInputs(), SlurryStack::variant, SlurryStack::amount)
            && (itemInputs.isEmpty() || planItemExtraction(input.itemInputs()) != null);
    }

    private static <T> boolean hasTankInputs(
        List<T> required,
        List<T> tanks,
        Function<T, ResourceVariant<?>> variantOf,
        ToLongFunction<T> amountOf
    ) {
        if (required.isEmpty())
            return true;

        long[] available = tanks.stream().mapToLong(amountOf).toArray();
        for (T input : required) {
            long needed = amountOf.applyAsLong(input);
            ResourceVariant<?> variant = variantOf.apply(input);
            if (needed < 0 || (needed > 0 && variant.isBlank()))
                return false;

            for (int tank = 0; tank < tanks.size() && needed > 0; tank++) {
                if (available[tank] <= 0 || !variant.equals(variantOf.apply(tanks.get(tank))))
                    continue;

                long used = Math.min(needed, available[tank]);
                available[tank] -= used;
                needed -= used;
            }

            if (needed > 0)
                return false;
        }

        return true;
    }

    public int @Nullable [] planItemExtraction(List<ItemStack> stacks) {
        var contents = new StackedContents<Integer>();
        long available = 0;
        for (int slot = 0; slot < stacks.size(); slot++) {
            ItemStack stack = stacks.get(slot);
            if (!stack.isEmpty()) {
                contents.account(slot, stack.getCount());
                available += stack.getCount();
            }
        }

        List<StackedContents.IngredientInfo<Integer>> units = new ArrayList<>();
        for (IndustriaIngredient ingredient : itemInputs) {
            int count = ingredient.stackData().count();
            if (count < 0 || count > available)
                return null;

            available -= count;
            units.addAll(Collections.nCopies(count, slot -> ingredient.test(stacks.get(slot), false, true)));
        }

        int[] amounts = new int[stacks.size()];
        return contents.tryPick(units, 1, slot -> amounts[slot]++) ? amounts : null;
    }

    @Override
    public ItemStack assemble(ChemicalReactorRecipeInput chemicalReactorRecipeInput) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean showNotification() {
        return true;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public String group() {
        return Industria.id("chemical_reactor").toString();
    }

    @Override
    public RecipeSerializer<? extends Recipe<ChemicalReactorRecipeInput>> getSerializer() {
        return ModRecipeSerializers.CHEMICAL_REACTOR.get();
    }

    @Override
    public RecipeType<? extends Recipe<ChemicalReactorRecipeInput>> getType() {
        return ModRecipeTypes.CHEMICAL_REACTOR.get();
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return ModRecipeBookCategories.CHEMICAL_REACTOR.get();
    }

    public static class Type implements RecipeType<ChemicalReactorRecipe> {
        public static final Type INSTANCE = new Type();

        private Type() {
        }

        @Override
        public String toString() {
            return Industria.id("chemical_reactor").toString();
        }
    }
}
