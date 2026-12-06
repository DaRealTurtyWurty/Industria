package dev.turtywurty.industria.blockentity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.turtywurty.gasapi.api.GasVariant;
import dev.turtywurty.industria.Industria;
import dev.turtywurty.industria.block.ChemicalReactorBlock;
import dev.turtywurty.industria.block.abstraction.BlockEntityContentsDropper;
import dev.turtywurty.industria.block.abstraction.BlockEntityWithGui;
import dev.turtywurty.industria.blockentity.util.energy.SyncingEnergyStorage;
import dev.turtywurty.industria.blockentity.util.energy.WrappedEnergyStorage;
import dev.turtywurty.industria.blockentity.util.fluid.*;
import dev.turtywurty.industria.blockentity.util.gas.*;
import dev.turtywurty.industria.blockentity.util.inventory.SyncingSimpleInventory;
import dev.turtywurty.industria.blockentity.util.inventory.WrappedContainerStorage;
import dev.turtywurty.industria.blockentity.util.slurry.*;
import dev.turtywurty.industria.init.ModBlockEntityTypes;
import dev.turtywurty.industria.init.ModBlocks;
import dev.turtywurty.industria.init.ModGases;
import dev.turtywurty.industria.init.ModRecipeTypes;
import dev.turtywurty.industria.mechanical.MechanicalConsumer;
import dev.turtywurty.industria.mechanical.MechanicalNetworkManager;
import dev.turtywurty.industria.menu.ChemicalReactorMenu;
import dev.turtywurty.industria.multiblock.TransferType;
import dev.turtywurty.industria.network.BlockPosPayload;
import dev.turtywurty.industria.recipe.ChemicalReactorRecipe;
import dev.turtywurty.industria.recipe.input.ChemicalReactorRecipeInput;
import dev.turtywurty.industria.util.*;
import dev.turtywurty.industria.util.enums.StringRepresentable;
import dev.turtywurty.multiblocklib.data.MultiblockPartEntry;
import dev.turtywurty.multiblocklib.data.PortInstance;
import dev.turtywurty.multiblocklib.port.PortRegistrar;
import dev.turtywurty.turtymultiloader.transfer.resource.ResourceTypes;
import dev.turtywurty.turtymultiloader.transfer.resource.ResourceVariant;
import dev.turtywurty.turtymultiloader.transfer.storage.ContainerStorage;
import dev.turtywurty.turtymultiloader.transfer.storage.MutableResourceStorage;
import dev.turtywurty.turtymultiloader.transfer.transaction.TransferTransaction;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.*;

public class ChemicalReactorBlockEntity extends IndustriaMultiblockControllerBlockEntity
    implements BlockEntityContentsDropper, BlockEntityWithGui<BlockPosPayload>, MechanicalConsumer {
    public static final Component TITLE = Industria.containerTitle("chemical_reactor");

    private static final BlockPos PROCESS_INLET = new BlockPos(-1, 0, 0);
    private static final BlockPos PROCESS_OUTLET = new BlockPos(1, 0, 0);

    private static final double AMBIENT_TEMPERATURE = 20.0;
    private static final double MAX_TEMPERATURE = 100.0;
    private static final double HEAT_LOSS_COEFFICIENT = 0.005;
    private static final double MAX_HEATING_RATE = 0.25;
    private static final long MAX_STEAM_PER_TICK = FluidAmounts.BUCKET / 100;

    private static final double IDLE_TORQUE = 0.5;
    private static final double REACTION_TORQUE = 4.0;
    private static final double VISCOUS_DRAG = 0.05;

    private final WrappedContainerStorage<SimpleContainer> wrappedInventoryStorage = new WrappedContainerStorage<>();
    private final WrappedFluidStorage<SyncingFluidStorage> wrappedFluidStorage = new WrappedFluidStorage<>();
    private final WrappedGasStorage<SyncingGasStorage> wrappedGasStorage = new WrappedGasStorage<>();
    private final WrappedSlurryStorage<SyncingSlurryStorage> wrappedSlurryStorage = new WrappedSlurryStorage<>();
    private final WrappedEnergyStorage wrappedEnergyStorage = new WrappedEnergyStorage();

    private final StorageHolder storageHolder;

    private ReactionPhase reactionPhase = ReactionPhase.IDLE;
    @Nullable
    private ReactionBatch currentReactionBatch;
    private double temperature = AMBIENT_TEMPERATURE;
    private boolean enabled = true;
    private TemperatureControlMode temperatureControlMode = TemperatureControlMode.AUTOMATIC;
    private double manualTargetTemperature = AMBIENT_TEMPERATURE;

    @Nullable
    private Identifier lockedRecipeId;

    private double rpm;
    private double allocatedTorque;
    private double mechanicalWork;

    public ChemicalReactorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.CHEMICAL_REACTOR.get(), ModBlockEntityTypes.CHEMICAL_REACTOR.get(), pos, state);
        SyncingSimpleInventory inputInventory = new SyncingSimpleInventory(this, 3);
        SyncingSimpleInventory outputInventory = new SyncingSimpleInventory(this, StorageHolder.OUTPUT_ITEM_SLOTS);
        this.wrappedInventoryStorage.addInsertOnlyInventory(inputInventory, Direction.UP);
        this.wrappedInventoryStorage.addExtractOnlyInventory(outputInventory, Direction.DOWN);

        InputFluidStorage inputFluidStorage1 = new InputFluidStorage(this, FluidAmounts.BUCKET * 8);
        InputFluidStorage inputFluidStorage2 = new InputFluidStorage(this, FluidAmounts.BUCKET * 8);
        OutputFluidStorage outputFluidStorage1 = new OutputFluidStorage(this, StorageHolder.OUTPUT_TANK_CAPACITY);
        OutputFluidStorage outputFluidStorage2 = new OutputFluidStorage(this, StorageHolder.OUTPUT_TANK_CAPACITY);
        this.wrappedFluidStorage.addStorage(inputFluidStorage1, Direction.UP);
        this.wrappedFluidStorage.addStorage(inputFluidStorage2, Direction.NORTH);
        this.wrappedFluidStorage.addStorage(outputFluidStorage1, Direction.DOWN);
        this.wrappedFluidStorage.addStorage(outputFluidStorage2, Direction.SOUTH);

        InputGasStorage inputGasStorage1 = new InputGasStorage(this, FluidAmounts.BUCKET * 8);
        InputGasStorage inputGasStorage2 = new InputGasStorage(this, FluidAmounts.BUCKET * 8);
        OutputGasStorage outputGasStorage1 = new OutputGasStorage(this, StorageHolder.OUTPUT_TANK_CAPACITY);
        OutputGasStorage outputGasStorage2 = new OutputGasStorage(this, StorageHolder.OUTPUT_TANK_CAPACITY);
        this.wrappedGasStorage.addStorage(inputGasStorage1, Direction.UP);
        this.wrappedGasStorage.addStorage(inputGasStorage2, Direction.NORTH);
        this.wrappedGasStorage.addStorage(outputGasStorage1, Direction.DOWN);
        this.wrappedGasStorage.addStorage(outputGasStorage2, Direction.SOUTH);

        InputSlurryStorage inputSlurryStorage = new InputSlurryStorage(this, FluidAmounts.BUCKET * 8);
        OutputSlurryStorage outputSlurryStorage = new OutputSlurryStorage(this, StorageHolder.OUTPUT_TANK_CAPACITY);
        this.wrappedSlurryStorage.addStorage(inputSlurryStorage, Direction.UP);
        this.wrappedSlurryStorage.addStorage(outputSlurryStorage, Direction.DOWN);

        // TODO: Later come back to this and possibly allow the steam to instead be a coolant (therefore a fluid prob)
        InputGasStorage inputSteamGasStorage = new InputGasStorage(this, FluidAmounts.BUCKET * 16,
            variant -> variant.value().matchesType(ModGases.STEAM.get()));
        OutputFluidStorage outputCondensateFluidStorage = new OutputFluidStorage(this, FluidAmounts.BUCKET * 8);
        this.wrappedGasStorage.addStorage(inputSteamGasStorage, Direction.WEST);
        this.wrappedFluidStorage.addStorage(outputCondensateFluidStorage, Direction.EAST);

        SyncingEnergyStorage energyStorage = new SyncingEnergyStorage(this, 100_000, 10_000, 0);
        this.wrappedEnergyStorage.addStorage(energyStorage);

        this.storageHolder = new StorageHolder(
            inputInventory,
            outputInventory,
            inputFluidStorage1,
            inputFluidStorage2,
            outputFluidStorage1,
            outputFluidStorage2,
            inputGasStorage1,
            inputGasStorage2,
            outputGasStorage1,
            outputGasStorage2,
            inputSlurryStorage,
            outputSlurryStorage,
            inputSteamGasStorage,
            outputCondensateFluidStorage,
            energyStorage);
    }

    @Override
    public void onTick() {
        if (this.level == null || this.level.isClientSide())
            return;

        updateTemperature();

        if (!this.enabled)
            return;

        switch (this.reactionPhase) {
            case IDLE -> tryStartReaction();
            case PREPARING -> prepareReaction();
            case REACTING -> tickReaction();
            case DISCHARGING -> tryDischargeReaction();
        }
    }

    private void tryStartReaction() {
        if (!(this.level instanceof ServerLevel level) || this.currentReactionBatch != null)
            return;

        var recipeInput = new ChemicalReactorRecipeInput(
            this.storageHolder.inputInventory.getItems(),
            List.of(this.storageHolder.inputFluidStorage1.getFluidStack(),
                this.storageHolder.inputFluidStorage2.getFluidStack()),
            List.of(this.storageHolder.inputGasStorage1.getGasStack(),
                this.storageHolder.inputGasStorage2.getGasStack()),
            List.of(this.storageHolder.inputSlurryStorage.getSlurryStack()));

        Optional<RecipeHolder<ChemicalReactorRecipe>> recipeOptional = findRecipe(level, recipeInput);
        if (recipeOptional.isEmpty()) {
            this.reactionPhase = ReactionPhase.IDLE;
            return;
        }

        RecipeHolder<ChemicalReactorRecipe> holder = recipeOptional.get();
        ChemicalReactorRecipe recipe = holder.value();
        if (!canPerformReaction(recipe)) {
            this.reactionPhase = ReactionPhase.IDLE;
            return;
        }

        ReactionBatch batch;
        try (TransferTransaction transaction = TransferTransaction.openRoot()) {
            ProcessContents inputs = extractRecipeInputs(recipe, transaction);
            if (inputs == null)
                return;

            batch = new ReactionBatch(
                holder.id().identifier(),
                inputs,
                new ProcessContents(
                    recipe.itemOutputs().stream()
                        .map(stack -> stack.createStack(this.level.getRandom()))
                        .toList(),
                    recipe.fluidOutputs(),
                    recipe.gasOutputs(),
                    recipe.slurryOutputs()),
                recipe.conditions(),
                0,
                recipe.processingTime());
            transaction.commit();
        }

        this.currentReactionBatch = batch;
        this.reactionPhase = ReactionPhase.PREPARING;
        setChanged();
    }

    private void prepareReaction() {
        if (this.currentReactionBatch == null) {
            this.reactionPhase = ReactionPhase.IDLE;
            setChanged();
            return;
        }

        if (this.currentReactionBatch.conditions().test(this.temperature, this.rpm)) {
            this.reactionPhase = ReactionPhase.REACTING;
            setChanged();
        }
    }

    private void tickReaction() {
        if (this.currentReactionBatch == null) {
            this.reactionPhase = ReactionPhase.IDLE;
            setChanged();
            return;
        }

        if (this.currentReactionBatch.isComplete()) {
            this.reactionPhase = ReactionPhase.DISCHARGING;
            setChanged();
            return;
        }

        if (!this.currentReactionBatch.conditions().test(this.temperature, this.rpm)) {
            this.reactionPhase = ReactionPhase.PREPARING;
            setChanged();
            return;
        }

        this.currentReactionBatch.advanceProgress();
        if (this.currentReactionBatch.isComplete()) {
            this.reactionPhase = ReactionPhase.DISCHARGING;
        }

        setChanged();
    }

    private void tryDischargeReaction() {
        if (this.currentReactionBatch == null) {
            this.reactionPhase = ReactionPhase.IDLE;
            setChanged();
            return;
        }

        if (!this.currentReactionBatch.isComplete()) {
            this.reactionPhase = ReactionPhase.PREPARING;
            setChanged();
            return;
        }

        ProcessContents outputs = this.currentReactionBatch.outputs();
        try (TransferTransaction transaction = TransferTransaction.openRoot()) {
            if (!insertItemOutputs(outputs.items(), transaction))
                return;

            for (FluidStack fluid : outputs.fluids()) {
                if (!insertIntoTanks(fluid.variant(), fluid.amount(),
                    List.of(this.storageHolder.outputFluidStorage1, this.storageHolder.outputFluidStorage2),
                    transaction))
                    return;
            }

            for (GasStack gas : outputs.gases()) {
                if (!insertIntoTanks(gas.variant(), gas.amount(),
                    List.of(this.storageHolder.outputGasStorage1, this.storageHolder.outputGasStorage2), transaction))
                    return;
            }

            for (SlurryStack slurry : outputs.slurries()) {
                if (!insertIntoTanks(slurry.variant(), slurry.amount(), List.of(this.storageHolder.outputSlurryStorage),
                    transaction))
                    return;
            }

            transaction.commit();
        }

        this.currentReactionBatch = null;
        this.reactionPhase = ReactionPhase.IDLE;
        setChanged();
    }

    private static <V extends ResourceVariant<?>> boolean insertIntoTanks(
        V resource,
        long amount,
        List<? extends MutableResourceStorage<V>> tanks,
        TransferTransaction transaction
    ) {
        long remaining = amount;
        for (MutableResourceStorage<V> tank : tanks) {
            if (remaining == 0)
                break;

            if (!resource.equals(tank.resource(0)))
                continue;

            remaining -= tank.insertInternal(resource, remaining, transaction);
        }

        for (MutableResourceStorage<V> tank : tanks) {
            if (remaining == 0)
                return true;

            if (!tank.resource(0).isBlank())
                continue;

            remaining -= tank.insertInternal(resource, remaining, transaction);
        }

        return remaining == 0;
    }

    private boolean insertItemOutputs(
        List<ItemStack> outputs,
        TransferTransaction transaction
    ) {
        SyncingSimpleInventory inventory = this.storageHolder.outputInventory();
        ContainerStorage storage = ContainerStorage.of(inventory, null);
        for (ItemStack output : outputs) {
            if (output.isEmpty())
                continue;

            ResourceVariant<Item> resource = ResourceVariant.ofItem(output);
            long remaining = output.getCount();

            for (int slot = 0; slot < inventory.getContainerSize() && remaining > 0; slot++) {
                if (!resource.equals(storage.resource(slot)))
                    continue;

                remaining -= storage.insert(slot, resource, remaining, transaction);
            }

            for (int slot = 0; slot < inventory.getContainerSize() && remaining > 0; slot++) {
                if (!storage.resource(slot).isBlank())
                    continue;

                remaining -= storage.insert(slot, resource, remaining, transaction);
            }

            if (remaining > 0)
                return false;
        }

        return true;
    }

    private @Nullable ProcessContents extractRecipeInputs(
        ChemicalReactorRecipe recipe,
        TransferTransaction transaction
    ) {
        List<ItemStack> items = extractItemIngredients(recipe, transaction);
        if (items == null)
            return null;

        for (FluidStack fluidStack : recipe.fluidInputs()) {
            if (!extractFromTanks(fluidStack.variant(), fluidStack.amount(),
                List.of(this.storageHolder.inputFluidStorage1, this.storageHolder.inputFluidStorage2), transaction))
                return null;
        }

        for (GasStack gasStack : recipe.gasInputs()) {
            if (!extractFromTanks(gasStack.variant(), gasStack.amount(),
                List.of(this.storageHolder.inputGasStorage1, this.storageHolder.inputGasStorage2), transaction))
                return null;
        }

        for (SlurryStack slurryStack : recipe.slurryInputs()) {
            if (!extractFromTanks(slurryStack.variant(), slurryStack.amount(),
                List.of(this.storageHolder.inputSlurryStorage), transaction))
                return null;
        }

        return new ProcessContents(
            items,
            recipe.fluidInputs(),
            recipe.gasInputs(),
            recipe.slurryInputs());
    }

    private static <V extends ResourceVariant<?>> boolean extractFromTanks(
        V resource,
        long amount,
        List<? extends MutableResourceStorage<V>> storages,
        TransferTransaction transaction
    ) {
        long remaining = amount;
        for (MutableResourceStorage<V> storage : storages) {
            if (remaining <= 0)
                break;

            long extracted = storage.extractInternal(resource, remaining, transaction);
            remaining -= extracted;
        }

        return remaining == 0;
    }

    private List<ItemStack> extractItemIngredients(
        ChemicalReactorRecipe recipe,
        TransferTransaction transaction
    ) {
        SyncingSimpleInventory inputInventory = this.storageHolder.inputInventory;
        int[] amounts = recipe.planItemExtraction(inputInventory.getItems());
        if (amounts == null)
            return null;

        ContainerStorage storage = ContainerStorage.of(inputInventory, null);
        List<ItemStack> extractedStacks = new ArrayList<>();
        for (int slot = 0; slot < amounts.length; slot++) {
            int toExtract = amounts[slot];
            if (toExtract <= 0)
                continue;

            ItemStack stack = inputInventory.getItem(slot).copyWithCount(toExtract);
            long extracted = storage.extract(slot, ResourceVariant.ofItem(stack), toExtract, transaction);
            if (extracted != toExtract)
                return null;

            extractedStacks.add(stack);
        }

        return List.copyOf(extractedStacks);
    }

    private Optional<RecipeHolder<ChemicalReactorRecipe>> findRecipe(
        ServerLevel level,
        ChemicalReactorRecipeInput recipeInput
    ) {
        if (this.lockedRecipeId != null)
            return findLockedRecipe(level, recipeInput);

        return level.recipeAccess().getRecipeFor(ModRecipeTypes.CHEMICAL_REACTOR.get(), recipeInput, level);
    }

    private Optional<RecipeHolder<ChemicalReactorRecipe>> findLockedRecipe(
        ServerLevel level,
        ChemicalReactorRecipeInput recipeInput
    ) {
        Optional<RecipeHolder<ChemicalReactorRecipe>> recipeOptional = level.recipeAccess()
            .getRecipeFor(ModRecipeTypes.CHEMICAL_REACTOR.get(), recipeInput, level);
        if (recipeOptional.isEmpty())
            return Optional.empty();

        RecipeHolder<ChemicalReactorRecipe> recipe = recipeOptional.get();
        if (!Objects.equals(recipe.id().identifier(), this.lockedRecipeId))
            return Optional.empty();

        return Optional.of(recipe);
    }

    public double getTargetTemperature() {
        if (this.temperatureControlMode == TemperatureControlMode.MANUAL)
            return Math.clamp(this.manualTargetTemperature, AMBIENT_TEMPERATURE, MAX_TEMPERATURE);

        if (this.currentReactionBatch == null || this.currentReactionBatch.isComplete())
            return AMBIENT_TEMPERATURE;

        OperatingRange temperatureRange = this.currentReactionBatch.conditions().temperature();
        if (temperatureRange.min().isEmpty())
            return AMBIENT_TEMPERATURE;

        double min = temperatureRange.min().getAsDouble();
        double max = temperatureRange.max().orElse(min);
        double target = min + (max - min) / 2.0;
        return Math.clamp(target, AMBIENT_TEMPERATURE, MAX_TEMPERATURE);
    }

    private long consumeSteam(long requestedAmount) {
        if (requestedAmount <= 0)
            return 0;

        SyncingGasStorage steamStorage = this.storageHolder.steamInputGasStorage();
        SyncingFluidStorage condensateStorage = this.storageHolder.condensateOutputFluidStorage();

        long availableSteam = steamStorage.getAmount();
        long availableSpace = condensateStorage.getCapacity() - condensateStorage.getAmount();
        long amountToConsume = Math.min(requestedAmount, Math.min(availableSteam, availableSpace));
        if (amountToConsume <= 0)
            return 0;

        try (TransferTransaction transaction = TransferTransaction.openRoot()) {
            long extracted = steamStorage.extractInternal(
                GasVariant.of(ModGases.STEAM.holder()),
                amountToConsume,
                transaction);
            if (extracted != amountToConsume)
                return 0;

            long inserted = condensateStorage.insertInternal(
                ResourceTypes.FLUID.of(Fluids.WATER.builtInRegistryHolder()),
                extracted,
                transaction);
            if (inserted != extracted)
                return 0;

            transaction.commit();
            return inserted;
        }
    }

    private void updateTemperature() {
        double previousTemperature = this.temperature;
        double temperatureDifference = this.temperature - AMBIENT_TEMPERATURE;
        this.temperature -= temperatureDifference * HEAT_LOSS_COEFFICIENT;
        if (Math.abs(this.temperature - AMBIENT_TEMPERATURE) < 0.01) {
            this.temperature = AMBIENT_TEMPERATURE;
        }

        if (this.enabled) {
            double targetTemperature = getTargetTemperature();
            double requiredHeating = targetTemperature - this.temperature;
            if (requiredHeating > 0) {
                double desiredHeating = Math.min(requiredHeating, MAX_HEATING_RATE);
                long requiredSteam = (long) Math.ceil(desiredHeating / MAX_HEATING_RATE * MAX_STEAM_PER_TICK);
                long consumedSteam = consumeSteam(requiredSteam);
                double suppliedHeating = (double) consumedSteam / MAX_STEAM_PER_TICK * MAX_HEATING_RATE;
                this.temperature += Math.min(suppliedHeating, requiredHeating);
            }
        }

        if (this.temperature != previousTemperature) {
            setChanged();
        }
    }

    @Override
    public Block getBlock() {
        return ModBlocks.CHEMICAL_REACTOR.get();
    }

    @Override
    protected void saveAdditional(@NonNull ValueOutput output) {
        super.saveAdditional(output);
        ViewUtils.putChild(output, "Inventory", this.wrappedInventoryStorage);
        ViewUtils.putChild(output, "FluidStorage", this.wrappedFluidStorage);
        ViewUtils.putChild(output, "GasStorage", this.wrappedGasStorage);
        ViewUtils.putChild(output, "SlurryStorage", this.wrappedSlurryStorage);
        ViewUtils.putChild(output, "EnergyStorage", this.wrappedEnergyStorage);

        output.storeNullable("CurrentReactionBatch", ReactionBatch.CODEC, this.currentReactionBatch);
        output.store("Temperature", Codec.DOUBLE, this.temperature);
        output.store("Enabled", Codec.BOOL, this.enabled);
        output.store("TemperatureControlMode", TemperatureControlMode.CODEC, this.temperatureControlMode);
        output.store("ManualTargetTemperature", Codec.DOUBLE, this.manualTargetTemperature);
        output.storeNullable("LockedRecipeId", Identifier.CODEC, this.lockedRecipeId);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        ViewUtils.readChild(input, "Inventory", this.wrappedInventoryStorage);
        ViewUtils.readChild(input, "FluidStorage", this.wrappedFluidStorage);
        ViewUtils.readChild(input, "GasStorage", this.wrappedGasStorage);
        ViewUtils.readChild(input, "SlurryStorage", this.wrappedSlurryStorage);
        ViewUtils.readChild(input, "EnergyStorage", this.wrappedEnergyStorage);

        this.currentReactionBatch = input.read("CurrentReactionBatch", ReactionBatch.CODEC).orElse(null);
        this.temperature = input.read("Temperature", Codec.DOUBLE).orElse(AMBIENT_TEMPERATURE);
        this.enabled = input.read("Enabled", Codec.BOOL).orElse(true);
        this.temperatureControlMode = input.read("TemperatureControlMode", TemperatureControlMode.CODEC)
            .orElse(TemperatureControlMode.AUTOMATIC);
        this.manualTargetTemperature = input.read("ManualTargetTemperature", Codec.DOUBLE).orElse(AMBIENT_TEMPERATURE);
        this.lockedRecipeId = input.read("LockedRecipeId", Identifier.CODEC).orElse(null);

        if (this.currentReactionBatch == null) {
            this.reactionPhase = ReactionPhase.IDLE;
        } else if (this.currentReactionBatch.isComplete()) {
            this.reactionPhase = ReactionPhase.DISCHARGING;
        } else {
            this.reactionPhase = ReactionPhase.PREPARING;
        }
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int syncId, Inventory inventory, Player player) {
        return new ChemicalReactorMenu(syncId, inventory, this);
    }

    @Override
    public WrappedContainerStorage<?> getWrappedContainerStorage() {
        return this.wrappedInventoryStorage;
    }

    @Override
    public BlockPosPayload getMenuOpeningData(ServerPlayer player) {
        return new BlockPosPayload(this.worldPosition);
    }

    @Override
    public Component getDisplayName() {
        return TITLE;
    }

    public StorageHolder getStorageHolder() {
        return this.storageHolder;
    }

    @Override
    public void configure(Identifier definitionId, List<MultiblockPartEntry> parts, List<PortInstance> ports) {
        super.configure(definitionId, parts, ports);
        if (!(this.level instanceof ServerLevel server))
            return;

        // The controller is centered. The intake hopper identifies the left side in all four rotations.
        Direction facing = getControllerFacing();
        for (MultiblockPartEntry part : parts) {
            if (part.state().is(Blocks.HOPPER) && part.offset().getY() == 0) {
                BlockPos offset = part.offset();
                facing = Direction.getApproximateNearest(offset.getX(), 0, offset.getZ()).getClockWise();
                break;
            }
        }

        server.setBlockAndUpdate(this.worldPosition, getBlockState()
            .setValue(BlockStateProperties.HORIZONTAL_FACING, facing).setValue(ChemicalReactorBlock.FORMED, true));
        MechanicalNetworkManager.getOrCreate(server).markDirty(this.worldPosition);
    }

    @Override
    public void breakMultiblock() {
        super.breakMultiblock();
        if (this.level instanceof ServerLevel server) {
            MechanicalNetworkManager.getOrCreate(server).markDirty(this.worldPosition);
        }
    }

    @Override
    protected void definePorts(PortRegistrar ports) {
        StorageHolder tanks = this.storageHolder;
        ports.input(TransferType.ITEM, () -> this.wrappedInventoryStorage.getStorage(Direction.UP))
            .atSides(PROCESS_INLET, Direction.WEST);
        ports.output(TransferType.ITEM, () -> this.wrappedInventoryStorage.getStorage(Direction.DOWN))
            .atSides(PROCESS_OUTLET, Direction.EAST);
        ports.input(TransferType.FLUID, tanks::inputFluidStorage1).atSides(PROCESS_INLET, Direction.WEST);
        ports.input(TransferType.GAS, tanks::inputGasStorage1).atSides(PROCESS_INLET, Direction.WEST);
        ports.input(TransferType.SLURRY, tanks::inputSlurryStorage).atSides(PROCESS_INLET, Direction.WEST);
        ports.output(TransferType.FLUID, tanks::outputFluidStorage1)
            .atSides(PROCESS_OUTLET, Direction.EAST, Direction.SOUTH);
        ports.output(TransferType.GAS, tanks::outputGasStorage1).atSides(PROCESS_OUTLET, Direction.EAST);
        ports.output(TransferType.SLURRY, tanks::outputSlurryStorage).atSides(PROCESS_OUTLET, Direction.EAST);
        ports.input(TransferType.FLUID, tanks::inputFluidStorage2).atSides(PROCESS_INLET.above(), Direction.WEST);
        ports.input(TransferType.GAS, tanks::inputGasStorage2).atSides(PROCESS_INLET.above(), Direction.WEST);
        ports.output(TransferType.FLUID, tanks::outputFluidStorage2).atSides(PROCESS_OUTLET.above(), Direction.EAST);
        ports.output(TransferType.GAS, tanks::outputGasStorage2).atSides(PROCESS_OUTLET.above(), Direction.EAST);
        ports.input(TransferType.GAS, tanks::steamInputGasStorage).atSides(PROCESS_INLET.below(), Direction.WEST);
        ports.output(TransferType.FLUID, tanks::condensateOutputFluidStorage)
            .atSides(PROCESS_OUTLET.below(), Direction.EAST);
        ports.input(TransferType.ENERGY, tanks::energyStorage).atSides(BlockPos.ZERO, Direction.SOUTH);
    }

    public int getMenuReading(ChemicalReactorMenu.Reading reading) {
        return switch (reading) {
            case PHASE -> this.reactionPhase.ordinal();
            case PROGRESS -> this.currentReactionBatch == null
                ? 0
                : (int) (100L * this.currentReactionBatch.progress() / this.currentReactionBatch.duration());
            case TEMPERATURE -> (int) Math.round(this.temperature);
            case TARGET -> (int) Math.round(getTargetTemperature());
            case RPM -> Math.clamp(Math.round(Math.abs(this.rpm)), 0, Short.MAX_VALUE);
            case ENABLED -> this.enabled ? 1 : 0;
            case MANUAL -> this.temperatureControlMode == TemperatureControlMode.MANUAL ? 1 : 0;
        };
    }

    public boolean applyControl(ChemicalReactorMenu.Control control) {
        switch (control) {
            case POWER -> this.enabled = !this.enabled;
            case TEMPERATURE_MODE -> {
                if (this.temperatureControlMode == TemperatureControlMode.AUTOMATIC) {
                    this.manualTargetTemperature = getTargetTemperature();
                    this.temperatureControlMode = TemperatureControlMode.MANUAL;
                } else {
                    this.temperatureControlMode = TemperatureControlMode.AUTOMATIC;
                }
            }

            case COOLER, WARMER -> {
                if (this.temperatureControlMode != TemperatureControlMode.MANUAL)
                    return false;

                this.manualTargetTemperature = Math.clamp(this.manualTargetTemperature
                    + (control == ChemicalReactorMenu.Control.WARMER ? 5 : -5), AMBIENT_TEMPERATURE, MAX_TEMPERATURE);
            }
        }

        setChanged();
        return true;
    }

    @Override
    public double getRequiredTorque(double rpm) {
        if (!this.enabled)
            return 0;

        if (this.currentReactionBatch == null || this.currentReactionBatch.isComplete())
            return IDLE_TORQUE;

        return REACTION_TORQUE + VISCOUS_DRAG * Math.abs(rpm);
    }

    @Override
    public void onMechanicalUpdate(double rpm, double allocatedTorque, double work) {
        this.rpm = rpm;
        this.allocatedTorque = allocatedTorque;
        this.mechanicalWork = work;
    }

    private static boolean canPerformReaction(ChemicalReactorRecipe recipe) {
        return recipe.conditions().temperature().intersects(AMBIENT_TEMPERATURE, MAX_TEMPERATURE)
            && recipe.conditions().agitation().intersects(0.0, Double.MAX_VALUE)
            && recipe.validateOutputCapacity().isSuccess();
    }

    public record StorageHolder(
        SyncingSimpleInventory inputInventory,
        SyncingSimpleInventory outputInventory,
        SyncingFluidStorage inputFluidStorage1,
        SyncingFluidStorage inputFluidStorage2,
        SyncingFluidStorage outputFluidStorage1,
        SyncingFluidStorage outputFluidStorage2,
        SyncingGasStorage inputGasStorage1,
        SyncingGasStorage inputGasStorage2,
        SyncingGasStorage outputGasStorage1,
        SyncingGasStorage outputGasStorage2,
        SyncingSlurryStorage inputSlurryStorage,
        SyncingSlurryStorage outputSlurryStorage,
        SyncingGasStorage steamInputGasStorage,
        SyncingFluidStorage condensateOutputFluidStorage,
        SyncingEnergyStorage energyStorage
    ) {
        public static final int OUTPUT_ITEM_SLOTS = 2;
        public static final long OUTPUT_TANK_CAPACITY = FluidAmounts.BUCKET * 8;
    }

    public enum ReactionPhase {
        IDLE,
        PREPARING,
        REACTING,
        DISCHARGING;

        public static final Codec<ReactionPhase> CODEC = Codec.STRING.xmap(ReactionPhase::valueOf, ReactionPhase::name);
    }

    public static final class ReactionBatch {
        public static final Codec<ReactionBatch> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.fieldOf("recipe_id").forGetter(ReactionBatch::recipeId),
            ProcessContents.CODEC.fieldOf("inputs").forGetter(ReactionBatch::inputs),
            ProcessContents.CODEC.fieldOf("outputs").forGetter(ReactionBatch::outputs),
            ReactorConditions.CODEC.fieldOf("conditions").forGetter(ReactionBatch::conditions),
            Codec.INT.fieldOf("progress").forGetter(ReactionBatch::progress),
            Codec.INT.fieldOf("duration").forGetter(ReactionBatch::duration)).apply(instance, ReactionBatch::new));

        private final Identifier recipeId;
        private final ProcessContents inputs;
        private final ProcessContents outputs;
        private final ReactorConditions conditions;
        private int progress;
        private final int duration;

        public ReactionBatch(
            Identifier recipeId,
            ProcessContents inputs,
            ProcessContents outputs,
            ReactorConditions conditions,
            int progress,
            int duration
        ) {
            Objects.requireNonNull(recipeId, "recipeId cannot be null");
            Objects.requireNonNull(inputs, "inputs cannot be null");
            Objects.requireNonNull(outputs, "outputs cannot be null");
            Objects.requireNonNull(conditions, "conditions cannot be null");

            if (duration <= 0)
                throw new IllegalArgumentException("Duration must be greater than 0");

            if (progress < 0 || progress > duration)
                throw new IllegalArgumentException("Progress must be between 0 and duration");

            this.recipeId = recipeId;
            this.inputs = inputs;
            this.outputs = outputs;
            this.conditions = conditions;
            this.progress = progress;
            this.duration = duration;
        }

        public boolean isComplete() {
            return this.progress >= this.duration;
        }

        public Identifier recipeId() {
            return recipeId;
        }

        public ProcessContents inputs() {
            return inputs;
        }

        public ProcessContents outputs() {
            return outputs;
        }

        public ReactorConditions conditions() {
            return conditions;
        }

        public int progress() {
            return progress;
        }

        public void advanceProgress() {
            if (!isComplete()) {
                this.progress++;
            }
        }

        public int duration() {
            return duration;
        }
    }

    public record ProcessContents(
        List<ItemStack> items,
        List<FluidStack> fluids,
        List<GasStack> gases,
        List<SlurryStack> slurries
    ) {
        public static final Codec<ProcessContents> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ExtraCodecs.listOf(ItemStack.OPTIONAL_CODEC).fieldOf("items").forGetter(ProcessContents::items),
            ExtraCodecs.listOf(FluidStack.CODEC).fieldOf("fluids").forGetter(ProcessContents::fluids),
            ExtraCodecs.listOf(GasStack.CODEC).fieldOf("gases").forGetter(ProcessContents::gases),
            ExtraCodecs.listOf(SlurryStack.CODEC).fieldOf("slurries").forGetter(ProcessContents::slurries))
            .apply(instance, ProcessContents::new));

        public ProcessContents {
            items = items.stream()
                .map(ItemStack::copy)
                .toList();
            fluids = List.copyOf(fluids);
            gases = List.copyOf(gases);
            slurries = List.copyOf(slurries);
        }
    }

    public record ReactorConditions(
        OperatingRange temperature,
        OperatingRange agitation
    ) {
        public static final ReactorConditions DEFAULT = new ReactorConditions(OperatingRange.UNRESTRICTED,
            OperatingRange.UNRESTRICTED);

        public static final Codec<ReactorConditions> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            OperatingRange.CODEC
                .optionalFieldOf("temperature", OperatingRange.UNRESTRICTED)
                .forGetter(ReactorConditions::temperature),
            OperatingRange.CODEC
                .optionalFieldOf("agitation", OperatingRange.UNRESTRICTED)
                .forGetter(ReactorConditions::agitation))
            .apply(instance, ReactorConditions::new));

        public static final StreamCodec<ByteBuf, ReactorConditions> STREAM_CODEC = StreamCodec.composite(
            OperatingRange.STREAM_CODEC, ReactorConditions::temperature,
            OperatingRange.STREAM_CODEC, ReactorConditions::agitation,
            ReactorConditions::new);

        public boolean test(double temperature, double agitation) {
            return this.temperature.test(temperature) && this.agitation.test(Math.abs(agitation));
        }
    }

    public record OperatingRange(
        OptionalDouble min,
        OptionalDouble max
    ) {
        public static final Codec<OperatingRange> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.DOUBLE.optionalFieldOf("min")
                .forGetter(range -> range.min().stream()
                    .boxed()
                    .findFirst()),
            Codec.DOUBLE.optionalFieldOf("max")
                .forGetter(range -> range.max().stream()
                    .boxed()
                    .findFirst()))
            .apply(instance, (min, max) -> new OperatingRange(
                min.map(OptionalDouble::of).orElseGet(OptionalDouble::empty),
                max.map(OptionalDouble::of).orElseGet(OptionalDouble::empty))));

        public static final StreamCodec<ByteBuf, OperatingRange> STREAM_CODEC = StreamCodec.composite(
            ExtraStreamCodecs.OPTIONAL_DOUBLE_STREAM_CODEC, OperatingRange::min,
            ExtraStreamCodecs.OPTIONAL_DOUBLE_STREAM_CODEC, OperatingRange::max,
            OperatingRange::new);

        public static final OperatingRange UNRESTRICTED = new OperatingRange(OptionalDouble.empty(),
            OptionalDouble.empty());

        public OperatingRange {
            if (min.isPresent() && !Double.isFinite(min.getAsDouble()))
                throw new IllegalArgumentException("Minimum value must be finite");

            if (max.isPresent() && !Double.isFinite(max.getAsDouble()))
                throw new IllegalArgumentException("Maximum value must be finite");

            if (min.isPresent() && max.isPresent() && min.getAsDouble() > max.getAsDouble())
                throw new IllegalArgumentException("Minimum value cannot be greater than maximum value");
        }

        public boolean test(double value) {
            return Double.isFinite(value)
                && (min.isEmpty() || value >= min.getAsDouble())
                && (max.isEmpty() || value <= max.getAsDouble());
        }

        public boolean isUnrestricted() {
            return min.isEmpty() && max.isEmpty();
        }

        public boolean intersects(double lower, double upper) {
            return this.min.orElse(Double.NEGATIVE_INFINITY) <= upper
                && this.max.orElse(Double.POSITIVE_INFINITY) >= lower;
        }
    }

    public enum TemperatureControlMode implements StringRepresentable {
        AUTOMATIC,
        MANUAL;

        public static final Codec<TemperatureControlMode> CODEC = StringRepresentable
            .fromEnum(TemperatureControlMode.class);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    // TODO: Come back to this later when we have the different capabilities implemented
    // public record ReactorCapabilities(
    // double maxTemperature,
    // double maxPressure,
    // Set<Identifier> capabilities
    // ) {
    // public static final Codec<ReactorCapabilities> CODEC = RecordCodecBuilder.create(instance -> instance.group(
    // Codec.DOUBLE.fieldOf("max_temperature").forGetter(ReactorCapabilities::maxTemperature),
    // Codec.DOUBLE.fieldOf("max_pressure").forGetter(ReactorCapabilities::maxPressure),
    // ExtraCodecs.setOf(Identifier.CODEC).fieldOf("capabilities").forGetter(ReactorCapabilities::capabilities)
    // ).apply(instance, ReactorCapabilities::new));
    // }

    public enum ReactorStatus {
        DISABLED,
        MISSING_INGREDIENTS,
        INVALID_RECIPE,
        INSUFFICIENT_TEMPERATURE,
        EXCESSIVE_TEMPERATURE,
        INSUFFICIENT_ROTATION,
        EXCESSIVE_ROTATION,
        REACTING,
        OUTPUT_BLOCKED;
    }
}
